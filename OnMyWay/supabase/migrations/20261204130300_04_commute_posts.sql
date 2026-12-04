-- OnMyWay · 04 · Commute posts
-- One post table for both ride offers and ride requests, plus one details table per type.
-- IDs are generated on the device. Members never read or write these tables directly except
-- their OWN posts (read). All writes go through the functions in 08 so versions, seats and
-- details stay consistent. Other people's posts are read through match_feed / get_feed_post,
-- which return approximate locations only.

create table public.commute_posts (
  id uuid primary key, -- generated on the device
  owner_id uuid not null references public.profiles (id) on delete cascade,
  post_type public.post_type not null,
  pickup_title text not null check (char_length(pickup_title) between 2 and 80),
  pickup_lat double precision not null check (pickup_lat between -90 and 90),
  pickup_lng double precision not null check (pickup_lng between -180 and 180),
  dropoff_title text not null check (char_length(dropoff_title) between 2 and 80),
  dropoff_lat double precision not null check (dropoff_lat between -90 and 90),
  dropoff_lng double precision not null check (dropoff_lng between -180 and 180),
  pickup_geog extensions.geography(point, 4326), -- filled by trigger
  dropoff_geog extensions.geography(point, 4326), -- filled by trigger
  departure_from time not null,
  departure_to time not null,
  commute_days smallint not null check (commute_days between 1 and 127), -- bit 0 = Monday … bit 6 = Sunday
  time_zone_id text not null default 'Asia/Karachi',
  note text check (char_length(note) <= 280),
  visibility public.post_visibility not null default 'public',
  status public.post_status not null default 'active',
  version bigint not null default 1,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  deleted_at timestamptz,
  constraint departure_window_order check (departure_to >= departure_from)
);

create index commute_posts_owner_idx on public.commute_posts (owner_id);
create index commute_posts_status_type_idx on public.commute_posts (status, post_type) where deleted_at is null;
create index commute_posts_pickup_geog_idx on public.commute_posts using gist (pickup_geog);
create index commute_posts_dropoff_geog_idx on public.commute_posts using gist (dropoff_geog);

create or replace function public.tg_commute_post_geog()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  new.pickup_geog := extensions.st_setsrid(extensions.st_makepoint(new.pickup_lng, new.pickup_lat), 4326)::extensions.geography;
  new.dropoff_geog := extensions.st_setsrid(extensions.st_makepoint(new.dropoff_lng, new.dropoff_lat), 4326)::extensions.geography;
  return new;
end;
$$;

create trigger commute_posts_geog
  before insert or update of pickup_lat, pickup_lng, dropoff_lat, dropoff_lng on public.commute_posts
  for each row execute function public.tg_commute_post_geog();

create trigger commute_posts_touch
  before update on public.commute_posts
  for each row execute function public.tg_touch_versioned();

create table public.ride_offer_details (
  post_id uuid primary key references public.commute_posts (id) on delete cascade,
  vehicle_id uuid references public.vehicles (id) on delete set null,
  total_seats smallint not null check (total_seats between 1 and 8),
  available_seats smallint not null, -- server-authoritative; changed only by the seat functions
  fuel_share_suggestion_pkr integer check (fuel_share_suggestion_pkr between 0 and 100000),
  pickup_radius_m integer not null default 1000 check (pickup_radius_m between 100 and 10000),
  dropoff_radius_m integer not null default 1000 check (dropoff_radius_m between 100 and 10000),
  ac_available boolean not null default false,
  smoking_allowed boolean not null default false,
  return_departure time,
  updated_at timestamptz not null default now(),
  constraint available_within_total check (available_seats between 0 and total_seats)
);

create table public.ride_request_details (
  post_id uuid primary key references public.commute_posts (id) on delete cascade,
  seats_needed smallint not null default 1 check (seats_needed between 1 and 4),
  budget_min_pkr integer check (budget_min_pkr between 0 and 100000),
  budget_max_pkr integer check (budget_max_pkr between 0 and 100000),
  latest_arrival time,
  can_walk_to_pickup boolean not null default false,
  updated_at timestamptz not null default now(),
  constraint budget_order check (budget_min_pkr is null or budget_max_pkr is null or budget_max_pkr >= budget_min_pkr)
);

create trigger ride_offer_details_touch
  before update on public.ride_offer_details
  for each row execute function public.tg_touch();

create trigger ride_request_details_touch
  before update on public.ride_request_details
  for each row execute function public.tg_touch();

alter table public.commute_posts enable row level security;
alter table public.ride_offer_details enable row level security;
alter table public.ride_request_details enable row level security;

create policy "Owners read their posts"
  on public.commute_posts for select to authenticated
  using (owner_id = (select auth.uid()));

create policy "Owners read their offer details"
  on public.ride_offer_details for select to authenticated
  using (exists (select 1 from public.commute_posts p where p.id = post_id and p.owner_id = (select auth.uid())));

create policy "Owners read their request details"
  on public.ride_request_details for select to authenticated
  using (exists (select 1 from public.commute_posts p where p.id = post_id and p.owner_id = (select auth.uid())));

-- No insert/update/delete policies: writes go through upsert_my_commute_post / delete_my_commute_post.
revoke insert, update, delete on public.commute_posts, public.ride_offer_details, public.ride_request_details
  from anon, authenticated;
