\set ON_ERROR_STOP 1
\pset format unaligned
\pset tuples_only on
-- Migration 12: notifications written by triggers. Runs after scenario.sql and scenario_11.sql.
\set H '''11111111-1111-1111-1111-111111111111'''
\set S '''22222222-2222-2222-2222-222222222222'''
\set A '''33333333-3333-3333-3333-333333333333'''

select '12: events from earlier scenarios: ' || string_agg(kind || '→' || public.short_name(p.display_name), ', ' order by n.created_at)
from public.notifications n join public.profiles p on p.id = n.user_id;
truncate public.notifications;

select _t('12: A requests seat on 3', :A, $q$ select public.request_seat('eeeeeeee-0000-0000-0000-000000000001', 'aaaaaaaa-0000-0000-0000-000000000003', 1::smallint)->>'status' $q$);
select '12: H got: ' || string_agg(kind || ' | ' || title || ' | ' || body || ' | ' || (data->>'type'), '; ') from public.notifications where user_id = '11111111-1111-1111-1111-111111111111';
select _t('12: H declines A', :H, $q$ select public.reject_seat_request('eeeeeeee-0000-0000-0000-000000000001')->>'status' $q$);
select '12: A got: ' || string_agg(kind || ' | ' || body, '; ') from public.notifications where user_id = '33333333-3333-3333-3333-333333333333';
truncate public.notifications;

select _t('12: A requests again', :A, $q$ select public.request_seat('eeeeeeee-0000-0000-0000-000000000002', 'aaaaaaaa-0000-0000-0000-000000000003', 1::smallint)->>'status' $q$);
select _t('12: A withdraws pending', :A, $q$ select public.cancel_seat_request('eeeeeeee-0000-0000-0000-000000000002')->>'status' $q$);
select '12: after withdraw (expect seat_request + request_withdrawn to H, nothing to A): ' || string_agg(public.short_name(p.display_name) || ':' || kind, ', ' order by n.created_at)
from public.notifications n join public.profiles p on p.id = n.user_id;
truncate public.notifications;

select _t('12: A requests third time', :A, $q$ select public.request_seat('eeeeeeee-0000-0000-0000-000000000003', 'aaaaaaaa-0000-0000-0000-000000000003', 1::smallint)->>'status' $q$);
select _t('12: H approves A', :H, $q$ select (r->'booking'->>'status') from public.approve_seat_request('eeeeeeee-0000-0000-0000-000000000003') r $q$);
select _t('12: A cancels approved seat', :A, $q$ select public.cancel_seat_request('eeeeeeee-0000-0000-0000-000000000003')->>'status' $q$);
select '12: approve/cancel flow (expect H:seat_request, A:seat_approved, H:booking_cancelled — no request_withdrawn): ' || string_agg(public.short_name(p.display_name) || ':' || kind, ', ' order by n.created_at)
from public.notifications n join public.profiles p on p.id = n.user_id;
truncate public.notifications;

select _t('12: A opens chat with H', :A, $q$ select (public.open_chat_room('aaaaaaaa-0000-0000-0000-000000000003') is not null)::text $q$);
select _t('12: A sends a long chat message', :A, $q$ select public.send_chat_message('ffffffff-0000-0000-0000-000000000001', public.open_chat_room('aaaaaaaa-0000-0000-0000-000000000003'), repeat('Hello   there ', 20))->>'id' $q$);
select '12: chat (expect only H, title = sender, body ≤ 140): ' || string_agg(public.short_name(p.display_name) || ':' || kind || ' title=' || title || ' len=' || char_length(body) || ' room=' || (data ? 'room_id'), ', ')
from public.notifications n join public.profiles p on p.id = n.user_id;
select _t('12: A resends same message id (no second notification)', :A, $q$ select public.send_chat_message('ffffffff-0000-0000-0000-000000000001', public.open_chat_room('aaaaaaaa-0000-0000-0000-000000000003'), 'x')->>'id' $q$);
select '12: chat notifications count (expect 1): ' || count(*) from public.notifications where kind = 'chat_message';

-- security
select _t('12: H reads own notifications', :H, $q$ select count(*)::text from public.notifications $q$);
select _t('12: A reads none of H''s', :A, $q$ select count(*)::text from public.notifications $q$);
select _t('12: H marks read', :H, $q$ update public.notifications set read_at = now() returning 'read' $q$);
select _t('12: H edits title (expect denied)', :H, $q$ update public.notifications set title = 'x' returning 'edited' $q$);
select _t('12: A inserts a notification (expect denied)', :A, $q$ insert into public.notifications (user_id, kind, title, body) values ('11111111-1111-1111-1111-111111111111', 'chat_message', 'spoof', 'spoof') returning 'inserted' $q$);
select _t('12: anon reads (expect denied)', null, $q$ select count(*)::text from public.notifications $q$);
select _t('12: A calls internal.notify (expect denied)', :A, $q$ select internal.notify('11111111-1111-1111-1111-111111111111', null, 'chat_message', 't', 'b', '{}')::text $q$);

-- blocks: S blocked H in scenario 11, so S never hears about H
truncate public.notifications;
select _t('12: H removes post 3 (S has a pending/approved? none open; A none) — just a sanity delete', :H, $q$ select (public.delete_my_commute_post('aaaaaaaa-0000-0000-0000-000000000003', null)->>'deleted') $q$);
select '12: after delete, notifications to S (blocked H, expect 0): ' || count(*) from public.notifications where user_id = '22222222-2222-2222-2222-222222222222';
