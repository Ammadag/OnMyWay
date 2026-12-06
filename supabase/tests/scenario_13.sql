\set ON_ERROR_STOP 1
\pset format unaligned
\pset tuples_only on
-- Migration 13: other_last_read_at in my_chat_rooms. Runs after scenarios 11 and 12 (room between A and H on post 3).
\set H '''11111111-1111-1111-1111-111111111111'''
\set A '''33333333-3333-3333-3333-333333333333'''

select _t('13: A sees H has not read yet', :A, $q$ select coalesce(other_last_read_at::text, 'null') from public.my_chat_rooms() where other_user_id = '11111111-1111-1111-1111-111111111111' $q$);
select _t('13: H marks the room read', :H, $q$ select (public.mark_chat_read(room_id) is not null)::text from public.my_chat_rooms() where other_user_id = '33333333-3333-3333-3333-333333333333' $q$);
select _t('13: A now sees H read time', :A, $q$ select (other_last_read_at is not null)::text from public.my_chat_rooms() where other_user_id = '11111111-1111-1111-1111-111111111111' $q$);
select _t('13: H''s own row unaffected (my_last_read_at set)', :H, $q$ select (my_last_read_at is not null)::text from public.my_chat_rooms() where other_user_id = '33333333-3333-3333-3333-333333333333' $q$);
select _t('13: anon cannot call (expect denied)', null, $q$ select count(*)::text from public.my_chat_rooms() $q$);
