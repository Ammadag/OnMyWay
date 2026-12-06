-- OnMyWay · 13 · Read receipts: my_chat_rooms also returns when the other member last read the room
-- (used for ✓ / ✓✓ ticks). Adding a column changes the function's return type, which
-- "create or replace" cannot do, so the function is dropped and created again, then re-granted.
-- Safe to run more than once.

drop function if exists public.my_chat_rooms();

create or replace function public.my_chat_rooms()
returns table (
  room_id uuid,
  post_id uuid,
  other_user_id uuid,
  other_display_name text,
  other_avatar_url text,
  other_verified boolean,
  pickup_title text,
  dropoff_title text,
  last_message_body text,
  last_message_sender_id uuid,
  last_message_at timestamptz,
  my_last_read_at timestamptz,
  other_last_read_at timestamptz,
  unread_count integer,
  created_at timestamptz
)
language sql
stable
security definer
set search_path = ''
as $$
  select
    r.id as room_id,
    r.post_id,
    o.id as other_user_id,
    public.short_name(o.display_name) as other_display_name,
    o.avatar_url as other_avatar_url,
    o.cnic_verified as other_verified,
    p.pickup_title,
    p.dropoff_title,
    lm.body as last_message_body,
    lm.sender_id as last_message_sender_id,
    lm.created_at as last_message_at,
    me.last_read_at as my_last_read_at,
    other.last_read_at as other_last_read_at,
    (select count(*)::integer from public.chat_messages m
      where m.room_id = r.id
        and m.sender_id <> (select auth.uid())
        and m.created_at > coalesce(me.last_read_at, '-infinity'::timestamptz)) as unread_count,
    r.created_at
  from public.chat_room_members me
  join public.chat_rooms r on r.id = me.room_id
  join public.chat_room_members other on other.room_id = r.id and other.user_id <> me.user_id
  join public.profiles o on o.id = other.user_id
  left join public.commute_posts p on p.id = r.post_id
  left join lateral (
    select m.body, m.sender_id, m.created_at
    from public.chat_messages m
    where m.room_id = r.id
    order by m.created_at desc
    limit 1
  ) lm on true
  where me.user_id = (select auth.uid())
  order by coalesce(lm.created_at, r.created_at) desc
  limit 200;
$$;

revoke execute on function public.my_chat_rooms() from public, anon;
grant execute on function public.my_chat_rooms() to authenticated;
