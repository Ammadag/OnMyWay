-- OnMyWay · 10 · Areas (pickup / drop-off catalogue)
-- Members pick their pickup and drop-off from this list until map search (Google Places) is added.
-- Everyone who picks the same area gets the same point, so matching stays consistent.
-- coords_verified = false means the point is an approximate centre: check it in Google Maps
-- (right-click the place → copy the coordinates) and update lat/lng in the Table Editor.

create table public.areas (
  id text primary key check (id ~ '^[a-z0-9-]+$'),
  name text not null check (char_length(name) between 2 and 60),
  city text not null check (city in ('Islamabad', 'Rawalpindi')),
  lat double precision not null check (lat between 33.3 and 33.9),
  lng double precision not null check (lng between 72.7 and 73.4),
  kind text not null default 'neighbourhood' check (kind in ('neighbourhood', 'office_hub', 'landmark')),
  sort_order integer not null default 100,
  coords_verified boolean not null default false,
  is_active boolean not null default true,
  updated_at timestamptz not null default now()
);

create trigger areas_touch
  before update on public.areas
  for each row execute function public.tg_touch();

alter table public.areas enable row level security;

create policy "Signed-in members read active areas"
  on public.areas for select to authenticated
  using (is_active);

revoke all on public.areas from anon;
revoke insert, update, delete on public.areas from authenticated;

insert into public.areas (id, name, city, lat, lng, kind, sort_order, coords_verified) values
  -- Office hubs
  ('blue-area',            'Blue Area (Jinnah Avenue)',  'Islamabad',  33.7009, 73.0387, 'office_hub',   10, true),
  ('f-6-markaz',           'F-6 Markaz (Super Market)',  'Islamabad',  33.7275, 73.0770, 'office_hub',   11, false),
  ('f-7-markaz',           'F-7 Markaz (Jinnah Super)',  'Islamabad',  33.7208, 73.0560, 'office_hub',   12, false),
  ('f-8-markaz',           'F-8 Markaz',                 'Islamabad',  33.7105, 73.0365, 'office_hub',   13, false),
  ('i-8-markaz',           'I-8 Markaz',                 'Islamabad',  33.6680, 73.0760, 'office_hub',   14, false),
  ('saddar-rawalpindi',    'Saddar',                     'Rawalpindi', 33.5973, 73.0479, 'office_hub',   15, false),
  -- Islamabad sectors
  ('f-9-park',             'F-9 (Fatima Jinnah Park)',   'Islamabad',  33.7021, 73.0227, 'neighbourhood', 30, true),
  ('f-10-markaz',          'F-10 Markaz',                'Islamabad',  33.6960, 73.0130, 'neighbourhood', 31, false),
  ('f-11-markaz',          'F-11 Markaz',                'Islamabad',  33.6840, 72.9880, 'neighbourhood', 32, false),
  ('g-9-markaz',           'G-9 Markaz',                 'Islamabad',  33.6870, 73.0290, 'neighbourhood', 33, false),
  ('g-11',                 'G-11',                       'Islamabad',  33.6716, 73.0087, 'neighbourhood', 34, true),
  ('e-11',                 'E-11',                       'Islamabad',  33.6990, 72.9780, 'neighbourhood', 35, false),
  -- Expressway / GT Road societies
  ('pwd-housing',          'PWD Housing Society',        'Islamabad',  33.5730, 73.1440, 'neighbourhood', 50, false),
  ('soan-garden',          'Soan Garden',                'Islamabad',  33.5650, 73.1500, 'neighbourhood', 51, false),
  ('jinnah-garden',        'Jinnah Garden',              'Islamabad',  33.5465, 73.1585, 'neighbourhood', 52, false),
  ('naval-anchorage',      'Naval Anchorage',            'Islamabad',  33.5450, 73.1300, 'neighbourhood', 53, false),
  ('gulberg-greens',       'Gulberg Greens',             'Islamabad',  33.6050, 73.1650, 'neighbourhood', 54, false),
  ('dha-phase-2',          'DHA Phase 2',                'Islamabad',  33.5181, 73.1710, 'neighbourhood', 55, true),
  ('bahria-town-phase-7',  'Bahria Town Phase 7',        'Rawalpindi', 33.5200, 73.1000, 'neighbourhood', 56, false),
  ('bahria-town',          'Bahria Town (other phases)', 'Rawalpindi', 33.4959, 73.1056, 'neighbourhood', 57, true),
  -- Rawalpindi
  ('satellite-town',       'Satellite Town (Commercial Market)', 'Rawalpindi', 33.6365, 73.0735, 'neighbourhood', 70, false),
  ('6th-road',             '6th Road',                   'Rawalpindi', 33.6310, 73.0720, 'neighbourhood', 71, false),
  ('faizabad',             'Faizabad',                   'Rawalpindi', 33.6620, 73.0840, 'landmark',      72, false)
on conflict (id) do nothing;
