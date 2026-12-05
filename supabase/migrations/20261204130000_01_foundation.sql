-- OnMyWay · 01 · Foundation
-- Extensions, a private schema for internal helpers, enum types and shared trigger functions.

create extension if not exists postgis with schema extensions;

-- Objects in "internal" are never exposed through the API.
create schema if not exists internal;
revoke all on schema internal from public;

create type public.post_type as enum ('ride_request', 'ride_offer');
create type public.post_status as enum ('draft', 'active', 'paused', 'expired', 'deleted');
create type public.post_visibility as enum ('public', 'route_group_only', 'hidden');
create type public.seat_request_status as enum ('pending', 'approved', 'rejected', 'cancelled', 'expired');
create type public.booking_status as enum (
  'reserved', 'confirmed', 'started', 'completed',
  'cancelled_by_passenger', 'cancelled_by_host', 'no_show', 'disputed'
);
create type public.verification_kind as enum ('phone', 'cnic', 'licence', 'vehicle');
create type public.verification_status as enum (
  'not_submitted', 'draft', 'submitted', 'under_review', 'approved', 'rejected', 'expired'
);
create type public.report_reason as enum (
  'unsafe_driving', 'harassment', 'no_show', 'fake_profile', 'payment_pressure', 'other'
);

-- updated_at + optimistic-concurrency version (+1 on every update).
create or replace function public.tg_touch_versioned()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  new.updated_at := now();
  if tg_op = 'UPDATE' then
    new.version := old.version + 1;
  end if;
  return new;
end;
$$;

-- updated_at only.
create or replace function public.tg_touch()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  new.updated_at := now();
  return new;
end;
$$;

-- "Muhammad Ammad" -> "Muhammad A." (what other members see).
create or replace function public.short_name(full_name text)
returns text
language sql
immutable
set search_path = ''
as $$
  select case
    when coalesce(btrim(full_name), '') = '' then 'Member'
    when array_length(regexp_split_to_array(btrim(full_name), '\s+'), 1) = 1 then btrim(full_name)
    else (regexp_split_to_array(btrim(full_name), '\s+'))[1] || ' ' ||
         left((regexp_split_to_array(btrim(full_name), '\s+'))[array_length(regexp_split_to_array(btrim(full_name), '\s+'), 1)], 1) || '.'
  end;
$$;

-- Snap a coordinate to a ~550 m grid (0.005°) so exact pickup points are never revealed.
create or replace function internal.approx(coord double precision)
returns double precision
language sql
immutable
set search_path = ''
as $$
  select (round((coord * 200)::numeric) / 200)::double precision;
$$;
