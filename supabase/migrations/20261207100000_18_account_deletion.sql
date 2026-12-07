-- OnMyWay · 18 · Account deletion
-- A member can delete their account (Google Play / App Store requirement). Decided 6 Dec 2026,
-- see docs/decisions/account_deletion.md.
--
-- What happens (internal.anonymize_account, run by the Edge Function "delete-account", or by the
-- trigger on auth.users when someone is deleted in the dashboard):
--   * their posts are removed (soft delete, note cleared, exact points snapped to the ~550 m grid);
--   * their open seat requests and bookings are cancelled; the other members get one push each;
--   * every chat they were in is deleted for both people;
--   * phone, push tokens, cars, verifications, blocks, ratings about them, their notifications
--     and their reviewer role are deleted; texts they wrote elsewhere (request messages, rating
--     comments) are cleared;
--   * the profile row stays as an empty "Deleted member" so the other member's ride history
--     (bookings, seat requests, ratings they received) still works;
--   * a sealed contact record (sign-in email, phone, recent bookings) is kept for 30 days in the
--     internal schema, for lost property and safety only. Nobody can read it through the API;
--   * reports by or about them are deleted 30 days after the account (purge_deleted_accounts).
-- The Edge Function then deletes their files through the Storage API and the login itself.
--
-- Members can report a lost item on a booking (report_lost_item); reviewers get a push.
-- Safe to run more than once.

-- ─────────────────────────────────────────────────────────────────────────────
-- 1. The profile may outlive the login
-- ─────────────────────────────────────────────────────────────────────────────
do $$
declare c record;
begin
  for c in
    select conname from pg_constraint
    where conrelid = 'public.profiles'::regclass and confrelid = 'auth.users'::regclass and contype = 'f'
  loop
    execute format('alter table public.profiles drop constraint %I', c.conname);
  end loop;
end $$;

-- ─────────────────────────────────────────────────────────────────────────────
-- 2. Bookkeeping (internal schema: never exposed through the API)
-- ─────────────────────────────────────────────────────────────────────────────
create table if not exists internal.account_deletions (
  user_id uuid primary key,
  source text not null check (source in ('app', 'dashboard')),
  requested_at timestamptz not null default now(),
  finished_at timestamptz -- set after files and login are gone
);

-- Kept 30 days for lost property and safety, then deleted by purge_deleted_accounts().
create table if not exists internal.deleted_account_contacts (
  user_id uuid primary key,
  email text,
  phone_e164 text,
  recent_booking_ids uuid[] not null default '{}',
  deleted_at timestamptz not null default now()
);

revoke all on internal.account_deletions, internal.deleted_account_contacts from public, anon, authenticated;

-- ─────────────────────────────────────────────────────────────────────────────
-- 3. Lost items: report reason, booking link, notification kind
-- ─────────────────────────────────────────────────────────────────────────────
-- (A new enum value cannot be used in the same transaction, so it is only referenced inside
-- plpgsql bodies below, which are resolved when they run.)
alter type public.report_reason add value if not exists 'lost_item';

alter table public.reports
  add column if not exists booking_id uuid references public.bookings (id) on delete set null;

alter table public.notifications drop constraint if exists notifications_kind_check;
alter table public.notifications add constraint notifications_kind_check check (kind in (
  'seat_request', 'seat_approved', 'seat_declined', 'request_withdrawn',
  'ride_unavailable', 'booking_cancelled', 'chat_message',
  'verification_approved', 'verification_rejected', 'verification_expiring', 'verification_expired',
  'support_report'
));

-- ─────────────────────────────────────────────────────────────────────────────
-- 4. Notifications can be silenced for one member during the clean-up
--    (the clean-up sends one clear message instead of the usual "X cancelled your seat").
-- ─────────────────────────────────────────────────────────────────────────────
create or replace function internal.notify(
  p_user uuid, p_about uuid, p_kind text, p_title text, p_body text, p_data jsonb
)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_silent text := nullif(current_setting('omw.silent_about', true), '');
begin
  if p_user is null or p_user = p_about then
    return;
  end if;
  -- Silenced member: nothing to them and nothing about them.
  if v_silent is not null and v_silent in (p_user::text, coalesce(p_about::text, '')) then
    return;
  end if;
  if exists (select 1 from public.profiles where id = p_user and deleted_at is not null) then
    return;
  end if;
  if p_about is not null and public.is_blocked_between(p_user, p_about) then
    return;
  end if;
  insert into public.notifications (user_id, kind, title, body, data)
  values (p_user, p_kind, left(p_title, 80), left(p_body, 200), p_data);
end;
$$;

-- ─────────────────────────────────────────────────────────────────────────────
-- 5. A deleted member's session may still be valid for up to an hour: block all their writes.
-- ─────────────────────────────────────────────────────────────────────────────
create or replace function internal.tg_reject_deleted_member()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  if (select auth.uid()) is not null
     and exists (select 1 from public.profiles where id = (select auth.uid()) and deleted_at is not null) then
    raise exception 'account_deleted' using errcode = 'PT401';
  end if;
  return case when tg_op = 'DELETE' then old else new end;
end;
$$;

do $$
declare t text;
begin
  foreach t in array array[
    'profiles', 'profile_private', 'vehicles', 'user_verifications', 'commute_posts',
    'seat_requests', 'bookings', 'blocks', 'reports', 'ratings', 'device_push_tokens',
    'chat_rooms', 'chat_room_members', 'chat_messages', 'notifications'
  ] loop
    execute format('drop trigger if exists reject_deleted_member on public.%I', t);
    execute format(
      'create trigger reject_deleted_member before insert or update on public.%I
         for each row execute function internal.tg_reject_deleted_member()', t);
  end loop;
end $$;

-- Nobody can start a chat with, or rate, a deleted member.
create or replace function internal.ensure_chat_room(p_post_id uuid, a uuid, b uuid)
returns uuid
language plpgsql
set search_path = ''
as $$
declare
  v_room uuid;
begin
  if exists (select 1 from public.profiles where id in (a, b) and deleted_at is not null) then
    raise exception 'member_deleted' using errcode = 'PT409';
  end if;

  perform pg_advisory_xact_lock(hashtextextended(
    coalesce(p_post_id::text, '-') || least(a, b)::text || greatest(a, b)::text, 0));

  select r.id into v_room
  from public.chat_rooms r
  where r.post_id is not distinct from p_post_id
    and exists (select 1 from public.chat_room_members m where m.room_id = r.id and m.user_id = a)
    and exists (select 1 from public.chat_room_members m where m.room_id = r.id and m.user_id = b)
    and (select count(*) from public.chat_room_members m where m.room_id = r.id) = 2
  limit 1;

  if v_room is null then
    insert into public.chat_rooms (post_id) values (p_post_id) returning id into v_room;
    insert into public.chat_room_members (room_id, user_id) values (v_room, a), (v_room, b);
  end if;

  return v_room;
end;
$$;

create or replace function internal.tg_rating_ratee_active()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  if exists (select 1 from public.profiles where id = new.ratee_id and deleted_at is not null) then
    raise exception 'member_deleted' using errcode = 'PT409';
  end if;
  return new;
end;
$$;

drop trigger if exists ratings_ratee_active on public.ratings;
create trigger ratings_ratee_active
  before insert on public.ratings
  for each row execute function internal.tg_rating_ratee_active();

-- ─────────────────────────────────────────────────────────────────────────────
-- 6. The clean-up. Repeat-safe: a second run finds nothing left to do.
-- ─────────────────────────────────────────────────────────────────────────────
create or replace function internal.anonymize_account(
  p_user uuid, p_source text, p_email text, p_phone text
)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_name text;
  v_route text;
  r record;
begin
  if p_user is null then
    return;
  end if;
  -- Serialise with any other run for the same member.
  perform 1 from public.profiles where id = p_user for update;
  if not found then
    return;
  end if;

  insert into internal.account_deletions (user_id, source) values (p_user, p_source)
  on conflict (user_id) do nothing;

  -- Sealed contact (first run only: later runs no longer know the email).
  insert into internal.deleted_account_contacts (user_id, email, phone_e164, recent_booking_ids)
  values (
    p_user,
    nullif(btrim(p_email), ''),
    coalesce(
      (select phone_e164 from public.profile_private where user_id = p_user),
      nullif(btrim(p_phone), '')
    ),
    array(
      select b.id from public.bookings b
      where (b.host_id = p_user or b.passenger_id = p_user)
        and (b.status in ('reserved', 'confirmed') or b.updated_at > now() - interval '7 days')
    )
  )
  on conflict (user_id) do nothing;

  v_name := internal.member_name(p_user);

  -- Tell the other members once, before anything is cancelled (block rules still apply).
  for r in
    select b.id, b.post_id,
           case when b.host_id = p_user then b.passenger_id else b.host_id end as other_id,
           b.host_id = p_user as was_host
    from public.bookings b
    where (b.host_id = p_user or b.passenger_id = p_user) and b.status in ('reserved', 'confirmed')
  loop
    v_route := internal.post_route(r.post_id);
    perform internal.notify(r.other_id, p_user, 'booking_cancelled', 'Booking cancelled',
      v_name || ' left OnMyWay · ' || v_route ||
      case when r.was_host then '. Your seat is cancelled.' else '. Their seat is free again.' end,
      jsonb_build_object('type', 'booking', 'booking_id', r.id::text, 'post_id', r.post_id::text));
  end loop;
  for r in
    select s.id, s.post_id, s.requester_id
    from public.seat_requests s
    where s.host_id = p_user and s.status = 'pending'
  loop
    perform internal.notify(r.requester_id, p_user, 'ride_unavailable', 'Ride no longer available',
      v_name || ' left OnMyWay · ' || internal.post_route(r.post_id),
      jsonb_build_object('type', 'seat_request', 'request_id', r.id::text, 'post_id', r.post_id::text));
  end loop;

  -- From here on the usual triggers stay quiet about this member.
  perform set_config('omw.silent_about', p_user::text, true);

  -- Bookings and seat requests (theirs and on their posts).
  for r in
    select b.id, b.post_id, b.seats, b.host_id = p_user as was_host
    from public.bookings b
    where (b.host_id = p_user or b.passenger_id = p_user) and b.status in ('reserved', 'confirmed')
    for update
  loop
    update public.bookings
    set status = case when r.was_host then 'cancelled_by_host'::public.booking_status
                      else 'cancelled_by_passenger'::public.booking_status end,
        cancelled_at = now()
    where id = r.id;
    if not r.was_host then
      perform internal.restore_seats(r.post_id, r.seats);
    end if;
  end loop;

  update public.seat_requests
  set status = 'cancelled', decided_at = coalesce(decided_at, now())
  where (host_id = p_user or requester_id = p_user) and status in ('pending', 'approved');

  update public.seat_requests set message = null
  where requester_id = p_user and message is not null;

  -- Posts: removed from the feed; history keeps titles and times but not their exact points.
  update public.commute_posts
  set status = 'deleted',
      deleted_at = coalesce(deleted_at, now()),
      note = null,
      pickup_lat = internal.approx(pickup_lat),
      pickup_lng = internal.approx(pickup_lng),
      dropoff_lat = internal.approx(dropoff_lat),
      dropoff_lng = internal.approx(dropoff_lng)
  where owner_id = p_user
    and (deleted_at is null or note is not null
         or pickup_lat <> internal.approx(pickup_lat) or pickup_lng <> internal.approx(pickup_lng)
         or dropoff_lat <> internal.approx(dropoff_lat) or dropoff_lng <> internal.approx(dropoff_lng));

  -- Chats: deleted for both members (with the chat pushes that quoted them).
  delete from public.notifications n
  using public.chat_room_members m
  where m.user_id = p_user
    and n.kind = 'chat_message'
    and n.data ->> 'room_id' = m.room_id::text;
  delete from public.chat_rooms cr
  where exists (select 1 from public.chat_room_members m where m.room_id = cr.id and m.user_id = p_user);

  -- Personal data.
  delete from public.ratings where ratee_id = p_user;
  update public.ratings set comment = null where rater_id = p_user and comment is not null;
  delete from public.notifications where user_id = p_user;
  delete from public.device_push_tokens where user_id = p_user;
  delete from public.blocks where blocker_id = p_user or blocked_id = p_user;
  delete from public.reviewers where user_id = p_user;
  delete from public.user_verifications where user_id = p_user;
  delete from public.vehicles where owner_id = p_user;
  delete from public.profile_private where user_id = p_user;

  update public.profiles
  set display_name = '',
      bio = null,
      avatar_url = null,
      home_area_title = null,
      phone_verified = false,
      cnic_verified = false,
      licence_verified = false,
      has_verified_vehicle = false,
      deleted_at = coalesce(deleted_at, now())
  where id = p_user
    and (deleted_at is null or display_name <> '' or bio is not null or avatar_url is not null
         or home_area_title is not null or phone_verified or cnic_verified or licence_verified
         or has_verified_vehicle);

  perform set_config('omw.silent_about', '', true);
end;
$$;

-- Deleted in the dashboard (or by the Edge Function's last step): make sure the clean-up ran.
create or replace function internal.tg_auth_user_deleted()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  perform internal.anonymize_account(old.id, 'dashboard', old.email, old.phone);
  return old;
end;
$$;

drop trigger if exists on_auth_user_deleted on auth.users;
create trigger on_auth_user_deleted
  after delete on auth.users
  for each row execute function internal.tg_auth_user_deleted();

-- ─────────────────────────────────────────────────────────────────────────────
-- 7. Server-only entry points for the Edge Functions (service_role)
-- ─────────────────────────────────────────────────────────────────────────────

-- Step 1 of delete-account. The user id comes from the member's verified session, never the app body.
create or replace function public.delete_account_begin(p_user uuid)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_email text;
  v_phone text;
begin
  select email, phone into v_email, v_phone from auth.users where id = p_user;
  perform internal.anonymize_account(p_user, 'app', v_email, v_phone);
end;
$$;

-- Files to delete: everything in the member's own folders. Without p_user: files of every
-- deleted member (e.g. uploaded by a session that was still open after the deletion).
create or replace function public.deleted_account_files(p_user uuid default null)
returns table (bucket_id text, path text)
language sql
stable
security definer
set search_path = ''
as $$
  select o.bucket_id, o.name
  from storage.objects o
  join public.profiles p on p.id::text = (storage.foldername(o.name))[1]
  where o.bucket_id in ('avatars', 'verification-docs')
    and p.deleted_at is not null
    and (p_user is null or p.id = p_user);
$$;

create or replace function public.finish_account_deletion(p_user uuid)
returns void
language sql
security definer
set search_path = ''
as $$
  update internal.account_deletions set finished_at = now()
  where user_id = p_user and finished_at is null;
$$;

-- Deletions that started but did not finish (files or login still there). Retried daily.
create or replace function public.unfinished_account_deletions()
returns setof uuid
language sql
stable
security definer
set search_path = ''
as $$
  select user_id from internal.account_deletions
  where finished_at is null and requested_at < now() - interval '10 minutes'
  order by requested_at
  limit 50;
$$;

-- 30 days after a deletion: sealed contacts and reports by or about the member go.
create or replace function public.purge_deleted_accounts()
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_reports int;
  v_contacts int;
begin
  with d as (
    delete from public.reports r
    using public.profiles p
    where p.id in (r.reporter_id, r.reported_user_id)
      and p.deleted_at is not null
      and p.deleted_at < now() - interval '30 days'
    returning 1
  )
  select count(*) into v_reports from d;

  with d as (
    delete from internal.deleted_account_contacts
    where deleted_at < now() - interval '30 days'
    returning 1
  )
  select count(*) into v_contacts from d;

  return jsonb_build_object('reports', v_reports, 'contacts', v_contacts);
end;
$$;

-- ─────────────────────────────────────────────────────────────────────────────
-- 8. Lost item on a booking. Reviewers get a push; the owner follows up (supabase/README.md).
--    Works for 30 days after a booking ends, also when the other member deleted their account.
-- ─────────────────────────────────────────────────────────────────────────────
create or replace function public.report_lost_item(p_id uuid, p_booking_id uuid, p_details text)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
  v_booking public.bookings%rowtype;
  v_details text := nullif(btrim(p_details), '');
  v_other uuid;
  v_rev record;
begin
  if v_uid is null then
    raise exception 'not_authenticated' using errcode = 'PT401';
  end if;

  if exists (select 1 from public.reports where id = p_id) then
    if not exists (select 1 from public.reports where id = p_id and reporter_id = v_uid) then
      raise exception 'forbidden' using errcode = 'PT403';
    end if;
    return p_id;
  end if;

  select * into v_booking from public.bookings where id = p_booking_id;
  if not found or v_uid not in (v_booking.passenger_id, v_booking.host_id) then
    raise exception 'booking_not_found' using errcode = 'PT404';
  end if;
  if v_booking.status not in ('reserved', 'confirmed') and v_booking.updated_at < now() - interval '30 days' then
    raise exception 'booking_too_old' using errcode = 'PT409';
  end if;
  if v_details is null or char_length(v_details) > 1000 then
    raise exception 'invalid_details' using errcode = 'PT422';
  end if;

  v_other := case when v_booking.host_id = v_uid then v_booking.passenger_id else v_booking.host_id end;

  insert into public.reports (id, reporter_id, reported_user_id, post_id, booking_id, reason, details)
  values (p_id, v_uid, v_other, v_booking.post_id, v_booking.id, 'lost_item', v_details);

  for v_rev in select user_id from public.reviewers where user_id <> v_uid loop
    perform internal.notify(v_rev.user_id, null, 'support_report', 'Lost item reported',
      internal.member_name(v_uid) || ' · ' || internal.post_route(v_booking.post_id),
      jsonb_build_object('type', 'support', 'report_id', p_id::text));
  end loop;

  return p_id;
end;
$$;

-- ─────────────────────────────────────────────────────────────────────────────
-- 9. Lists show "Deleted member" (other_deleted) and keep their bookings 30 days for lost items.
--    Adding a column changes the return type, so the functions are dropped and created again.
-- ─────────────────────────────────────────────────────────────────────────────
drop function if exists public.my_seat_requests();
create or replace function public.my_seat_requests()
returns table (
  id uuid,
  post_id uuid,
  requester_id uuid,
  host_id uuid,
  seats smallint,
  message text,
  status public.seat_request_status,
  created_at timestamptz,
  updated_at timestamptz,
  is_incoming boolean,
  other_user_id uuid,
  other_display_name text,
  other_avatar_url text,
  other_verified boolean,
  other_deleted boolean,
  post_type public.post_type,
  pickup_title text,
  dropoff_title text,
  departure_from time,
  departure_to time,
  commute_days smallint,
  booking_id uuid,
  room_id uuid
)
language sql
stable
security definer
set search_path = ''
as $$
  select
    s.id, s.post_id, s.requester_id, s.host_id, s.seats, s.message, s.status,
    s.created_at, s.updated_at,
    (s.host_id = (select auth.uid())) as is_incoming,
    o.id as other_user_id,
    case when o.deleted_at is not null then 'Deleted member' else public.short_name(o.display_name) end,
    o.avatar_url as other_avatar_url,
    o.cnic_verified as other_verified,
    (o.deleted_at is not null) as other_deleted,
    p.post_type, p.pickup_title, p.dropoff_title, p.departure_from, p.departure_to, p.commute_days,
    b.id as booking_id,
    internal.find_chat_room(s.post_id, s.host_id, s.requester_id) as room_id
  from public.seat_requests s
  join public.commute_posts p on p.id = s.post_id
  join public.profiles o
    on o.id = case when s.host_id = (select auth.uid()) then s.requester_id else s.host_id end
  left join public.bookings b on b.seat_request_id = s.id
  where (select auth.uid()) is not null
    and (s.requester_id = (select auth.uid()) or s.host_id = (select auth.uid()))
    and (s.status in ('pending', 'approved') or s.updated_at > now() - interval '14 days')
  order by s.created_at desc
  limit 200;
$$;

drop function if exists public.my_bookings();
create or replace function public.my_bookings()
returns table (
  id uuid,
  seat_request_id uuid,
  post_id uuid,
  passenger_id uuid,
  host_id uuid,
  seats smallint,
  status public.booking_status,
  created_at timestamptz,
  updated_at timestamptz,
  is_host boolean,
  other_user_id uuid,
  other_display_name text,
  other_avatar_url text,
  other_verified boolean,
  other_deleted boolean,
  pickup_title text,
  dropoff_title text,
  departure_from time,
  departure_to time,
  commute_days smallint,
  time_zone_id text,
  vehicle_make_model text,
  vehicle_color text,
  room_id uuid
)
language sql
stable
security definer
set search_path = ''
as $$
  select
    b.id, b.seat_request_id, b.post_id, b.passenger_id, b.host_id, b.seats, b.status,
    b.created_at, b.updated_at,
    (b.host_id = (select auth.uid())) as is_host,
    o.id as other_user_id,
    case when o.deleted_at is not null then 'Deleted member' else public.short_name(o.display_name) end,
    o.avatar_url as other_avatar_url,
    o.cnic_verified as other_verified,
    (o.deleted_at is not null) as other_deleted,
    p.pickup_title, p.dropoff_title, p.departure_from, p.departure_to, p.commute_days, p.time_zone_id,
    v.make_model as vehicle_make_model,
    v.color as vehicle_color,
    internal.find_chat_room(b.post_id, b.host_id, b.passenger_id) as room_id
  from public.bookings b
  join public.commute_posts p on p.id = b.post_id
  join public.profiles o
    on o.id = case when b.host_id = (select auth.uid()) then b.passenger_id else b.host_id end
  left join public.ride_offer_details d on d.post_id = b.post_id
  left join public.vehicles v on v.id = d.vehicle_id and v.deleted_at is null
  where (select auth.uid()) is not null
    and (b.passenger_id = (select auth.uid()) or b.host_id = (select auth.uid()))
    and (b.status = 'confirmed'
         or b.updated_at > now() - interval '14 days'
         or (o.deleted_at is not null and o.deleted_at > now() - interval '30 days'))
  order by b.created_at desc
  limit 200;
$$;

-- ─────────────────────────────────────────────────────────────────────────────
-- Who may call what
-- ─────────────────────────────────────────────────────────────────────────────
revoke execute on function
  internal.notify(uuid, uuid, text, text, text, jsonb),
  internal.tg_reject_deleted_member(),
  internal.ensure_chat_room(uuid, uuid, uuid),
  internal.tg_rating_ratee_active(),
  internal.anonymize_account(uuid, text, text, text),
  internal.tg_auth_user_deleted(),
  public.delete_account_begin(uuid),
  public.deleted_account_files(uuid),
  public.finish_account_deletion(uuid),
  public.unfinished_account_deletions(),
  public.purge_deleted_accounts(),
  public.report_lost_item(uuid, uuid, text),
  public.my_seat_requests(),
  public.my_bookings()
from public, anon, authenticated;

grant execute on function
  public.delete_account_begin(uuid),
  public.deleted_account_files(uuid),
  public.finish_account_deletion(uuid),
  public.unfinished_account_deletions(),
  public.purge_deleted_accounts()
to service_role;

grant execute on function
  public.report_lost_item(uuid, uuid, text),
  public.my_seat_requests(),
  public.my_bookings()
to authenticated;
