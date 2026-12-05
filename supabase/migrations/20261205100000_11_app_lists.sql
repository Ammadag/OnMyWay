-- OnMyWay · 11 · Lists for the app (seat requests, bookings, chat rooms) and chat writes
-- The app reads these lists with one call each instead of joining tables itself.
-- Other members always appear with a short name ("Hamza R.").
-- Safe to run more than once.

-- ─────────────────────────────────────────────────────────────────────────────
-- Helper: the existing two-person room for a post, without creating one
-- ─────────────────────────────────────────────────────────────────────────────
create or replace function internal.find_chat_room(p_post_id uuid, a uuid, b uuid)
returns uuid
language sql
stable
set search_path = ''
as $$
  select r.id
  from public.chat_rooms r
  where r.post_id is not distinct from p_post_id
    and exists (select 1 from public.chat_room_members m where m.room_id = r.id and m.user_id = a)
    and exists (select 1 from public.chat_room_members m where m.room_id = r.id and m.user_id = b)
    and (select count(*) from public.chat_room_members m where m.room_id = r.id) = 2
  limit 1;
$$;

-- ─────────────────────────────────────────────────────────────────────────────
-- my_seat_requests: requests I sent (is_incoming = false) and requests for my posts (true).
-- Open ones (pending / approved) always; closed ones from the last 14 days.
-- ─────────────────────────────────────────────────────────────────────────────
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
    public.short_name(o.display_name) as other_display_name,
    o.avatar_url as other_avatar_url,
    o.cnic_verified as other_verified,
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

-- ─────────────────────────────────────────────────────────────────────────────
-- my_bookings: bookings where I am the passenger or the car owner.
-- Confirmed ones always; others from the last 14 days.
-- The car's model and colour are shared with the passenger once the booking exists
-- (never the registration number).
-- ─────────────────────────────────────────────────────────────────────────────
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
    public.short_name(o.display_name) as other_display_name,
    o.avatar_url as other_avatar_url,
    o.cnic_verified as other_verified,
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
    and (b.status = 'confirmed' or b.updated_at > now() - interval '14 days')
  order by b.created_at desc
  limit 200;
$$;

-- ─────────────────────────────────────────────────────────────────────────────
-- my_chat_rooms: my rooms with the other member, the post, the last message and unread count.
-- ─────────────────────────────────────────────────────────────────────────────
create or replace function public.my_chat_rooms()
returns table (
  room_id uuid,
  post_id uuid,
  other_user_id uuid,
  other_display_name text,
  other_avatar_url text,
  other_verified boolean,
  pickup_title text,
  dropoff_title text,
  last_message_body text,
  last_message_sender_id uuid,
  last_message_at timestamptz,
  my_last_read_at timestamptz,
  unread_count integer,
  created_at timestamptz
)
language sql
stable
security definer
set search_path = ''
as $$
  select
    r.id as room_id,
    r.post_id,
    o.id as other_user_id,
    public.short_name(o.display_name) as other_display_name,
    o.avatar_url as other_avatar_url,
    o.cnic_verified as other_verified,
    p.pickup_title,
    p.dropoff_title,
    lm.body as last_message_body,
    lm.sender_id as last_message_sender_id,
    lm.created_at as last_message_at,
    me.last_read_at as my_last_read_at,
    (select count(*)::integer from public.chat_messages m
      where m.room_id = r.id
        and m.sender_id <> (select auth.uid())
        and m.created_at > coalesce(me.last_read_at, '-infinity'::timestamptz)) as unread_count,
    r.created_at
  from public.chat_room_members me
  join public.chat_rooms r on r.id = me.room_id
  join public.chat_room_members other on other.room_id = r.id and other.user_id <> me.user_id
  join public.profiles o on o.id = other.user_id
  left join public.commute_posts p on p.id = r.post_id
  left join lateral (
    select m.body, m.sender_id, m.created_at
    from public.chat_messages m
    where m.room_id = r.id
    order by m.created_at desc
    limit 1
  ) lm on true
  where me.user_id = (select auth.uid())
  order by coalesce(lm.created_at, r.created_at) desc
  limit 200;
$$;

-- ─────────────────────────────────────────────────────────────────────────────
-- open_request_chat: the car owner (or the requester) opens the room for a seat request,
-- e.g. to ask a question before approving.
-- ─────────────────────────────────────────────────────────────────────────────
create or replace function public.open_request_chat(p_request_id uuid)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
  v_req public.seat_requests%rowtype;
begin
  if v_uid is null then
    raise exception 'not_authenticated' using errcode = 'PT401';
  end if;
  select * into v_req from public.seat_requests where id = p_request_id;
  if not found or (v_req.requester_id <> v_uid and v_req.host_id <> v_uid) then
    raise exception 'request_not_found' using errcode = 'PT404';
  end if;
  if public.is_blocked_between(v_req.requester_id, v_req.host_id) then
    raise exception 'request_not_found' using errcode = 'PT404';
  end if;
  return internal.ensure_chat_room(v_req.post_id, v_req.host_id, v_req.requester_id);
end;
$$;

-- ─────────────────────────────────────────────────────────────────────────────
-- send_chat_message: repeat-safe send (same id twice = one message). Returns the stored message.
-- ─────────────────────────────────────────────────────────────────────────────
create or replace function public.send_chat_message(p_id uuid, p_room_id uuid, p_body text)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
  v_msg public.chat_messages%rowtype;
begin
  if v_uid is null then
    raise exception 'not_authenticated' using errcode = 'PT401';
  end if;

  select * into v_msg from public.chat_messages where id = p_id;
  if found then
    if v_msg.sender_id <> v_uid then
      raise exception 'forbidden' using errcode = 'PT403';
    end if;
    return to_jsonb(v_msg);
  end if;

  if not exists (select 1 from public.chat_room_members where room_id = p_room_id and user_id = v_uid) then
    raise exception 'room_not_found' using errcode = 'PT404';
  end if;
  if exists (
    select 1 from public.chat_room_members m
    where m.room_id = p_room_id and m.user_id <> v_uid and public.is_blocked_between(v_uid, m.user_id)
  ) then
    raise exception 'blocked' using errcode = 'PT403';
  end if;
  if p_body is null or char_length(btrim(p_body)) not between 1 and 2000 then
    raise exception 'invalid_message' using errcode = 'PT422';
  end if;

  insert into public.chat_messages (id, room_id, sender_id, body)
  values (p_id, p_room_id, v_uid, btrim(p_body))
  on conflict (id) do nothing;

  select * into v_msg from public.chat_messages where id = p_id;
  return to_jsonb(v_msg);
end;
$$;

-- ─────────────────────────────────────────────────────────────────────────────
-- mark_chat_read: moves my read marker forward only (never back), so retries are safe.
-- ─────────────────────────────────────────────────────────────────────────────
create or replace function public.mark_chat_read(p_room_id uuid, p_read_at timestamptz default null)
returns timestamptz
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
  v_at timestamptz;
begin
  if v_uid is null then
    raise exception 'not_authenticated' using errcode = 'PT401';
  end if;
  update public.chat_room_members
  set last_read_at = greatest(coalesce(last_read_at, '-infinity'::timestamptz), least(coalesce(p_read_at, now()), now()))
  where room_id = p_room_id and user_id = v_uid
  returning last_read_at into v_at;
  if not found then
    raise exception 'room_not_found' using errcode = 'PT404';
  end if;
  return v_at;
end;
$$;

-- ─────────────────────────────────────────────────────────────────────────────
-- Who may call what
-- ─────────────────────────────────────────────────────────────────────────────
revoke execute on function
  internal.find_chat_room(uuid, uuid, uuid),
  public.my_seat_requests(),
  public.my_bookings(),
  public.my_chat_rooms(),
  public.open_request_chat(uuid),
  public.send_chat_message(uuid, uuid, text),
  public.mark_chat_read(uuid, timestamptz)
from public, anon;

grant execute on function
  public.my_seat_requests(),
  public.my_bookings(),
  public.my_chat_rooms(),
  public.open_request_chat(uuid),
  public.send_chat_message(uuid, uuid, text),
  public.mark_chat_read(uuid, timestamptz)
to authenticated;
