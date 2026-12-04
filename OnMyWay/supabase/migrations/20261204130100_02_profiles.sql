-- OnMyWay · 02 · Profiles
-- Public profile (readable by signed-in members) + private profile (owner only).
-- A profile row is created automatically when someone signs up.

create table public.profiles (
  id uuid primary key references auth.users (id) on delete cascade,
  display_name text not null default '' check (char_length(display_name) <= 60),
  bio text check (char_length(bio) <= 280),
  avatar_url text,
  home_area_title text check (char_length(home_area_title) <= 80),
  -- Trust flags: changed only by the verification review (see 03), never by the user.
  phone_verified boolean not null default false,
  cnic_verified boolean not null default false,
  licence_verified boolean not null default false,
  has_verified_vehicle boolean not null default false,
  version bigint not null default 1,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  deleted_at timestamptz
);

create trigger profiles_touch
  before update on public.profiles
  for each row execute function public.tg_touch_versioned();

create table public.profile_private (
  user_id uuid primary key references public.profiles (id) on delete cascade,
  phone_e164 text check (phone_e164 ~ '^\+[1-9][0-9]{7,14}$'),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create trigger profile_private_touch
  before update on public.profile_private
  for each row execute function public.tg_touch();

create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  insert into public.profiles (id, display_name, avatar_url)
  values (
    new.id,
    left(coalesce(new.raw_user_meta_data ->> 'full_name', new.raw_user_meta_data ->> 'name', ''), 60),
    new.raw_user_meta_data ->> 'avatar_url'
  )
  on conflict (id) do nothing;

  insert into public.profile_private (user_id)
  values (new.id)
  on conflict (user_id) do nothing;

  return new;
end;
$$;

create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();

-- Row level security
alter table public.profiles enable row level security;
alter table public.profile_private enable row level security;

create policy "Signed-in members can read profiles"
  on public.profiles for select to authenticated
  using (deleted_at is null or id = (select auth.uid()));

create policy "Members update their own profile"
  on public.profiles for update to authenticated
  using (id = (select auth.uid()))
  with check (id = (select auth.uid()));

-- Only these columns are editable by the member; trust flags are not.
revoke insert, update, delete on public.profiles from anon, authenticated;
grant update (display_name, bio, avatar_url, home_area_title) on public.profiles to authenticated;

create policy "Members read their own private profile"
  on public.profile_private for select to authenticated
  using (user_id = (select auth.uid()));

create policy "Members update their own private profile"
  on public.profile_private for update to authenticated
  using (user_id = (select auth.uid()))
  with check (user_id = (select auth.uid()));

revoke insert, update, delete on public.profile_private from anon, authenticated;
grant update (phone_e164) on public.profile_private to authenticated;
