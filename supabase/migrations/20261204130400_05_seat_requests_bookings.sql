-- OnMyWay · 05 · Seat requests and bookings
-- Read directly (requester and car owner only). Every change goes through the
-- server-authoritative functions in 08 — seats are never decremented on the device.

create table public.seat_requests (
  id uuid primary key, -- generated on the device, so retries are safe
  post_id uuid not null references public.commute_posts (id) on delete cascade,
  requester_id uuid not null references public.profiles (id) on delete cascade,
  host_id uuid not null references public.profiles (id) on delete cascade,
  seats smallint not null check (seats between 1 and 4),
  message text check (char_length(message) <= 280),
  status public.seat_request_status not null default 'pending',
  decided_at timestamptz,
  version bigint not null default 1,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint not_own_post check (requester_id <> host_id)
);

-- One open (pending or approved) request per member per post.
create unique index seat_requests_one_open_idx
  on public.seat_requests (post_id, requester_id)
  where status in ('pending', 'approved');
create index seat_requests_host_idx on public.seat_requests (host_id, status);
create index seat_requests_requester_idx on public.seat_requests (requester_id, status);

create trigger seat_requests_touch
  before update on public.seat_requests
  for each row execute function public.tg_touch_versioned();

create table public.bookings (
  id uuid primary key default gen_random_uuid(),
  seat_request_id uuid not null unique references public.seat_requests (id) on delete cascade,
  post_id uuid not null references public.commute_posts (id) on delete cascade,
  passenger_id uuid not null references public.profiles (id) on delete cascade,
  host_id uuid not null references public.profiles (id) on delete cascade,
  seats smallint not null check (seats between 1 and 4),
  status public.booking_status not null default 'confirmed',
  cancelled_at timestamptz,
  version bigint not null default 1,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index bookings_passenger_idx on public.bookings (passenger_id, status);
create index bookings_host_idx on public.bookings (host_id, status);
create index bookings_post_idx on public.bookings (post_id);

create trigger bookings_touch
  before update on public.bookings
  for each row execute function public.tg_touch_versioned();

alter table public.seat_requests enable row level security;
alter table public.bookings enable row level security;

create policy "Requester and car owner read seat requests"
  on public.seat_requests for select to authenticated
  using (requester_id = (select auth.uid()) or host_id = (select auth.uid()));

create policy "Passenger and car owner read bookings"
  on public.bookings for select to authenticated
  using (passenger_id = (select auth.uid()) or host_id = (select auth.uid()));

revoke insert, update, delete on public.seat_requests, public.bookings from anon, authenticated;
