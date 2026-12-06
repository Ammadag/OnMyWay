

\set ON_ERROR_STOP 1
\pset format unaligned
\pset tuples_only on
-- Migration 17: licence expiry + document retention. A is a reviewer (with self-review); X is a member.
\set A '''33333333-3333-3333-3333-333333333333'''
\set X '''44444444-4444-4444-4444-444444444444'''

select _t('17: X submits licence', :X, $q$ insert into public.user_verifications (kind, status, document_paths) values ('licence', 'submitted', array['44444444-4444-4444-4444-444444444444/licence/a.jpg']) returning status::text $q$);
select _t('17: approve licence without expiry (expect PT422 expiry_required)', :A, $q$ select public.review_decide(id, true) from public.review_queue() where user_id = '44444444-4444-4444-4444-444444444444' $q$);
select _t('17: approve with past expiry (expect PT422 expiry_in_past)', :A, $q$ select public.review_decide(id, true, null, current_date - 1) from public.review_queue() where user_id = '44444444-4444-4444-4444-444444444444' $q$);
select _t('17: approve with expiry in 10 days', :A, $q$ select public.review_decide(id, true, null, current_date + 10) from public.review_queue() where user_id = '44444444-4444-4444-4444-444444444444' $q$);
select _t('17: X sees status + expiry, licence flag', :X, $q$ select v.status || ' ' || (v.expires_on = current_date + 10) || ' flag=' || p.licence_verified from public.user_verifications v join public.profiles p on p.id = v.user_id where v.kind = 'licence' $q$);

select _t('17: member cannot run expiry (expect denied)', :X, $q$ select public.run_verification_expiry()::text $q$);
select _t('17: member cannot list docs due (expect denied)', :X, $q$ select count(*)::text from public.verification_docs_due() $q$);
select '17: first run (expect reminded 1+, expired 0): ' || public.run_verification_expiry()::text;
select '17: second run does not remind again: ' || public.run_verification_expiry()::text;

update public.user_verifications set expires_on = current_date - 1 where user_id = '44444444-4444-4444-4444-444444444444' and kind = 'licence';
select '17: after expiry date (expect expired 1): ' || public.run_verification_expiry()::text;
select _t('17: X licence expired, flag off', :X, $q$ select v.status || ' flag=' || p.licence_verified from public.user_verifications v join public.profiles p on p.id = v.user_id where v.kind = 'licence' $q$);
select _t('17: X notifications', :X, $q$ select string_agg(kind || ': ' || title, ' | ' order by created_at) from public.notifications where kind like 'verification_expir%' $q$);
select _t('17: X resubmits expired licence', :X, $q$ update public.user_verifications set status = 'submitted', document_paths = array['44444444-4444-4444-4444-444444444444/licence/b.jpg'] where kind = 'licence' returning status::text $q$);

-- Retention
insert into storage.objects (bucket_id, name, created_at) values
  ('verification-docs', '44444444-4444-4444-4444-444444444444/licence/a.jpg', now() - interval '40 days'),  -- replaced on resubmission: orphan
  ('verification-docs', '44444444-4444-4444-4444-444444444444/licence/b.jpg', now() - interval '40 days'),  -- pending: keep
  ('verification-docs', '22222222-2222-2222-2222-222222222222/cnic/new.jpg', now() - interval '1 day');     -- recent orphan: keep
update public.user_verifications set reviewed_at = now() - interval '31 days' where user_id = '22222222-2222-2222-2222-222222222222' and kind = 'cnic';
select '17: due (expect S cnic g.jpg with id, X a.jpg orphan): ' || string_agg(coalesce(left(verification_id::text, 4), 'orphan') || ' ' || path, ' | ' order by path) from public.verification_docs_due();
select '17: mark S cnic deleted (expect 1): ' || public.mark_verification_docs_deleted(array(select verification_id from public.verification_docs_due() where verification_id is not null));
select '17: due afterwards (expect only the orphan): ' || string_agg(coalesce(left(verification_id::text, 4), 'orphan') || ' ' || path, ' | ') from public.verification_docs_due();
select _t('17: S sees no document paths now', '22222222-2222-2222-2222-222222222222', $q$ select cardinality(document_paths) || ' deleted=' || (documents_deleted_at is not null) from public.user_verifications where kind = 'cnic' $q$);
