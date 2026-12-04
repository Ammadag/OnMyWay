-- OnMyWay · 06 · Safety: blocks, reports, ratings, push tokens

create table public.blocks (
  blocker_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  blocked_id uuid not null references public.profiles (id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (blocker_id, blocked_id),
  constraint not_self_block check (blocker_id <> blocked_id)
);

create index blocks_blocked_idx on public.blocks (blocked_id);

alter table public.blocks enable row level security;

create policy "Members read their blocks" on public.blocks for select to authenticated
  using (blocker_id = (select auth.uid()));
create policy "Members block others" on public.blocks for insert to authenticated
  with check (blocker_id = (select auth.uid()));
create policy "Members unblock" on public.blocks for delete to authenticated
  using (blocker_id = (select auth.uid()));

revoke update on public.blocks from anon, authenticated;

-- True when either member has blocked the other. Used in policies and functions.
create or replace function public.is_blocked_between(a uuid, b uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select exists (
    select 1 from public.blocks
    where (blocker_id = a and blocked_id = b) or (blocker_id = b and blocked_id = a)
  );
$$;

create table public.reports (
  id uuid primary key default gen_random_uuid(),
  reporter_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  reported_user_id uuid not null references public.profiles (id) on delete cascade,
  post_id uuid references public.commute_posts (id) on delete set null,
  chat_message_id uuid, -- not a foreign key: reports must survive message deletion
  reason public.report_reason not null,
  details text check (char_length(details) <= 1000),
  status text not null default 'open' check (status in ('open', 'reviewing', 'actioned', 'dismissed')),
  created_at timestamptz not null default now(),
  constraint not_self_report check (reporter_id <> reported_user_id)
);

alter table public.reports enable row level security;

create policy "Members read their reports" on public.reports for select to authenticated
  using (reporter_id = (select auth.uid()));
create policy "Members file reports" on public.reports for insert to authenticated
  with check (reporter_id = (select auth.uid()) and status = 'open');

revoke update, delete on public.reports from anon, authenticated;

create table public.ratings (
  id uuid primary key default gen_random_uuid(),
  booking_id uuid not null references public.bookings (id) on delete cascade,
  rater_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  ratee_id uuid not null references public.profiles (id) on delete cascade,
  stars smallint not null check (stars between 1 and 5),
  comment text check (char_length(comment) <= 280),
  created_at timestamptz not null default now(),
  constraint one_rating_per_booking unique (booking_id, rater_id),
  constraint not_self_rating check (rater_id <> ratee_id)
);

create index ratings_ratee_idx on public.ratings (ratee_id);

alter table public.ratings enable row level security;

create policy "Rater and ratee read ratings" on public.ratings for select to authenticated
  using (rater_id = (select auth.uid()) or ratee_id = (select auth.uid()));

-- Only someone who shared a confirmed/completed booking can rate the other person on it.
create policy "Members rate a shared booking" on public.ratings for insert to authenticated
  with check (
    rater_id = (select auth.uid())
    and exists (
      select 1 from public.bookings b
      where b.id = booking_id
        and b.status in ('confirmed', 'completed')
        and ((b.passenger_id = rater_id and b.host_id = ratee_id)
          or (b.host_id = rater_id and b.passenger_id = ratee_id))
    )
  );

revoke update, delete on public.ratings from anon, authenticated;

create table public.device_push_tokens (
  token text primary key,
  user_id uuid not null references public.profiles (id) on delete cascade,
  platform text not null check (platform in ('android', 'ios')),
  updated_at timestamptz not null default now()
);

create index device_push_tokens_user_idx on public.device_push_tokens (user_id);

alter table public.device_push_tokens enable row level security;

create policy "Members read their push tokens" on public.device_push_tokens for select to authenticated
  using (user_id = (select auth.uid()));
create policy "Members remove their push tokens" on public.device_push_tokens for delete to authenticated
  using (user_id = (select auth.uid()));

-- Tokens are registered with register_push_token() (08), which can move a token between accounts.
revoke insert, update on public.device_push_tokens from anon, authenticated;
