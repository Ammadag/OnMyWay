-- OnMyWay · 07 · Chat
-- Rooms are created by open_chat_room() / approve_seat_request() (08).
-- Messages are append-only; the device generates the message id so retries are idempotent
-- (insert with on-conflict-do-nothing on id).

create table public.chat_rooms (
  id uuid primary key default gen_random_uuid(),
  post_id uuid references public.commute_posts (id) on delete set null,
  created_at timestamptz not null default now(),
  last_message_at timestamptz
);

create table public.chat_room_members (
  room_id uuid not null references public.chat_rooms (id) on delete cascade,
  user_id uuid not null references public.profiles (id) on delete cascade,
  joined_at timestamptz not null default now(),
  last_read_at timestamptz,
  primary key (room_id, user_id)
);

create index chat_room_members_user_idx on public.chat_room_members (user_id);

create table public.chat_messages (
  id uuid primary key, -- generated on the device
  room_id uuid not null references public.chat_rooms (id) on delete cascade,
  sender_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  body text not null check (char_length(btrim(body)) between 1 and 2000),
  created_at timestamptz not null default now()
);

create index chat_messages_room_created_idx on public.chat_messages (room_id, created_at desc);

create or replace function public.is_room_member(p_room_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select exists (
    select 1 from public.chat_room_members
    where room_id = p_room_id and user_id = (select auth.uid())
  );
$$;

-- True when the caller has blocked, or is blocked by, anyone else in the room.
create or replace function public.room_has_block(p_room_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select exists (
    select 1 from public.chat_room_members m
    where m.room_id = p_room_id
      and m.user_id <> (select auth.uid())
      and public.is_blocked_between((select auth.uid()), m.user_id)
  );
$$;

create or replace function public.tg_chat_message_bump_room()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  update public.chat_rooms set last_message_at = new.created_at where id = new.room_id;
  return new;
end;
$$;

create trigger chat_messages_bump_room
  after insert on public.chat_messages
  for each row execute function public.tg_chat_message_bump_room();

alter table public.chat_rooms enable row level security;
alter table public.chat_room_members enable row level security;
alter table public.chat_messages enable row level security;

create policy "Members read their rooms" on public.chat_rooms for select to authenticated
  using (public.is_room_member(id));

create policy "Members read room membership" on public.chat_room_members for select to authenticated
  using (public.is_room_member(room_id));

create policy "Members mark rooms read" on public.chat_room_members for update to authenticated
  using (user_id = (select auth.uid()))
  with check (user_id = (select auth.uid()));

create policy "Members read room messages" on public.chat_messages for select to authenticated
  using (public.is_room_member(room_id));

create policy "Members send messages" on public.chat_messages for insert to authenticated
  with check (
    sender_id = (select auth.uid())
    and public.is_room_member(room_id)
    and not public.room_has_block(room_id)
  );

revoke insert, update, delete on public.chat_rooms from anon, authenticated;
revoke insert, update, delete on public.chat_room_members from anon, authenticated;
grant update (last_read_at) on public.chat_room_members to authenticated;
revoke update, delete on public.chat_messages from anon, authenticated;
