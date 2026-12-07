-- Minimal stand-ins for what Supabase provides (test only).
do $$ begin
  if not exists (select 1 from pg_roles where rolname = 'anon') then create role anon nologin; end if;
  if not exists (select 1 from pg_roles where rolname = 'authenticated') then create role authenticated nologin; end if;
  if not exists (select 1 from pg_roles where rolname = 'service_role') then create role service_role nologin bypassrls; end if;
end $$;
grant usage on schema public to anon, authenticated, service_role;
alter default privileges in schema public grant all on tables to anon, authenticated, service_role;
alter default privileges in schema public grant all on functions to anon, authenticated, service_role;
alter default privileges in schema public grant all on sequences to anon, authenticated, service_role;
create schema auth;
create table auth.users (id uuid primary key, raw_user_meta_data jsonb default '{}', email text, phone text);
create function auth.uid() returns uuid language sql stable as $$ select nullif(current_setting('request.jwt.claim.sub', true), '')::uuid $$;
grant usage on schema auth to anon, authenticated, service_role;
grant execute on function auth.uid() to anon, authenticated, service_role;
create schema storage;
create table storage.buckets (id text primary key, name text, public boolean, file_size_limit bigint, allowed_mime_types text[]);
create table storage.objects (id uuid primary key default gen_random_uuid(), bucket_id text, name text, created_at timestamptz default now());
alter table storage.objects enable row level security;
create function storage.foldername(name text) returns text[] language sql immutable as $$ select (string_to_array(name, '/'))[1:array_length(string_to_array(name, '/'),1)-1] $$;
grant usage on schema storage to authenticated; grant all on storage.objects to authenticated;
-- PostGIS stand-in: points + haversine distance in metres.
create schema extensions;
grant usage on schema extensions to anon, authenticated, service_role;
create type extensions.geometry as (x double precision, y double precision);
create type extensions.geography as (x double precision, y double precision);
create function extensions.st_makepoint(x double precision, y double precision) returns extensions.geometry language sql immutable as $$ select row(x, y)::extensions.geometry $$;
create function extensions.st_setsrid(g extensions.geometry, srid int) returns extensions.geometry language sql immutable as $$ select g $$;
create function extensions.geom_to_geog(g extensions.geometry) returns extensions.geography language sql immutable as $$ select row((g).x, (g).y)::extensions.geography $$;
create cast (extensions.geometry as extensions.geography) with function extensions.geom_to_geog(extensions.geometry);
create function extensions.st_distance(a extensions.geography, b extensions.geography) returns double precision language sql immutable as $$
  select 2 * 6371000 * asin(sqrt(power(sin(radians((b).y - (a).y) / 2), 2) + cos(radians((a).y)) * cos(radians((b).y)) * power(sin(radians((b).x - (a).x) / 2), 2))) $$;
create function extensions.st_dwithin(a extensions.geography, b extensions.geography, d double precision) returns boolean language sql immutable as $$ select extensions.st_distance(a, b) <= d $$;
grant execute on all functions in schema extensions to anon, authenticated, service_role;
