-- OnMyWay · 12 · Notifications (push)
-- Database events write one row per recipient into public.notifications.
-- A Database Webhook (INSERT on notifications) calls the Edge Function "send-push",
-- which delivers the row through Firebase Cloud Messaging and sets sent_at.
-- The recipient is always the other member, never the one who did the action.
-- Members who blocked each other are never notified about each other.
-- Safe to run more than once.

create table if not exists public.notifications (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles (id) on delete cascade,
  kind text not null check (kind in (
    'seat_request', 'seat_approved', 'seat_declined', 'request_withdrawn',
    'ride_unavailable', 'booking_cancelled', 'chat_message'
  )),
  title text not null check (char_length(title) between 1 and 80),
  body text not null check (char_length(body) between 1 and 200),
  -- string values only (FCM data payload): {"type": ..., "room_id" | "request_id" | "post_id": ...}
  data jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now(),
  sent_at timestamptz,
  read_at timestamptz
);

create index if not exists notifications_user_created_idx on public.notifications (user_id, created_at desc);

alter table public.notifications enable row level security;

drop policy if exists "Members read their notifications" on public.notifications;
create policy "Members read their notifications" on public.notifications for select to authenticated
  using (user_id = (select auth.uid()));

drop policy if exists "Members mark their notifications read" on public.notifications;
create policy "Members mark their notifications read" on public.notifications for update to authenticated
  using (user_id = (select auth.uid()))
  with check (user_id = (select auth.uid()));

revoke all on public.notifications from anon;
revoke insert, update, delete on public.notifications from authenticated;
grant update (read_at) on public.notifications to authenticated;

-- ─────────────────────────────────────────────────────────────────────────────
-- Helpers
-- ─────────────────────────────────────────────────────────────────────────────
create or replace function internal.notify(
  p_user uuid, p_about uuid, p_kind text, p_title text, p_body text, p_data jsonb
)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  if p_user is null or p_user = p_about then
    return;
  end if;
  if p_about is not null and public.is_blocked_between(p_user, p_about) then
    return;
  end if;
  insert into public.notifications (user_id, kind, title, body, data)
  values (p_user, p_kind, left(p_title, 80), left(p_body, 200), p_data);
end;
$$;

create or replace function internal.member_name(p_user uuid)
returns text
language sql
stable
security definer
set search_path = ''
as $$
  select coalesce((select public.short_name(display_name) from public.profiles where id = p_user), 'A member');
$$;

create or replace function internal.post_route(p_post uuid)
returns text
language sql
stable
security definer
set search_path = ''
as $$
  select coalesce((select pickup_title || ' → ' || dropoff_title from public.commute_posts where id = p_post), 'your ride');
$$;

-- ─────────────────────────────────────────────────────────────────────────────
-- Seat requests
-- ─────────────────────────────────────────────────────────────────────────────
create or replace function internal.tg_notify_seat_request()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_actor uuid := auth.uid();
  v_data jsonb := jsonb_build_object('type', 'seat_request', 'request_id', new.id::text, 'post_id', new.post_id::text);
begin
  if tg_op = 'INSERT' then
    if new.status = 'pending' then
      perform internal.notify(new.host_id, new.requester_id, 'seat_request', 'New seat request',
        internal.member_name(new.requester_id) || ' asked for ' || new.seats ||
        case when new.seats = 1 then ' seat' else ' seats' end || ' · ' || internal.post_route(new.post_id),
        v_data);
    end if;
    return new;
  end if;

  if new.status is not distinct from old.status then
    return new;
  end if;

  if new.status = 'approved' then
    perform internal.notify(new.requester_id, new.host_id, 'seat_approved', 'Seat confirmed',
      internal.member_name(new.host_id) || ' approved your seat · ' || internal.post_route(new.post_id),
      v_data);
  elsif new.status = 'rejected' then
    perform internal.notify(new.requester_id, new.host_id, 'seat_declined', 'Seat request declined',
      internal.member_name(new.host_id) || ' can''t take you on ' || internal.post_route(new.post_id),
      v_data);
  elsif new.status = 'cancelled' and old.status = 'pending' then
    -- An approved request that is cancelled is reported by the booking trigger instead.
    if v_actor = new.requester_id then
      perform internal.notify(new.host_id, new.requester_id, 'request_withdrawn', 'Seat request withdrawn',
        internal.member_name(new.requester_id) || ' withdrew their request · ' || internal.post_route(new.post_id),
        v_data);
    else
      perform internal.notify(new.requester_id, new.host_id, 'ride_unavailable', 'Ride no longer available',
        internal.post_route(new.post_id) || ' was removed by ' || internal.member_name(new.host_id),
        v_data);
    end if;
  end if;
  return new;
end;
$$;

drop trigger if exists seat_requests_notify on public.seat_requests;
create trigger seat_requests_notify
  after insert or update of status on public.seat_requests
  for each row execute function internal.tg_notify_seat_request();

-- ─────────────────────────────────────────────────────────────────────────────
-- Bookings
-- ─────────────────────────────────────────────────────────────────────────────
create or replace function internal.tg_notify_booking()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_data jsonb := jsonb_build_object('type', 'booking', 'booking_id', new.id::text, 'post_id', new.post_id::text);
begin
  if new.status is not distinct from old.status then
    return new;
  end if;
  if new.status = 'cancelled_by_passenger' then
    perform internal.notify(new.host_id, new.passenger_id, 'booking_cancelled', 'Booking cancelled',
      internal.member_name(new.passenger_id) || ' cancelled their seat · ' || internal.post_route(new.post_id),
      v_data);
  elsif new.status = 'cancelled_by_host' then
    perform internal.notify(new.passenger_id, new.host_id, 'booking_cancelled', 'Booking cancelled',
      internal.member_name(new.host_id) || ' cancelled your seat · ' || internal.post_route(new.post_id),
      v_data);
  end if;
  return new;
end;
$$;

drop trigger if exists bookings_notify on public.bookings;
create trigger bookings_notify
  after update of status on public.bookings
  for each row execute function internal.tg_notify_booking();

-- ─────────────────────────────────────────────────────────────────────────────
-- Chat messages
-- ─────────────────────────────────────────────────────────────────────────────
create or replace function internal.tg_notify_chat_message()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  m record;
  v_body text := btrim(regexp_replace(new.body, '\s+', ' ', 'g'));
begin
  for m in
    select user_id from public.chat_room_members where room_id = new.room_id and user_id <> new.sender_id
  loop
    perform internal.notify(m.user_id, new.sender_id, 'chat_message', internal.member_name(new.sender_id),
      case when char_length(v_body) > 140 then left(v_body, 139) || '…' else v_body end,
      jsonb_build_object('type', 'chat', 'room_id', new.room_id::text));
  end loop;
  return new;
end;
$$;

drop trigger if exists chat_messages_notify on public.chat_messages;
create trigger chat_messages_notify
  after insert on public.chat_messages
  for each row execute function internal.tg_notify_chat_message();

-- ─────────────────────────────────────────────────────────────────────────────
-- Who may call what (helpers and trigger functions are internal only)
-- ─────────────────────────────────────────────────────────────────────────────
revoke execute on function
  internal.notify(uuid, uuid, text, text, text, jsonb),
  internal.member_name(uuid),
  internal.post_route(uuid),
  internal.tg_notify_seat_request(),
  internal.tg_notify_booking(),
  internal.tg_notify_chat_message()
from public, anon, authenticated;
