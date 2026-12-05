\set ON_ERROR_STOP 1
\pset format unaligned
\pset tuples_only on
-- Migration 11: lists for the app and chat writes. Runs after scenario.sql (uses its members and _t helper).
\set H '''11111111-1111-1111-1111-111111111111'''
\set S '''22222222-2222-2222-2222-222222222222'''
\set A '''33333333-3333-3333-3333-333333333333'''
\set X '''44444444-4444-4444-4444-444444444444'''

select _t('11: H creates offer 3', :H, $q$ select public.upsert_my_commute_post('{"id":"aaaaaaaa-0000-0000-0000-000000000003","post_type":"ride_offer","pickup_title":"Soan Garden","pickup_lat":33.6100,"pickup_lng":73.1200,"dropoff_title":"Blue Area","dropoff_lat":33.71012,"dropoff_lng":73.06027,"departure_from":"08:00","departure_to":"08:20","commute_days":31,"offer":{"total_seats":2}}'::jsonb)->>'version' $q$);
select _t('11: S requests seat on 3', :S, $q$ select public.request_seat('cccccccc-0000-0000-0000-000000000001', 'aaaaaaaa-0000-0000-0000-000000000003', 1::smallint, 'Near the main gate')->>'status' $q$);
select _t('11: S my_seat_requests (outgoing, no room yet)', :S, $q$ select string_agg(status||' incoming='||is_incoming||' other='||other_display_name||' '||pickup_title||'->'||dropoff_title||' room='||(room_id is not null), '; ') from public.my_seat_requests() where post_id = 'aaaaaaaa-0000-0000-0000-000000000003' $q$);
select _t('11: H my_seat_requests (incoming)', :H, $q$ select string_agg(status||' incoming='||is_incoming||' other='||other_display_name||' msg='||message, '; ') from public.my_seat_requests() where post_id = 'aaaaaaaa-0000-0000-0000-000000000003' $q$);
select _t('11: A cannot open S request chat (expect 404)', :A, $q$ select public.open_request_chat('cccccccc-0000-0000-0000-000000000001')::text $q$);
select _t('11: H opens request chat', :H, $q$ select (public.open_request_chat('cccccccc-0000-0000-0000-000000000001') is not null)::text $q$);
select _t('11: H opens again (same room)', :H, $q$ select (public.open_request_chat('cccccccc-0000-0000-0000-000000000001') = public.open_request_chat('cccccccc-0000-0000-0000-000000000001'))::text $q$);
select _t('11: S sees room on request now', :S, $q$ select (room_id is not null)::text from public.my_seat_requests() where id = 'cccccccc-0000-0000-0000-000000000001' $q$);

-- chat
select _t('11: H sends message', :H, $q$ select public.send_chat_message('dddddddd-0000-0000-0000-000000000001', (select room_id from public.my_seat_requests() where id = 'cccccccc-0000-0000-0000-000000000001'), '  Which gate exactly?  ')->>'body' $q$);
select _t('11: H resends same id (one message)', :H, $q$ select public.send_chat_message('dddddddd-0000-0000-0000-000000000001', (select room_id from public.my_seat_requests() where id = 'cccccccc-0000-0000-0000-000000000001'), 'Which gate exactly?')->>'id' $q$);
select _t('11: message count', :H, $q$ select count(*)::text from public.chat_messages where id = 'dddddddd-0000-0000-0000-000000000001' $q$);
select _t('11: S takes over H message id (expect 403)', :S, $q$ select public.send_chat_message('dddddddd-0000-0000-0000-000000000001', (select room_id from public.my_seat_requests() where id = 'cccccccc-0000-0000-0000-000000000001'), 'hijack')::text $q$);
select _t('11: A sends into room (expect 404)', :A, $q$ select public.send_chat_message(gen_random_uuid(), (select id from public.chat_rooms where post_id = 'aaaaaaaa-0000-0000-0000-000000000003' limit 1), 'hi')::text $q$);
select _t('11: S empty message (expect 422)', :S, $q$ select public.send_chat_message(gen_random_uuid(), (select room_id from public.my_seat_requests() where id = 'cccccccc-0000-0000-0000-000000000001'), '   ')::text $q$);
select _t('11: S my_chat_rooms (1 unread)', :S, $q$ select string_agg(other_display_name||' '||pickup_title||' last='||last_message_body||' unread='||unread_count, '; ') from public.my_chat_rooms() where post_id = 'aaaaaaaa-0000-0000-0000-000000000003' $q$);
select _t('11: H my_chat_rooms (0 unread, own message)', :H, $q$ select string_agg(other_display_name||' unread='||unread_count, '; ') from public.my_chat_rooms() where post_id = 'aaaaaaaa-0000-0000-0000-000000000003' $q$);
select _t('11: S marks read', :S, $q$ select (public.mark_chat_read((select room_id from public.my_seat_requests() where id = 'cccccccc-0000-0000-0000-000000000001')) is not null)::text $q$);
select _t('11: S marks read with old time (marker stays)', :S, $q$ select (public.mark_chat_read((select room_id from public.my_seat_requests() where id = 'cccccccc-0000-0000-0000-000000000001'), '2020-01-01') > '2021-01-01')::text $q$);
select _t('11: S unread after read', :S, $q$ select unread_count::text from public.my_chat_rooms() where post_id = 'aaaaaaaa-0000-0000-0000-000000000003' $q$);
select _t('11: A marks read on S room (expect 404)', :A, $q$ select public.mark_chat_read((select id from public.chat_rooms where post_id = 'aaaaaaaa-0000-0000-0000-000000000003' limit 1))::text $q$);

-- bookings
select _t('11: H approves S', :H, $q$ select (r->'booking'->>'status') from public.approve_seat_request('cccccccc-0000-0000-0000-000000000001') r $q$);
select _t('11: S my_bookings', :S, $q$ select string_agg(status||' host='||is_host||' other='||other_display_name||' '||departure_from||' room='||(room_id is not null)||' car='||coalesce(vehicle_make_model, '-'), '; ') from public.my_bookings() where post_id = 'aaaaaaaa-0000-0000-0000-000000000003' $q$);
select _t('11: H my_bookings', :H, $q$ select string_agg(status||' host='||is_host||' other='||other_display_name, '; ') from public.my_bookings() where post_id = 'aaaaaaaa-0000-0000-0000-000000000003' $q$);
select _t('11: S request now has booking', :S, $q$ select status||' booking='||(booking_id is not null) from public.my_seat_requests() where id = 'cccccccc-0000-0000-0000-000000000001' $q$);
select _t('11: A sees no booking of S', :A, $q$ select count(*)::text from public.my_bookings() where post_id = 'aaaaaaaa-0000-0000-0000-000000000003' $q$);
select _t('11: anon my_chat_rooms (expect denied)', null, $q$ select count(*)::text from public.my_chat_rooms() $q$);

-- blocks stop chat
select _t('11: S blocks H', :S, $q$ insert into public.blocks (blocked_id) values ('11111111-1111-1111-1111-111111111111') returning 'blocked' $q$);
select _t('11: H sends after block (expect 403)', :H, $q$ select public.send_chat_message(gen_random_uuid(), (select room_id from public.my_bookings() where post_id = 'aaaaaaaa-0000-0000-0000-000000000003'), 'hello?')::text $q$);
select _t('11: H opens request chat after block (expect 404)', :H, $q$ select public.open_request_chat('cccccccc-0000-0000-0000-000000000001')::text $q$);
