\set ON_ERROR_STOP 1
\pset format unaligned
\pset tuples_only on
-- Migration 18: account deletion. D (car owner) deletes their account. P has a confirmed seat
-- with D and a chat; Q has a pending request on D's offer; A (reviewer since scenario 14) handles lost items.
-- E is deleted straight from the dashboard (auth.users).
\set D '''55555555-5555-5555-5555-555555555555'''
\set P '''66666666-6666-6666-6666-666666666666'''
\set Q '''77777777-7777-7777-7777-777777777777'''
\set E '''88888888-8888-8888-8888-888888888888'''
\set A '''33333333-3333-3333-3333-333333333333'''

insert into auth.users (id, raw_user_meta_data, email, phone) values
 ('55555555-5555-5555-5555-555555555555', '{"full_name":"Danish Iqbal"}', 'danish@example.com', null),
 ('66666666-6666-6666-6666-666666666666', '{"full_name":"Parveen Shah"}', 'parveen@example.com', null),
 ('77777777-7777-7777-7777-777777777777', '{"full_name":"Qasim Ali"}', 'qasim@example.com', null),
 ('88888888-8888-8888-8888-888888888888', '{"full_name":"Erum Butt"}', 'erum@example.com', '923001234567');

-- D's world: verified, a car, documents, phone, push token, avatar.
update public.profiles set cnic_verified = true, licence_verified = true, has_verified_vehicle = true,
  bio = 'Daily to Blue Area', home_area_title = 'Bahria Phase 7', avatar_url = 'https://x/avatars/55555555-5555-5555-5555-555555555555/a.jpg'
where id = '55555555-5555-5555-5555-555555555555';
update public.profile_private set phone_e164 = '+923331112222' where user_id = '55555555-5555-5555-5555-555555555555';
insert into public.vehicles (id, owner_id, make_model, color, registration_number, seats_total, is_verified)
values ('dddddddd-0000-0000-0000-00000000000c', '55555555-5555-5555-5555-555555555555', 'Suzuki Cultus', 'White', 'LEA-1234', 4, true);
insert into public.user_verifications (user_id, kind, status, document_paths) values
 ('55555555-5555-5555-5555-555555555555', 'cnic', 'submitted', array['55555555-5555-5555-5555-555555555555/cnic/f.jpg']);
insert into public.device_push_tokens (token, user_id, platform) values ('tok-d', '55555555-5555-5555-5555-555555555555', 'android');
insert into storage.objects (bucket_id, name) values
 ('avatars', '55555555-5555-5555-5555-555555555555/a.jpg'),
 ('verification-docs', '55555555-5555-5555-5555-555555555555/cnic/f.jpg'),
 ('avatars', '66666666-6666-6666-6666-666666666666/p.jpg');

select _t('18: D offers a ride', :D, $q$ select public.upsert_my_commute_post('{"id":"dddddddd-0000-0000-0000-000000000001","post_type":"ride_offer","pickup_title":"Bahria Phase 7","pickup_lat":33.53111,"pickup_lng":73.11789,"dropoff_title":"Blue Area","dropoff_lat":33.71012,"dropoff_lng":73.06027,"departure_from":"08:00","departure_to":"08:15","commute_days":31,"note":"Gate 2, white Cultus","offer":{"total_seats":3,"vehicle_id":"dddddddd-0000-0000-0000-00000000000c"}}'::jsonb)->>'version' $q$);
select _t('18: P requests', :P, $q$ select public.request_seat('dddddddd-0000-0000-0000-000000000011', 'dddddddd-0000-0000-0000-000000000001', 1::smallint, 'Near the mosque')->>'status' $q$);
select _t('18: D approves P', :D, $q$ select r->'booking'->>'status' from public.approve_seat_request('dddddddd-0000-0000-0000-000000000011') r $q$);
select _t('18: Q requests (stays pending)', :Q, $q$ select public.request_seat('dddddddd-0000-0000-0000-000000000012', 'dddddddd-0000-0000-0000-000000000001', 1::smallint)->>'status' $q$);
select _t('18: D asks P', :D, $q$ select public.send_chat_message('dddddddd-0000-0000-0000-000000000021', (select room_id from public.my_chat_rooms() limit 1), 'See you at 8')->>'body' $q$);
select _t('18: P answers D', :P, $q$ select public.send_chat_message('dddddddd-0000-0000-0000-000000000022', (select room_id from public.my_chat_rooms() limit 1), 'Thanks!')->>'body' $q$);
select _t('18: P rates D', :P, $q$ insert into public.ratings (booking_id, ratee_id, stars) select id, host_id, 5 from public.bookings where post_id = 'dddddddd-0000-0000-0000-000000000001' returning stars::text $q$);
select _t('18: D rates P with a comment', :D, $q$ insert into public.ratings (booking_id, ratee_id, stars, comment) select id, passenger_id, 4, 'Always on time' from public.bookings where post_id = 'dddddddd-0000-0000-0000-000000000001' returning stars::text $q$);
select _t('18: Q reports D', :Q, $q$ insert into public.reports (reported_user_id, reason, details) values ('55555555-5555-5555-5555-555555555555', 'other', 'test') returning status $q$);
select _t('18: offer seats before (expect 2)', :D, $q$ select available_seats::text from public.ride_offer_details where post_id = 'dddddddd-0000-0000-0000-000000000001' $q$);
truncate public.notifications;

-- Members cannot start a deletion for someone else.
select _t('18: P cannot call delete_account_begin (expect denied)', :P, $q$ select public.delete_account_begin('55555555-5555-5555-5555-555555555555')::text $q$);
select _t('18: P cannot list deleted files (expect denied)', :P, $q$ select count(*)::text from public.deleted_account_files() $q$);

-- The deletion (step 1 of the Edge Function, as the service).
select public.delete_account_begin('55555555-5555-5555-5555-555555555555');

select '18: pushes (expect P booking_cancelled + Q ride_unavailable, nothing else): ' ||
  string_agg(public.short_name(p.display_name) || ':' || n.kind || ' "' || n.body || '"', ' | ' order by p.display_name)
from public.notifications n join public.profiles p on p.id = n.user_id;

select _t('18: P sees the booking under Deleted member', :P, $q$ select status || ' ' || other_display_name || ' deleted=' || other_deleted || ' room=' || coalesce(room_id::text, 'none') || ' car=' || coalesce(vehicle_make_model, 'none') from public.my_bookings() where post_id = 'dddddddd-0000-0000-0000-000000000001' $q$);
select _t('18: Q sees the request under Deleted member', :Q, $q$ select status || ' ' || other_display_name || ' deleted=' || other_deleted from public.my_seat_requests() where post_id = 'dddddddd-0000-0000-0000-000000000001' $q$);
select _t('18: post gone from the feed (expect 0)', :P, $q$ select count(*)::text from public.match_feed(33.53111, 73.11789) where post_id = 'dddddddd-0000-0000-0000-000000000001' $q$);
select _t('18: post detail gone for Q (expect 0)', :Q, $q$ select count(*)::text from public.get_feed_post('dddddddd-0000-0000-0000-000000000001') $q$);
select _t('18: P has no chat with D any more (expect 0 rooms, 0 messages)', :P, $q$ select count(*) || ' rooms, ' || (select count(*) from public.chat_messages where id in ('dddddddd-0000-0000-0000-000000000021', 'dddddddd-0000-0000-0000-000000000022')) || ' messages' from public.my_chat_rooms() $q$);
select _t('18: P cannot read D''s profile (expect 0)', :P, $q$ select count(*)::text from public.profiles where id = '55555555-5555-5555-5555-555555555555' $q$);
select _t('18: P keeps the rating D gave, without its comment', :P, $q$ select stars || ' comment=' || coalesce(comment, 'none') from public.ratings where ratee_id = '66666666-6666-6666-6666-666666666666' $q$);

select '18: tombstone: ' || coalesce(nullif(display_name, ''), '(empty)') || ' bio=' || coalesce(bio, 'none') ||
  ' avatar=' || coalesce(avatar_url, 'none') || ' flags=' || (cnic_verified or licence_verified or has_verified_vehicle) ||
  ' deleted=' || (deleted_at is not null)
from public.profiles where id = '55555555-5555-5555-5555-555555555555';
select '18: left behind (expect all 0): private=' ||
  (select count(*) from public.profile_private where user_id = '55555555-5555-5555-5555-555555555555') ||
  ' tokens=' || (select count(*) from public.device_push_tokens where user_id = '55555555-5555-5555-5555-555555555555') ||
  ' vehicles=' || (select count(*) from public.vehicles where owner_id = '55555555-5555-5555-5555-555555555555') ||
  ' verifications=' || (select count(*) from public.user_verifications where user_id = '55555555-5555-5555-5555-555555555555') ||
  ' ratings_about=' || (select count(*) from public.ratings where ratee_id = '55555555-5555-5555-5555-555555555555') ||
  ' notifications=' || (select count(*) from public.notifications where user_id = '55555555-5555-5555-5555-555555555555') ||
  ' open_requests=' || (select count(*) from public.seat_requests where post_id = 'dddddddd-0000-0000-0000-000000000001' and status in ('pending', 'approved'));
select '18: post: ' || status || ' note=' || coalesce(note, 'none') || ' pickup=' || pickup_lat || ',' || pickup_lng
from public.commute_posts where id = 'dddddddd-0000-0000-0000-000000000001';
select '18: P''s request message kept (P is not deleted): ' || coalesce(message, 'none') from public.seat_requests where id = 'dddddddd-0000-0000-0000-000000000011';
select '18: sealed contact: ' || email || ' ' || phone_e164 || ' bookings=' || cardinality(recent_booking_ids)
from internal.deleted_account_contacts where user_id = '55555555-5555-5555-5555-555555555555';
select _t('18: members cannot read sealed contacts (expect denied)', :P, $q$ select count(*)::text from internal.deleted_account_contacts $q$);
select '18: files to delete (expect D avatar + doc only): ' || string_agg(bucket_id || '/' || path, ' | ' order by path)
from public.deleted_account_files('55555555-5555-5555-5555-555555555555');

-- Repeat-safe.
truncate public.notifications;
select public.delete_account_begin('55555555-5555-5555-5555-555555555555');
select '18: second run sends nothing (expect 0): ' || count(*) from public.notifications;

-- A session that was still open cannot write anything.
select _t('18: D posts again (expect PT401 account_deleted)', :D, $q$ select public.upsert_my_commute_post('{"id":"dddddddd-0000-0000-0000-000000000002","post_type":"ride_request","pickup_title":"Bahria Phase 7","pickup_lat":33.53,"pickup_lng":73.11,"dropoff_title":"Blue Area","dropoff_lat":33.71,"dropoff_lng":73.06,"departure_from":"08:00","departure_to":"08:15","commute_days":31,"request":{"seats_needed":1}}'::jsonb)::text $q$);
select _t('18: D edits profile (expect PT401 account_deleted)', :D, $q$ update public.profiles set bio = 'back' where id = '55555555-5555-5555-5555-555555555555' returning bio $q$);
select _t('18: D registers a push token (expect PT401 account_deleted)', :D, $q$ select public.register_push_token('tok-d2', 'android')::text $q$);
select _t('18: D asks for a seat (expect error)', :D, $q$ select public.request_seat('dddddddd-0000-0000-0000-000000000013', 'aaaaaaaa-0000-0000-0000-000000000003', 1::smallint)->>'status' $q$);

-- Nobody can open a chat with, or rate, the deleted member.
select _t('18: P opens chat on the old request (expect PT409 member_deleted)', :P, $q$ select public.open_request_chat('dddddddd-0000-0000-0000-000000000011')::text $q$);
select _t('18: P rates D again (expect error)', :P, $q$ insert into public.ratings (booking_id, ratee_id, stars) select id, host_id, 1 from public.bookings where post_id = 'dddddddd-0000-0000-0000-000000000001' returning stars::text $q$);

-- Lost item.
truncate public.notifications;
select _t('18: P reports a lost item', :P, $q$ select public.report_lost_item('dddddddd-0000-0000-0000-000000000031', (select id from public.my_bookings() where post_id = 'dddddddd-0000-0000-0000-000000000001'), 'Black umbrella, back seat')::text $q$);
select _t('18: same report again (expect same id)', :P, $q$ select public.report_lost_item('dddddddd-0000-0000-0000-000000000031', (select id from public.my_bookings() where post_id = 'dddddddd-0000-0000-0000-000000000001'), 'Black umbrella, back seat')::text $q$);
select _t('18: Q reports on a booking that is not hers (expect PT404)', :Q, $q$ select public.report_lost_item('dddddddd-0000-0000-0000-000000000032', (select id from public.bookings where post_id = 'dddddddd-0000-0000-0000-000000000001'), 'x')::text $q$);
select _t('18: empty details (expect PT422)', :P, $q$ select public.report_lost_item('dddddddd-0000-0000-0000-000000000033', (select id from public.my_bookings() where post_id = 'dddddddd-0000-0000-0000-000000000001'), '  ')::text $q$);
select '18: reviewer push: ' || string_agg(public.short_name(p.display_name) || ':' || n.kind || ' "' || n.title || ' / ' || n.body || '"', ' | ')
from public.notifications n join public.profiles p on p.id = n.user_id;
select '18: report: ' || reason || ' about ' || coalesce(nullif(p.display_name, ''), '(deleted)') || ' booking=' || (r.booking_id is not null)
from public.reports r join public.profiles p on p.id = r.reported_user_id where r.id = 'dddddddd-0000-0000-0000-000000000031';

-- Last step of the Edge Function: the login goes; the trigger re-runs the clean-up harmlessly.
delete from auth.users where id = '55555555-5555-5555-5555-555555555555';
select '18: after login deleted: profile kept=' || exists (select 1 from public.profiles where id = '55555555-5555-5555-5555-555555555555') ||
  ' source=' || (select source from internal.account_deletions where user_id = '55555555-5555-5555-5555-555555555555') ||
  ' P booking still listed=' || (select count(*) from public.bookings where post_id = 'dddddddd-0000-0000-0000-000000000001');
update internal.account_deletions set requested_at = now() - interval '1 hour' where user_id = '55555555-5555-5555-5555-555555555555';
select '18: unfinished (expect D): ' || coalesce(string_agg(left(u::text, 4), ','), 'none') from public.unfinished_account_deletions() u;
select public.finish_account_deletion('55555555-5555-5555-5555-555555555555');
select '18: unfinished after finish (expect none): ' || coalesce(string_agg(left(u::text, 4), ','), 'none') from public.unfinished_account_deletions() u;

-- Deleted in the dashboard.
select _t('18: E posts a request', :E, $q$ select public.upsert_my_commute_post('{"id":"eeeeeeee-0000-0000-0000-000000000001","post_type":"ride_request","pickup_title":"Saddar","pickup_lat":33.59,"pickup_lng":73.05,"dropoff_title":"Blue Area","dropoff_lat":33.71,"dropoff_lng":73.06,"departure_from":"08:00","departure_to":"08:15","commute_days":31,"request":{"seats_needed":1}}'::jsonb)->>'version' $q$);
delete from auth.users where id = '88888888-8888-8888-8888-888888888888';
select '18: dashboard delete: ' || (select source from internal.account_deletions where user_id = '88888888-8888-8888-8888-888888888888') ||
  ' contact=' || (select email || ' ' || coalesce(phone_e164, 'none') from internal.deleted_account_contacts where user_id = '88888888-8888-8888-8888-888888888888') ||
  ' post=' || (select status from public.commute_posts where id = 'eeeeeeee-0000-0000-0000-000000000001') ||
  ' deleted=' || (select deleted_at is not null from public.profiles where id = '88888888-8888-8888-8888-888888888888');

-- 30 days later.
select _t('18: members cannot purge (expect denied)', :P, $q$ select public.purge_deleted_accounts()::text $q$);
select '18: purge too early (expect 0/0): ' || public.purge_deleted_accounts()::text;
update public.profiles set deleted_at = now() - interval '31 days' where id = '55555555-5555-5555-5555-555555555555';
update internal.deleted_account_contacts set deleted_at = now() - interval '31 days' where user_id = '55555555-5555-5555-5555-555555555555';
select '18: purge after 30 days (expect reports 2, contacts 1): ' || public.purge_deleted_accounts()::text;
select '18: P''s booking history after 30 days (still in table, hidden from the list unless recent): ' ||
  (select count(*) from public.bookings where post_id = 'dddddddd-0000-0000-0000-000000000001');
