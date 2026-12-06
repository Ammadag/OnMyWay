\set ON_ERROR_STOP 1
\pset format unaligned
\pset tuples_only on
-- helper: run a statement as a member and report OK / the error code+message
create or replace function public._t(label text, uid uuid, stmt text) returns text language plpgsql as $$
declare r text;
begin
  perform set_config('request.jwt.claim.sub', coalesce(uid::text, ''), true);
  execute 'set local role ' || case when uid is null then 'anon' else 'authenticated' end;
  begin
    execute stmt into r;
    reset role;
    return label || ' => OK ' || coalesce(left(r, 160), '');
  exception when others then
    reset role;
    return label || ' => ERR ' || sqlstate || ' ' || sqlerrm;
  end;
end $$;

insert into auth.users (id, raw_user_meta_data) values
 ('11111111-1111-1111-1111-111111111111', '{"full_name":"Hamza Raza"}'),
 ('22222222-2222-2222-2222-222222222222', '{"full_name":"Sana  Malik"}'),
 ('33333333-3333-3333-3333-333333333333', '{"name":"Ali Khan"}'),
 ('44444444-4444-4444-4444-444444444444', '{}');
select 'profiles created: ' || count(*) from public.profiles;
select 'short names: ' || string_agg(public.short_name(display_name), ', ' order by id) from public.profiles;

\set H '''11111111-1111-1111-1111-111111111111'''
\set S '''22222222-2222-2222-2222-222222222222'''
\set A '''33333333-3333-3333-3333-333333333333'''
\set X '''44444444-4444-4444-4444-444444444444'''
\set POST '''aaaaaaaa-0000-0000-0000-000000000001'''
-- Migration 16: only fully verified members can offer rides. H drives in these scenarios.
update public.profiles set cnic_verified = true, licence_verified = true, has_verified_vehicle = true where id = '11111111-1111-1111-1111-111111111111';

select _t('H creates offer', :H, $q$ select public.upsert_my_commute_post('{"id":"aaaaaaaa-0000-0000-0000-000000000001","post_type":"ride_offer","pickup_title":"Jinnah Garden Phase 1","pickup_lat":33.58812,"pickup_lng":73.16503,"dropoff_title":"Blue Area","dropoff_lat":33.71012,"dropoff_lng":73.06027,"departure_from":"08:00","departure_to":"08:15","commute_days":31,"offer":{"total_seats":3,"fuel_share_suggestion_pkr":300,"ac_available":true}}'::jsonb)::text $q$);
select _t('H reads own post', :H, $q$ select string_agg(pickup_title||' v'||version||' geog '||(pickup_geog is not null), ',') from public.commute_posts $q$);
select _t('H updates v1->', :H, $q$ select public.upsert_my_commute_post('{"id":"aaaaaaaa-0000-0000-0000-000000000001","post_type":"ride_offer","pickup_title":"Jinnah Garden Phase 1","pickup_lat":33.58812,"pickup_lng":73.16503,"dropoff_title":"Blue Area, Jinnah Ave","dropoff_lat":33.71012,"dropoff_lng":73.06027,"departure_from":"08:00","departure_to":"08:15","commute_days":31,"offer":{"total_seats":3,"fuel_share_suggestion_pkr":300,"ac_available":true}}'::jsonb, 1)::text $q$);
select _t('H stale update (expect 409)', :H, $q$ select public.upsert_my_commute_post('{"id":"aaaaaaaa-0000-0000-0000-000000000001","post_type":"ride_offer","pickup_title":"X1","pickup_lat":33.5,"pickup_lng":73.1,"dropoff_title":"Y1","dropoff_lat":33.7,"dropoff_lng":73.0,"departure_from":"08:00","departure_to":"08:15","commute_days":31,"offer":{"total_seats":3}}'::jsonb, 1)::text $q$);
select _t('H create replay (expect v2 unchanged)', :H, $q$ select public.upsert_my_commute_post('{"id":"aaaaaaaa-0000-0000-0000-000000000001","post_type":"ride_offer","offer":{"total_seats":3}}'::jsonb)::text $q$);
select _t('S cannot change H post (expect 403)', :S, $q$ select public.upsert_my_commute_post('{"id":"aaaaaaaa-0000-0000-0000-000000000001","post_type":"ride_offer","offer":{"total_seats":3}}'::jsonb, 2)::text $q$);
select _t('S direct select of posts (expect 0)', :S, $q$ select count(*)::text from public.commute_posts $q$);
select _t('S direct insert (expect denied)', :S, $q$ insert into public.commute_posts (id, owner_id, post_type, pickup_title,pickup_lat,pickup_lng,dropoff_title,dropoff_lat,dropoff_lng,departure_from,departure_to,commute_days) values (gen_random_uuid(), auth.uid(), 'ride_offer','aa',1,1,'bb',1,1,'08:00','08:10',1) returning 'inserted' $q$);
select _t('S feed near Jinnah Garden', :S, $q$ select string_agg(owner_display_name||' | '||approx_pickup_lat||','||approx_pickup_lng||' | '||pickup_distance_m||'m | seats '||available_seats, '; ') from public.match_feed(33.5900, 73.1660, 1500, 33.7090, 73.0590, 2000, null, '08:10', 45, 31::smallint) $q$);
select _t('S feed far away (expect empty)', :S, $q$ select coalesce(string_agg(owner_display_name, ','), '<none>') from public.match_feed(31.52, 74.35) $q$);
select _t('S feed Saturday only (expect empty)', :S, $q$ select coalesce(string_agg(owner_display_name, ','), '<none>') from public.match_feed(33.5900, 73.1660, p_days => 32::smallint) $q$);
select _t('H feed excludes own (expect empty)', :H, $q$ select coalesce(string_agg(owner_display_name, ','), '<none>') from public.match_feed(33.5900, 73.1660) $q$);
select _t('anon feed (expect denied)', null, $q$ select count(*)::text from public.match_feed(33.59, 73.16) $q$);

select _t('S requests 1 seat', :S, $q$ select public.request_seat('bbbbbbbb-0000-0000-0000-000000000001', 'aaaaaaaa-0000-0000-0000-000000000001', 1::smallint, 'I can walk to the gate')->>'status' $q$);
select _t('S replays same request (expect same)', :S, $q$ select public.request_seat('bbbbbbbb-0000-0000-0000-000000000001', 'aaaaaaaa-0000-0000-0000-000000000001', 1::smallint)->>'status' $q$);
select _t('S second request (expect 409 already_requested)', :S, $q$ select public.request_seat('bbbbbbbb-0000-0000-0000-000000000009', 'aaaaaaaa-0000-0000-0000-000000000001', 1::smallint)->>'status' $q$);
select _t('A requests 3 seats', :A, $q$ select public.request_seat('bbbbbbbb-0000-0000-0000-000000000002', 'aaaaaaaa-0000-0000-0000-000000000001', 3::smallint)->>'status' $q$);
select _t('H requests own post (expect 422)', :H, $q$ select public.request_seat('bbbbbbbb-0000-0000-0000-000000000003', 'aaaaaaaa-0000-0000-0000-000000000001', 1::smallint)->>'status' $q$);
select _t('H sees requests', :H, $q$ select string_agg(seats||':'||status, ',' order by seats) from public.seat_requests $q$);
select _t('A sees only own request', :A, $q$ select string_agg(seats||':'||status, ',') from public.seat_requests $q$);
select _t('S approves own request (expect 403)', :S, $q$ select public.approve_seat_request('bbbbbbbb-0000-0000-0000-000000000001')::text $q$);
select _t('H approves S', :H, $q$ select (r->'booking'->>'status')||' room '||(r->>'room_id' is not null) from public.approve_seat_request('bbbbbbbb-0000-0000-0000-000000000001') r $q$);
select _t('H approves S again (idempotent)', :H, $q$ select (r->'booking'->>'status') from public.approve_seat_request('bbbbbbbb-0000-0000-0000-000000000001') r $q$);
select _t('seats after approval', :H, $q$ select available_seats||'/'||total_seats from public.ride_offer_details $q$);
select _t('H approves A 3 seats (expect 409 not_enough_seats)', :H, $q$ select public.approve_seat_request('bbbbbbbb-0000-0000-0000-000000000002')::text $q$);
select _t('H lowers total below booked (expect 409)', :H, $q$ select public.upsert_my_commute_post('{"id":"aaaaaaaa-0000-0000-0000-000000000001","post_type":"ride_offer","pickup_title":"Jinnah Garden Phase 1","pickup_lat":33.58812,"pickup_lng":73.16503,"dropoff_title":"Blue Area","dropoff_lat":33.71012,"dropoff_lng":73.06027,"departure_from":"08:00","departure_to":"08:15","commute_days":31,"offer":{"total_seats":0}}'::jsonb, 2)::text $q$);
select _t('H edits total 3->4 keeps booked', :H, $q$ select (public.upsert_my_commute_post('{"id":"aaaaaaaa-0000-0000-0000-000000000001","post_type":"ride_offer","pickup_title":"Jinnah Garden Phase 1","pickup_lat":33.58812,"pickup_lng":73.16503,"dropoff_title":"Blue Area","dropoff_lat":33.71012,"dropoff_lng":73.06027,"departure_from":"08:00","departure_to":"08:15","commute_days":31,"offer":{"total_seats":4}}'::jsonb, 2))->>'available_seats' $q$);

select _t('S rooms', :S, $q$ select count(*)::text from public.chat_rooms $q$);
select _t('S sends message', :S, $q$ insert into public.chat_messages (id, room_id, body) select 'cccccccc-0000-0000-0000-000000000001', id, 'Salam! I will be at the gate by 8.' from public.chat_rooms returning 'sent' $q$);
select _t('S resend same id (on conflict do nothing)', :S, $q$ insert into public.chat_messages (id, room_id, body) select 'cccccccc-0000-0000-0000-000000000001', id, 'dup' from public.chat_rooms on conflict (id) do nothing returning 'dup inserted?!' $q$);
select _t('H reads messages', :H, $q$ select string_agg(body, ' / ') from public.chat_messages $q$);
select _t('A reads messages (expect none)', :A, $q$ select count(*)::text from public.chat_messages $q$);
select _t('A posts into their room (expect RLS denial)', :A, $q$ insert into public.chat_messages (id, room_id, body) select gen_random_uuid(), r.id, 'hi' from public.chat_rooms r returning 'sent' $q$);
select _t('A injects into S/H room by id (expect RLS denial)', :A, format($q$ insert into public.chat_messages (id, room_id, body) values (gen_random_uuid(), %L, 'spam') returning 'sent' $q$, (select id from public.chat_rooms limit 1)));
select _t('S marks read', :S, $q$ update public.chat_room_members set last_read_at = now() where user_id = auth.uid() returning 'ok' $q$);
select _t('S tries to change membership room (expect denied)', :S, $q$ update public.chat_room_members set user_id = '33333333-3333-3333-3333-333333333333' where user_id = auth.uid() returning 'ok' $q$);
select _t('A opens chat with H about post', :A, $q$ select (public.open_chat_room('aaaaaaaa-0000-0000-0000-000000000001') is not null)::text $q$);
select _t('A opens again (same room)', :A, $q$ select (select count(*) from public.chat_rooms)::text $q$);

select _t('S rates H on booking', :S, $q$ insert into public.ratings (booking_id, ratee_id, stars) select id, host_id, 5 from public.bookings returning 'rated' $q$);
select _t('A rates H without booking (expect denied)', :A, $q$ insert into public.ratings (booking_id, ratee_id, stars) values ((select id from public.bookings limit 1), '11111111-1111-1111-1111-111111111111', 1) returning 'rated' $q$);

select _t('S edits own name', :S, $q$ update public.profiles set display_name = 'Sana Malik' where id = auth.uid() returning display_name $q$);
select _t('S sets own cnic_verified (expect denied)', :S, $q$ update public.profiles set cnic_verified = true where id = auth.uid() returning 'hacked' $q$);
select _t('S edits H profile (expect 0 rows)', :S, $q$ with u as (update public.profiles set bio = 'x' where id = '11111111-1111-1111-1111-111111111111' returning 1) select count(*)::text from u $q$);
select _t('S reads H private phone (expect 0)', :S, $q$ select count(*)::text from public.profile_private where user_id = '11111111-1111-1111-1111-111111111111' $q$);
select _t('H submits CNIC', :H, $q$ insert into public.user_verifications (kind, status) values ('cnic', 'submitted') returning status::text || ' at ' || (submitted_at is not null) $q$);
select _t('H self-approves (expect denied)', :H, $q$ update public.user_verifications set status = 'approved' returning 'approved' $q$);
update public.user_verifications set status = 'approved'; -- reviewer (service role)
select 'after review: H cnic_verified = ' || cnic_verified from public.profiles where id = '11111111-1111-1111-1111-111111111111';
select _t('S feed shows verified + rating', :S, $q$ select string_agg(owner_display_name||' verified='||owner_verified||' rating='||owner_rating||' commutes='||owner_completed_commutes, ';') from public.match_feed(33.5900, 73.1660) $q$);
select _t('S get_feed_post', :S, $q$ select approx_pickup_title || ' ' || approx_pickup_lat from public.get_feed_post('aaaaaaaa-0000-0000-0000-000000000001') $q$);

select _t('S cancels approved request', :S, $q$ select public.cancel_seat_request('bbbbbbbb-0000-0000-0000-000000000001')->>'status' $q$);
select _t('seats restored', :H, $q$ select available_seats||'/'||total_seats||' booking '||(select status from public.bookings) from public.ride_offer_details $q$);

select _t('H blocks X', :H, $q$ insert into public.blocks (blocked_id) values ('44444444-4444-4444-4444-444444444444') returning 'blocked' $q$);
select _t('X feed (expect empty, blocked)', :X, $q$ select coalesce(string_agg(owner_display_name, ','), '<none>') from public.match_feed(33.5900, 73.1660) $q$);
select _t('X requests seat (expect 404)', :X, $q$ select public.request_seat(gen_random_uuid(), 'aaaaaaaa-0000-0000-0000-000000000001', 1::smallint)::text $q$);
select _t('X sees H blocks list (expect 0)', :X, $q$ select count(*)::text from public.blocks $q$);

select _t('H registers push token', :H, $q$ select public.register_push_token('tok-1', 'android')::text $q$);
select _t('S takes same device token', :S, $q$ select public.register_push_token('tok-1', 'android')::text $q$);
select _t('H token list (expect 0, moved to S)', :H, $q$ select count(*)::text from public.device_push_tokens $q$);

select _t('A rejects? not host (expect 403)', :A, $q$ select public.reject_seat_request('bbbbbbbb-0000-0000-0000-000000000002')::text $q$);
select _t('H rejects A', :H, $q$ select public.reject_seat_request('bbbbbbbb-0000-0000-0000-000000000002')->>'status' $q$);
select _t('H deletes post', :H, $q$ select public.delete_my_commute_post('aaaaaaaa-0000-0000-0000-000000000001', 3)::text $q$);
select _t('H deletes again (idempotent)', :H, $q$ select public.delete_my_commute_post('aaaaaaaa-0000-0000-0000-000000000001', 3)::text $q$);
select _t('S feed after delete (expect empty)', :S, $q$ select coalesce(string_agg(owner_display_name, ','), '<none>') from public.match_feed(33.5900, 73.1660) $q$);

select _t('request post round trip', :S, $q$ select public.upsert_my_commute_post('{"id":"aaaaaaaa-0000-0000-0000-000000000002","post_type":"ride_request","pickup_title":"Jinnah Garden","pickup_lat":33.5885,"pickup_lng":73.1655,"dropoff_title":"Jinnah Ave","dropoff_lat":33.7095,"dropoff_lng":73.0610,"departure_from":"08:15","departure_to":"08:45","commute_days":15,"request":{"seats_needed":1,"budget_min_pkr":250,"budget_max_pkr":300,"latest_arrival":"09:15","can_walk_to_pickup":true}}'::jsonb)::text $q$);
select _t('H sees request in feed', :H, $q$ select string_agg(owner_display_name||' '||post_type||' budget '||budget_min_pkr||'-'||budget_max_pkr, ';') from public.match_feed(33.5900, 73.1660, p_post_type => 'ride_request') $q$);
select _t('anon reads profiles (expect denied)', null, $q$ select count(*)::text from public.profiles $q$);
select _t('S uploads avatar own folder', :S, $q$ insert into storage.objects (bucket_id, name) values ('avatars', '22222222-2222-2222-2222-222222222222/me.jpg') returning 'uploaded' $q$);
select _t('S uploads into H folder (expect denied)', :S, $q$ insert into storage.objects (bucket_id, name) values ('verification-docs', '11111111-1111-1111-1111-111111111111/cnic.jpg') returning 'uploaded' $q$);
