\set ON_ERROR_STOP 1
\pset format unaligned
\pset tuples_only on
-- Migration 16: offers need CNIC + licence + verified car. X is unverified; H is verified.
\set H '''11111111-1111-1111-1111-111111111111'''
\set X '''44444444-4444-4444-4444-444444444444'''

select _t('16: X active offer (expect PT403 offer_requires_verification)', :X, $q$ select public.upsert_my_commute_post('{"id":"cccccccc-0000-0000-0000-000000000016","post_type":"ride_offer","pickup_title":"Bahria Phase 7","pickup_lat":33.53,"pickup_lng":73.13,"dropoff_title":"Blue Area","dropoff_lat":33.71,"dropoff_lng":73.06,"departure_from":"08:00","departure_to":"08:15","commute_days":31,"offer":{"total_seats":2}}'::jsonb)->>'version' $q$);
select _t('16: X paused offer draft (expect OK)', :X, $q$ select public.upsert_my_commute_post('{"id":"cccccccc-0000-0000-0000-000000000016","post_type":"ride_offer","status":"paused","pickup_title":"Bahria Phase 7","pickup_lat":33.53,"pickup_lng":73.13,"dropoff_title":"Blue Area","dropoff_lat":33.71,"dropoff_lng":73.06,"departure_from":"08:00","departure_to":"08:15","commute_days":31,"offer":{"total_seats":2}}'::jsonb)->>'version' $q$);
select _t('16: X activates it (expect PT403)', :X, $q$ select public.upsert_my_commute_post('{"id":"cccccccc-0000-0000-0000-000000000016","post_type":"ride_offer","status":"active","pickup_title":"Bahria Phase 7","pickup_lat":33.53,"pickup_lng":73.13,"dropoff_title":"Blue Area","dropoff_lat":33.71,"dropoff_lng":73.06,"departure_from":"08:00","departure_to":"08:15","commute_days":31,"offer":{"total_seats":2}}'::jsonb, 1)->>'version' $q$);
select _t('16: X ride request (expect OK)', :X, $q$ select public.upsert_my_commute_post('{"id":"cccccccc-0000-0000-0000-000000000017","post_type":"ride_request","pickup_title":"Bahria Phase 7","pickup_lat":33.53,"pickup_lng":73.13,"dropoff_title":"Blue Area","dropoff_lat":33.71,"dropoff_lng":73.06,"departure_from":"08:00","departure_to":"08:15","commute_days":31,"request":{"seats_needed":1}}'::jsonb)->>'version' $q$);
select _t('16: H (verified) creates an active offer', :H, $q$ select public.upsert_my_commute_post('{"id":"cccccccc-0000-0000-0000-000000000018","post_type":"ride_offer","pickup_title":"Jinnah Garden","pickup_lat":33.58,"pickup_lng":73.16,"dropoff_title":"Blue Area","dropoff_lat":33.71,"dropoff_lng":73.06,"departure_from":"08:00","departure_to":"08:15","commute_days":31,"offer":{"total_seats":3}}'::jsonb)->>'version' $q$);
select '16: H active offers before (expect >= 1): ' || count(*) from public.commute_posts where owner_id = '11111111-1111-1111-1111-111111111111' and post_type = 'ride_offer' and status = 'active';
update public.profiles set licence_verified = false where id = '11111111-1111-1111-1111-111111111111';
select '16: H active offers after licence revoked (expect 0): ' || count(*) from public.commute_posts where owner_id = '11111111-1111-1111-1111-111111111111' and post_type = 'ride_offer' and status = 'active' and deleted_at is null;
update public.profiles set licence_verified = true where id = '11111111-1111-1111-1111-111111111111';
select '16: offer stays paused after re-verification (member reactivates it): ' || status from public.commute_posts where id = 'cccccccc-0000-0000-0000-000000000018';
