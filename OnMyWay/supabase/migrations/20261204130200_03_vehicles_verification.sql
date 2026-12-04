-- OnMyWay · 03 · Vehicles and verification
-- Members submit documents; a reviewer (service role / dashboard) approves or rejects.
-- Approval flips the trust flags on the profile and vehicle.

create table public.vehicles (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  make_model text not null check (char_length(make_model) between 2 and 60),
  color text not null check (char_length(color) between 2 and 30),
  registration_number text not null check (char_length(registration_number) between 2 and 20), -- never shown to others
  seats_total smallint not null check (seats_total between 1 and 8),
  ac_available boolean not null default true,
  is_verified boolean not null default false,
  version bigint not null default 1,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  deleted_at timestamptz
);

create index vehicles_owner_idx on public.vehicles (owner_id);

create trigger vehicles_touch
  before update on public.vehicles
  for each row execute function public.tg_touch_versioned();

alter table public.vehicles enable row level security;

create policy "Owners read their vehicles"
  on public.vehicles for select to authenticated
  using (owner_id = (select auth.uid()));

create policy "Owners add vehicles"
  on public.vehicles for insert to authenticated
  with check (owner_id = (select auth.uid()) and is_verified = false);

create policy "Owners edit their vehicles"
  on public.vehicles for update to authenticated
  using (owner_id = (select auth.uid()))
  with check (owner_id = (select auth.uid()));

revoke update, delete on public.vehicles from anon, authenticated;
grant update (make_model, color, registration_number, seats_total, ac_available, deleted_at)
  on public.vehicles to authenticated;

create table public.user_verifications (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  kind public.verification_kind not null,
  vehicle_id uuid references public.vehicles (id) on delete cascade,
  status public.verification_status not null default 'draft',
  document_paths text[] not null default '{}', -- object paths in the "verification-docs" bucket
  submitted_at timestamptz,
  reviewed_at timestamptz,
  rejection_reason text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint vehicle_only_for_vehicle_kind check ((kind = 'vehicle') = (vehicle_id is not null)),
  constraint one_verification_per_kind unique nulls not distinct (user_id, kind, vehicle_id)
);

create trigger user_verifications_touch
  before update on public.user_verifications
  for each row execute function public.tg_touch();

alter table public.user_verifications enable row level security;

create policy "Members read their verifications"
  on public.user_verifications for select to authenticated
  using (user_id = (select auth.uid()));

create policy "Members start verifications"
  on public.user_verifications for insert to authenticated
  with check (user_id = (select auth.uid()) and status in ('draft', 'submitted'));

-- Members may edit only while the item is a draft or was rejected, and may only move it to draft/submitted.
create policy "Members edit draft or rejected verifications"
  on public.user_verifications for update to authenticated
  using (user_id = (select auth.uid()) and status in ('draft', 'rejected'))
  with check (user_id = (select auth.uid()) and status in ('draft', 'submitted'));

revoke update, delete on public.user_verifications from anon, authenticated;
grant update (document_paths, status) on public.user_verifications to authenticated;

-- Keep timestamps and trust flags in step with the verification status.
create or replace function public.tg_verification_status()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_ok boolean := new.status = 'approved';
begin
  if new.status = 'submitted' and (tg_op = 'INSERT' or old.status is distinct from 'submitted') then
    new.submitted_at := now();
  end if;

  if tg_op = 'UPDATE' and new.status is distinct from old.status
     and new.status in ('approved', 'rejected', 'expired') then
    new.reviewed_at := now();
  end if;

  if tg_op = 'UPDATE' and new.status is distinct from old.status
     and (new.status in ('approved', 'rejected', 'expired') or old.status = 'approved') then
    case new.kind
      when 'phone' then update public.profiles set phone_verified = v_ok where id = new.user_id;
      when 'cnic' then update public.profiles set cnic_verified = v_ok where id = new.user_id;
      when 'licence' then update public.profiles set licence_verified = v_ok where id = new.user_id;
      when 'vehicle' then
        update public.vehicles set is_verified = v_ok where id = new.vehicle_id;
        update public.profiles p
          set has_verified_vehicle = exists (
            select 1 from public.vehicles v
            where v.owner_id = p.id and v.is_verified and v.deleted_at is null)
          where p.id = new.user_id;
    end case;
  end if;

  return new;
end;
$$;

create trigger user_verifications_status
  before insert or update on public.user_verifications
  for each row execute function public.tg_verification_status();
