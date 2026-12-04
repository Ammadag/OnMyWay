-- OnMyWay · 08 · Server functions (called with supabase.postgrest.rpc)
--
-- Errors use PostgREST status codes so the app can map them:
--   PT401 not_authenticated · PT403 forbidden · PT404 *_not_found / post_not_available
--   PT409 version_conflict / already_requested / not_enough_seats / request_not_pending …
--   PT422 invalid input
-- The error message is a stable snake_case code; map it to AppError on the device.

-- ─────────────────────────────────────────────────────────────────────────────
-- Commute posts
-- ─────────────────────────────────────────────────────────────────────────────

-- Create (p_expected_version = null) or update (p_expected_version = last synced version).
-- A create that is replayed after it already succeeded returns the stored row unchanged.
-- p_post keys: id, post_type, status, visibility, pickup_title, pickup_lat, pickup_lng,
--   dropoff_title, dropoff_lat, dropoff_lng, departure_from, departure_to, commute_days,
--   time_zone_id, note, and either
--   offer {vehicle_id, total_seats, fuel_share_suggestion_pkr, pickup_radius_m, dropoff_radius_m,
--          ac_available, smoking_allowed, return_departure}
--   or request {seats_needed, budget_min_pkr, budget_max_pkr, latest_arrival, can_walk_to_pickup}.
-- Returns {id, version, updated_at, available_seats}.
create or replace function public.upsert_my_commute_post(p_post jsonb, p_expected_version bigint default null)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
  v_id uuid := (p_post ->> 'id')::uuid;
  v_type public.post_type := (p_post ->> 'post_type')::public.post_type;
  v_status public.post_status := coalesce((p_post ->> 'status')::public.post_status, 'active');
  v_visibility public.post_visibility := coalesce((p_post ->> 'visibility')::public.post_visibility, 'public');
  v_offer jsonb := p_post -> 'offer';
  v_request jsonb := p_post -> 'request';
  v_existing public.commute_posts%rowtype;
  v_row public.commute_posts%rowtype;
  v_details public.ride_offer_details%rowtype;
  v_total smallint;
  v_taken smallint := 0;
  v_vehicle uuid;
  v_available smallint;
begin
  if v_uid is null then
    raise exception 'not_authenticated' using errcode = 'PT401';
  end if;
  if v_id is null or v_type is null then
    raise exception 'invalid_post' using errcode = 'PT422', detail = 'id and post_type are required';
  end if;
  if v_status not in ('draft', 'active', 'paused') then
    raise exception 'invalid_status' using errcode = 'PT422';
  end if;
  if v_type = 'ride_offer' and v_offer is null then
    raise exception 'offer_details_required' using errcode = 'PT422';
  end if;
  if v_type = 'ride_request' and v_request is null then
    raise exception 'request_details_required' using errcode = 'PT422';
  end if;

  select * into v_existing from public.commute_posts where id = v_id for update;

  if found then
    if v_existing.owner_id <> v_uid then
      raise exception 'forbidden' using errcode = 'PT403';
    end if;
    if p_expected_version is null then
      select available_seats into v_available from public.ride_offer_details where post_id = v_id;
      return jsonb_build_object('id', v_existing.id, 'version', v_existing.version,
        'updated_at', v_existing.updated_at, 'available_seats', v_available);
    end if;
    if v_existing.deleted_at is not null then
      raise exception 'post_deleted' using errcode = 'PT409';
    end if;
    if v_existing.version <> p_expected_version then
      raise exception 'version_conflict' using errcode = 'PT409',
        detail = format('server version is %s', v_existing.version);
    end if;
    if v_existing.post_type <> v_type then
      raise exception 'post_type_cannot_change' using errcode = 'PT422';
    end if;

    update public.commute_posts set
      pickup_title = p_post ->> 'pickup_title',
      pickup_lat = (p_post ->> 'pickup_lat')::double precision,
      pickup_lng = (p_post ->> 'pickup_lng')::double precision,
      dropoff_title = p_post ->> 'dropoff_title',
      dropoff_lat = (p_post ->> 'dropoff_lat')::double precision,
      dropoff_lng = (p_post ->> 'dropoff_lng')::double precision,
      departure_from = (p_post ->> 'departure_from')::time,
      departure_to = (p_post ->> 'departure_to')::time,
      commute_days = (p_post ->> 'commute_days')::smallint,
      time_zone_id = coalesce(p_post ->> 'time_zone_id', 'Asia/Karachi'),
      note = nullif(btrim(p_post ->> 'note'), ''),
      visibility = v_visibility,
      status = v_status
    where id = v_id
    returning * into v_row;
  else
    insert into public.commute_posts (
      id, owner_id, post_type, pickup_title, pickup_lat, pickup_lng,
      dropoff_title, dropoff_lat, dropoff_lng, departure_from, departure_to,
      commute_days, time_zone_id, note, visibility, status
    ) values (
      v_id, v_uid, v_type,
      p_post ->> 'pickup_title',
      (p_post ->> 'pickup_lat')::double precision,
      (p_post ->> 'pickup_lng')::double precision,
      p_post ->> 'dropoff_title',
      (p_post ->> 'dropoff_lat')::double precision,
      (p_post ->> 'dropoff_lng')::double precision,
      (p_post ->> 'departure_from')::time,
      (p_post ->> 'departure_to')::time,
      (p_post ->> 'commute_days')::smallint,
      coalesce(p_post ->> 'time_zone_id', 'Asia/Karachi'),
      nullif(btrim(p_post ->> 'note'), ''),
      v_visibility, v_status
    )
    returning * into v_row;
  end if;

  if v_type = 'ride_offer' then
    v_total := (v_offer ->> 'total_seats')::smallint;
    if v_total is null then
      raise exception 'total_seats_required' using errcode = 'PT422';
    end if;
    v_vehicle := (v_offer ->> 'vehicle_id')::uuid;
    if v_vehicle is not null and not exists (
      select 1 from public.vehicles where id = v_vehicle and owner_id = v_uid and deleted_at is null
    ) then
      raise exception 'vehicle_not_found' using errcode = 'PT404';
    end if;

    select * into v_details from public.ride_offer_details where post_id = v_id for update;
    if found then
      v_taken := v_details.total_seats - v_details.available_seats;
    end if;
    if v_total < v_taken then
      raise exception 'total_seats_below_booked' using errcode = 'PT409',
        detail = format('%s seats are already booked', v_taken);
    end if;

    insert into public.ride_offer_details (
      post_id, vehicle_id, total_seats, available_seats, fuel_share_suggestion_pkr,
      pickup_radius_m, dropoff_radius_m, ac_available, smoking_allowed, return_departure
    ) values (
      v_id, v_vehicle, v_total, v_total - v_taken,
      (v_offer ->> 'fuel_share_suggestion_pkr')::integer,
      coalesce((v_offer ->> 'pickup_radius_m')::integer, 1000),
      coalesce((v_offer ->> 'dropoff_radius_m')::integer, 1000),
      coalesce((v_offer ->> 'ac_available')::boolean, false),
      coalesce((v_offer ->> 'smoking_allowed')::boolean, false),
      (v_offer ->> 'return_departure')::time
    )
    on conflict (post_id) do update set
      vehicle_id = excluded.vehicle_id,
      total_seats = excluded.total_seats,
      available_seats = excluded.available_seats,
      fuel_share_suggestion_pkr = excluded.fuel_share_suggestion_pkr,
      pickup_radius_m = excluded.pickup_radius_m,
      dropoff_radius_m = excluded.dropoff_radius_m,
      ac_available = excluded.ac_available,
      smoking_allowed = excluded.smoking_allowed,
      return_departure = excluded.return_departure;
    v_available := v_total - v_taken;
  else
    insert into public.ride_request_details (
      post_id, seats_needed, budget_min_pkr, budget_max_pkr, latest_arrival, can_walk_to_pickup
    ) values (
      v_id,
      coalesce((v_request ->> 'seats_needed')::smallint, 1),
      (v_request ->> 'budget_min_pkr')::integer,
      (v_request ->> 'budget_max_pkr')::integer,
      (v_request ->> 'latest_arrival')::time,
      coalesce((v_request ->> 'can_walk_to_pickup')::boolean, false)
    )
    on conflict (post_id) do update set
      seats_needed = excluded.seats_needed,
      budget_min_pkr = excluded.budget_min_pkr,
      budget_max_pkr = excluded.budget_max_pkr,
      latest_arrival = excluded.latest_arrival,
      can_walk_to_pickup = excluded.can_walk_to_pickup;
  end if;

  return jsonb_build_object('id', v_row.id, 'version', v_row.version,
    'updated_at', v_row.updated_at, 'available_seats', v_available);
end;
$$;

-- Soft-delete one of my posts. Cancels its open seat requests and active bookings.
-- Deleting an already deleted (or unknown) post succeeds, so outbox retries are safe.
create or replace function public.delete_my_commute_post(p_id uuid, p_expected_version bigint default null)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
  v_post public.commute_posts%rowtype;
begin
  if v_uid is null then
    raise exception 'not_authenticated' using errcode = 'PT401';
  end if;

  select * into v_post from public.commute_posts where id = p_id for update;
  if not found then
    return jsonb_build_object('id', p_id, 'deleted', true);
  end if;
  if v_post.owner_id <> v_uid then
    raise exception 'forbidden' using errcode = 'PT403';
  end if;
  if v_post.deleted_at is not null then
    return jsonb_build_object('id', p_id, 'deleted', true, 'version', v_post.version);
  end if;
  if p_expected_version is not null and v_post.version <> p_expected_version then
    raise exception 'version_conflict' using errcode = 'PT409',
      detail = format('server version is %s', v_post.version);
  end if;

  update public.commute_posts set status = 'deleted', deleted_at = now()
  where id = p_id
  returning * into v_post;

  update public.bookings set status = 'cancelled_by_host', cancelled_at = now()
  where post_id = p_id and status in ('reserved', 'confirmed');

  update public.seat_requests set status = 'cancelled', decided_at = coalesce(decided_at, now())
  where post_id = p_id and status in ('pending', 'approved');

  return jsonb_build_object('id', p_id, 'deleted', true, 'version', v_post.version);
end;
$$;

-- ─────────────────────────────────────────────────────────────────────────────
-- Seat requests and bookings (server-authoritative)
-- ─────────────────────────────────────────────────────────────────────────────

create or replace function internal.restore_seats(p_post_id uuid, p_seats smallint)
returns void
language sql
set search_path = ''
as $$
  update public.ride_offer_details
  set available_seats = least(total_seats, available_seats + p_seats)
  where post_id = p_post_id;
$$;

-- Returns the room for this post between two members, creating it if needed.
create or replace function internal.ensure_chat_room(p_post_id uuid, a uuid, b uuid)
returns uuid
language plpgsql
set search_path = ''
as $$
declare
  v_room uuid;
begin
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

-- Ask for seats on a ride offer. p_request_id is generated on the device (safe to retry).
create or replace function public.request_seat(
  p_request_id uuid,
  p_post_id uuid,
  p_seats smallint default 1,
  p_message text default null
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
  v_post public.commute_posts%rowtype;
  v_req public.seat_requests%rowtype;
begin
  if v_uid is null then
    raise exception 'not_authenticated' using errcode = 'PT401';
  end if;

  select * into v_req from public.seat_requests where id = p_request_id;
  if found then
    if v_req.requester_id <> v_uid then
      raise exception 'forbidden' using errcode = 'PT403';
    end if;
    return to_jsonb(v_req);
  end if;

  select * into v_post from public.commute_posts where id = p_post_id;
  if not found or v_post.deleted_at is not null or v_post.status <> 'active'
     or public.is_blocked_between(v_uid, v_post.owner_id) then
    raise exception 'post_not_available' using errcode = 'PT404';
  end if;
  if v_post.post_type <> 'ride_offer' then
    raise exception 'not_a_ride_offer' using errcode = 'PT422';
  end if;
  if v_post.owner_id = v_uid then
    raise exception 'cannot_request_own_post' using errcode = 'PT422';
  end if;
  if p_seats is null or p_seats not between 1 and 4 then
    raise exception 'invalid_seats' using errcode = 'PT422';
  end if;

  begin
    insert into public.seat_requests (id, post_id, requester_id, host_id, seats, message)
    values (p_request_id, p_post_id, v_uid, v_post.owner_id, p_seats, nullif(btrim(p_message), ''))
    returning * into v_req;
  exception when unique_violation then
    raise exception 'already_requested' using errcode = 'PT409';
  end;

  return to_jsonb(v_req);
end;
$$;

-- Car owner approves: locks the offer, checks seats, decrements, creates the booking and chat room.
-- Returns {request, booking, room_id}. Approving an already approved request returns the same result.
create or replace function public.approve_seat_request(p_request_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
  v_req public.seat_requests%rowtype;
  v_offer public.ride_offer_details%rowtype;
  v_booking public.bookings%rowtype;
  v_room uuid;
begin
  if v_uid is null then
    raise exception 'not_authenticated' using errcode = 'PT401';
  end if;

  select * into v_req from public.seat_requests where id = p_request_id for update;
  if not found then
    raise exception 'request_not_found' using errcode = 'PT404';
  end if;
  if v_req.host_id <> v_uid then
    raise exception 'forbidden' using errcode = 'PT403';
  end if;

  if v_req.status = 'approved' then
    select * into v_booking from public.bookings where seat_request_id = v_req.id;
    v_room := internal.ensure_chat_room(v_req.post_id, v_req.host_id, v_req.requester_id);
    return jsonb_build_object('request', to_jsonb(v_req), 'booking', to_jsonb(v_booking), 'room_id', v_room);
  end if;
  if v_req.status <> 'pending' then
    raise exception 'request_not_pending' using errcode = 'PT409';
  end if;

  if not exists (
    select 1 from public.commute_posts
    where id = v_req.post_id and status = 'active' and deleted_at is null
  ) then
    raise exception 'post_not_active' using errcode = 'PT409';
  end if;

  select * into v_offer from public.ride_offer_details where post_id = v_req.post_id for update;
  if not found then
    raise exception 'post_not_available' using errcode = 'PT404';
  end if;
  if v_offer.available_seats < v_req.seats then
    raise exception 'not_enough_seats' using errcode = 'PT409',
      detail = format('%s seat(s) left', v_offer.available_seats);
  end if;

  update public.ride_offer_details
  set available_seats = available_seats - v_req.seats
  where post_id = v_req.post_id;

  update public.seat_requests set status = 'approved', decided_at = now()
  where id = v_req.id
  returning * into v_req;

  insert into public.bookings (seat_request_id, post_id, passenger_id, host_id, seats, status)
  values (v_req.id, v_req.post_id, v_req.requester_id, v_req.host_id, v_req.seats, 'confirmed')
  returning * into v_booking;

  v_room := internal.ensure_chat_room(v_req.post_id, v_req.host_id, v_req.requester_id);

  return jsonb_build_object('request', to_jsonb(v_req), 'booking', to_jsonb(v_booking), 'room_id', v_room);
end;
$$;

create or replace function public.reject_seat_request(p_request_id uuid)
returns jsonb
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

  select * into v_req from public.seat_requests where id = p_request_id for update;
  if not found then
    raise exception 'request_not_found' using errcode = 'PT404';
  end if;
  if v_req.host_id <> v_uid then
    raise exception 'forbidden' using errcode = 'PT403';
  end if;
  if v_req.status = 'rejected' then
    return to_jsonb(v_req);
  end if;
  if v_req.status <> 'pending' then
    raise exception 'request_not_pending' using errcode = 'PT409';
  end if;

  update public.seat_requests set status = 'rejected', decided_at = now()
  where id = v_req.id
  returning * into v_req;

  return to_jsonb(v_req);
end;
$$;

-- Requester withdraws. If it was already approved, the booking is cancelled and the seats come back.
create or replace function public.cancel_seat_request(p_request_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
  v_req public.seat_requests%rowtype;
  v_booking public.bookings%rowtype;
begin
  if v_uid is null then
    raise exception 'not_authenticated' using errcode = 'PT401';
  end if;

  select * into v_req from public.seat_requests where id = p_request_id for update;
  if not found then
    raise exception 'request_not_found' using errcode = 'PT404';
  end if;
  if v_req.requester_id <> v_uid then
    raise exception 'forbidden' using errcode = 'PT403';
  end if;
  if v_req.status = 'cancelled' then
    return to_jsonb(v_req);
  end if;
  if v_req.status not in ('pending', 'approved') then
    raise exception 'request_not_open' using errcode = 'PT409';
  end if;

  if v_req.status = 'approved' then
    select * into v_booking from public.bookings where seat_request_id = v_req.id for update;
    if found and v_booking.status in ('reserved', 'confirmed') then
      update public.bookings set status = 'cancelled_by_passenger', cancelled_at = now()
      where id = v_booking.id;
      perform internal.restore_seats(v_req.post_id, v_req.seats);
    end if;
  end if;

  update public.seat_requests set status = 'cancelled', decided_at = coalesce(decided_at, now())
  where id = v_req.id
  returning * into v_req;

  return to_jsonb(v_req);
end;
$$;

-- Passenger or car owner cancels a booking. Seats are restored.
create or replace function public.cancel_booking(p_booking_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
  v_booking public.bookings%rowtype;
begin
  if v_uid is null then
    raise exception 'not_authenticated' using errcode = 'PT401';
  end if;

  select * into v_booking from public.bookings where id = p_booking_id for update;
  if not found then
    raise exception 'booking_not_found' using errcode = 'PT404';
  end if;
  if v_uid not in (v_booking.passenger_id, v_booking.host_id) then
    raise exception 'forbidden' using errcode = 'PT403';
  end if;
  if v_booking.status in ('cancelled_by_passenger', 'cancelled_by_host') then
    return to_jsonb(v_booking);
  end if;
  if v_booking.status not in ('reserved', 'confirmed') then
    raise exception 'booking_not_cancellable' using errcode = 'PT409';
  end if;

  update public.bookings
  set status = case when v_uid = v_booking.host_id
                    then 'cancelled_by_host'::public.booking_status
                    else 'cancelled_by_passenger'::public.booking_status end,
      cancelled_at = now()
  where id = v_booking.id
  returning * into v_booking;

  perform internal.restore_seats(v_booking.post_id, v_booking.seats);

  update public.seat_requests set status = 'cancelled'
  where id = v_booking.seat_request_id and status = 'approved';

  return to_jsonb(v_booking);
end;
$$;

-- ─────────────────────────────────────────────────────────────────────────────
-- Chat
-- ─────────────────────────────────────────────────────────────────────────────

-- Open (or reuse) the chat with the owner of a post. Returns the room id.
create or replace function public.open_chat_room(p_post_id uuid)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
  v_post public.commute_posts%rowtype;
begin
  if v_uid is null then
    raise exception 'not_authenticated' using errcode = 'PT401';
  end if;

  select * into v_post from public.commute_posts where id = p_post_id;
  if not found or v_post.deleted_at is not null or public.is_blocked_between(v_uid, v_post.owner_id) then
    raise exception 'post_not_available' using errcode = 'PT404';
  end if;
  if v_post.owner_id = v_uid then
    raise exception 'cannot_chat_with_self' using errcode = 'PT422';
  end if;

  return internal.ensure_chat_room(p_post_id, v_post.owner_id, v_uid);
end;
$$;

-- ─────────────────────────────────────────────────────────────────────────────
-- Feed (other people's posts, approximate locations only)
-- ─────────────────────────────────────────────────────────────────────────────

create type public.feed_post as (
  post_id uuid,
  owner_id uuid,
  owner_display_name text,
  owner_avatar_url text,
  owner_verified boolean,
  owner_rating numeric,
  owner_completed_commutes integer,
  post_type public.post_type,
  status public.post_status,
  approx_pickup_title text,
  approx_pickup_lat double precision,
  approx_pickup_lng double precision,
  approx_dropoff_title text,
  approx_dropoff_lat double precision,
  approx_dropoff_lng double precision,
  departure_from time,
  departure_to time,
  commute_days smallint,
  time_zone_id text,
  note text,
  available_seats smallint,
  total_seats smallint,
  fuel_share_suggestion_pkr integer,
  ac_available boolean,
  smoking_allowed boolean,
  return_departure time,
  seats_needed smallint,
  budget_min_pkr integer,
  budget_max_pkr integer,
  latest_arrival time,
  can_walk_to_pickup boolean,
  pickup_distance_m integer,
  server_updated_at timestamptz
);

-- Internal view: never exposed through the API (schema "internal").
create or replace view internal.feed_posts as
select
  p.id as post_id,
  p.owner_id,
  public.short_name(o.display_name) as owner_display_name,
  o.avatar_url as owner_avatar_url,
  o.cnic_verified as owner_verified,
  (select round(avg(rt.stars)::numeric, 1) from public.ratings rt where rt.ratee_id = p.owner_id) as owner_rating,
  (select count(*)::integer from public.bookings b
    where (b.host_id = p.owner_id or b.passenger_id = p.owner_id)
      and b.status in ('confirmed', 'completed')) as owner_completed_commutes,
  p.post_type,
  p.status,
  p.pickup_title as approx_pickup_title,
  internal.approx(p.pickup_lat) as approx_pickup_lat,
  internal.approx(p.pickup_lng) as approx_pickup_lng,
  p.dropoff_title as approx_dropoff_title,
  internal.approx(p.dropoff_lat) as approx_dropoff_lat,
  internal.approx(p.dropoff_lng) as approx_dropoff_lng,
  p.departure_from,
  p.departure_to,
  p.commute_days,
  p.time_zone_id,
  p.note,
  d.available_seats,
  d.total_seats,
  d.fuel_share_suggestion_pkr,
  d.ac_available,
  d.smoking_allowed,
  d.return_departure,
  r.seats_needed,
  r.budget_min_pkr,
  r.budget_max_pkr,
  r.latest_arrival,
  r.can_walk_to_pickup,
  p.updated_at as server_updated_at,
  -- filter-only columns (not returned to the app)
  p.visibility,
  p.deleted_at,
  o.deleted_at as owner_deleted_at,
  p.pickup_geog,
  p.dropoff_geog,
  d.pickup_radius_m,
  d.dropoff_radius_m
from public.commute_posts p
join public.profiles o on o.id = p.owner_id
left join public.ride_offer_details d on d.post_id = p.id
left join public.ride_request_details r on r.post_id = p.id;

revoke all on internal.feed_posts from public;

-- Posts matching a commute. Radii are in metres; p_days uses the same bitmask as commute_days.
create or replace function public.match_feed(
  p_pickup_lat double precision,
  p_pickup_lng double precision,
  p_pickup_radius_m integer default 1500,
  p_dropoff_lat double precision default null,
  p_dropoff_lng double precision default null,
  p_dropoff_radius_m integer default 2000,
  p_post_type public.post_type default null,
  p_depart_around time default null,
  p_depart_tolerance_min integer default 45,
  p_days smallint default 127,
  p_limit integer default 30,
  p_offset integer default 0
)
returns setof public.feed_post
language sql
stable
security definer
set search_path = ''
as $$
  with origin as (
    select
      extensions.st_setsrid(extensions.st_makepoint(p_pickup_lng, p_pickup_lat), 4326)::extensions.geography as pickup_pt,
      case when p_dropoff_lat is null or p_dropoff_lng is null then null
           else extensions.st_setsrid(extensions.st_makepoint(p_dropoff_lng, p_dropoff_lat), 4326)::extensions.geography
      end as dropoff_pt
  )
  select
    f.post_id, f.owner_id, f.owner_display_name, f.owner_avatar_url, f.owner_verified,
    f.owner_rating, f.owner_completed_commutes, f.post_type, f.status,
    f.approx_pickup_title, f.approx_pickup_lat, f.approx_pickup_lng,
    f.approx_dropoff_title, f.approx_dropoff_lat, f.approx_dropoff_lng,
    f.departure_from, f.departure_to, f.commute_days, f.time_zone_id, f.note,
    f.available_seats, f.total_seats, f.fuel_share_suggestion_pkr, f.ac_available,
    f.smoking_allowed, f.return_departure,
    f.seats_needed, f.budget_min_pkr, f.budget_max_pkr, f.latest_arrival, f.can_walk_to_pickup,
    (round(extensions.st_distance(f.pickup_geog, o.pickup_pt) / 100) * 100)::integer as pickup_distance_m,
    f.server_updated_at
  from internal.feed_posts f
  cross join origin o
  where (select auth.uid()) is not null
    and f.owner_id <> (select auth.uid())
    and f.status = 'active'
    and f.deleted_at is null
    and f.owner_deleted_at is null
    and f.visibility = 'public'
    and (p_post_type is null or f.post_type = p_post_type)
    and (f.commute_days & coalesce(p_days, 127)::smallint) <> 0
    and extensions.st_dwithin(f.pickup_geog, o.pickup_pt, least(coalesce(p_pickup_radius_m, 1500), 20000) + coalesce(f.pickup_radius_m, 0))
    and (o.dropoff_pt is null
         or extensions.st_dwithin(f.dropoff_geog, o.dropoff_pt, least(coalesce(p_dropoff_radius_m, 2000), 20000) + coalesce(f.dropoff_radius_m, 0)))
    and (p_depart_around is null
         or extract(epoch from p_depart_around)
            between extract(epoch from f.departure_from) - coalesce(p_depart_tolerance_min, 45) * 60
                and extract(epoch from f.departure_to) + coalesce(p_depart_tolerance_min, 45) * 60)
    and (f.post_type <> 'ride_offer' or f.available_seats > 0)
    and not public.is_blocked_between((select auth.uid()), f.owner_id)
  order by extensions.st_distance(f.pickup_geog, o.pickup_pt), f.departure_from
  limit least(greatest(coalesce(p_limit, 30), 1), 100)
  offset greatest(coalesce(p_offset, 0), 0);
$$;

-- One post for the detail screen: visible if active/paused and not blocked, if it is mine,
-- or if I have a seat request on it.
create or replace function public.get_feed_post(p_post_id uuid)
returns setof public.feed_post
language sql
stable
security definer
set search_path = ''
as $$
  select
    f.post_id, f.owner_id, f.owner_display_name, f.owner_avatar_url, f.owner_verified,
    f.owner_rating, f.owner_completed_commutes, f.post_type, f.status,
    f.approx_pickup_title, f.approx_pickup_lat, f.approx_pickup_lng,
    f.approx_dropoff_title, f.approx_dropoff_lat, f.approx_dropoff_lng,
    f.departure_from, f.departure_to, f.commute_days, f.time_zone_id, f.note,
    f.available_seats, f.total_seats, f.fuel_share_suggestion_pkr, f.ac_available,
    f.smoking_allowed, f.return_departure,
    f.seats_needed, f.budget_min_pkr, f.budget_max_pkr, f.latest_arrival, f.can_walk_to_pickup,
    null::integer as pickup_distance_m,
    f.server_updated_at
  from internal.feed_posts f
  where (select auth.uid()) is not null
    and f.post_id = p_post_id
    and f.deleted_at is null
    and (
      f.owner_id = (select auth.uid())
      or exists (select 1 from public.seat_requests s
                 where s.post_id = f.post_id and s.requester_id = (select auth.uid()))
      or (f.status in ('active', 'paused')
          and f.visibility <> 'hidden'
          and f.owner_deleted_at is null
          and not public.is_blocked_between((select auth.uid()), f.owner_id))
    );
$$;

-- ─────────────────────────────────────────────────────────────────────────────
-- Push tokens
-- ─────────────────────────────────────────────────────────────────────────────

create or replace function public.register_push_token(p_token text, p_platform text)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  if auth.uid() is null then
    raise exception 'not_authenticated' using errcode = 'PT401';
  end if;
  if p_platform not in ('android', 'ios') or coalesce(btrim(p_token), '') = '' then
    raise exception 'invalid_push_token' using errcode = 'PT422';
  end if;
  insert into public.device_push_tokens (token, user_id, platform)
  values (p_token, auth.uid(), p_platform)
  on conflict (token) do update
    set user_id = excluded.user_id, platform = excluded.platform, updated_at = now();
end;
$$;

-- ─────────────────────────────────────────────────────────────────────────────
-- Who may call what
-- ─────────────────────────────────────────────────────────────────────────────

revoke execute on all functions in schema public from public, anon, authenticated;
revoke execute on all functions in schema internal from public, anon, authenticated;

grant execute on function
  public.upsert_my_commute_post(jsonb, bigint),
  public.delete_my_commute_post(uuid, bigint),
  public.request_seat(uuid, uuid, smallint, text),
  public.approve_seat_request(uuid),
  public.reject_seat_request(uuid),
  public.cancel_seat_request(uuid),
  public.cancel_booking(uuid),
  public.open_chat_room(uuid),
  public.match_feed(double precision, double precision, integer, double precision, double precision,
                    integer, public.post_type, time, integer, smallint, integer, integer),
  public.get_feed_post(uuid),
  public.register_push_token(text, text),
  -- used inside row-level-security policies, so signed-in members must be able to run them
  public.is_blocked_between(uuid, uuid),
  public.is_room_member(uuid),
  public.room_has_block(uuid),
  public.short_name(text)
to authenticated;
