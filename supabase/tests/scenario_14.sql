\set ON_ERROR_STOP 1
\pset format unaligned
\pset tuples_only on
-- Migration 14: verification review. A is the reviewer; S submits documents.
\set H '''11111111-1111-1111-1111-111111111111'''
\set S '''22222222-2222-2222-2222-222222222222'''
\set A '''33333333-3333-3333-3333-333333333333'''

select _t('14: S submits CNIC', :S, $q$ insert into public.user_verifications (kind, status, document_paths) values ('cnic', 'submitted', array['22222222-2222-2222-2222-222222222222/cnic/f.jpg']) returning status::text $q$);
insert into storage.objects (bucket_id, name) values ('verification-docs', '22222222-2222-2222-2222-222222222222/cnic/f.jpg');

select _t('14: anon queue (expect denied)', null, $q$ select count(*)::text from public.review_queue() $q$);
select _t('14: S queue, not a reviewer (expect PT403)', :S, $q$ select count(*)::text from public.review_queue() $q$);
select _t('14: S is_reviewer (expect false)', :S, $q$ select public.is_reviewer()::text $q$);
select _t('14: S reads reviewers table (expect denied)', :S, $q$ select count(*)::text from public.reviewers $q$);
select _t('14: S adds self as reviewer (expect denied)', :S, $q$ insert into public.reviewers (user_id) values (auth.uid()) returning 'added' $q$);
select _t('14: A cannot see S documents yet (expect 0)', :A, $q$ select count(*)::text from storage.objects where bucket_id = 'verification-docs' and name like '22222222%' $q$);

insert into public.reviewers (user_id) values ('33333333-3333-3333-3333-333333333333');

select _t('14: A is_reviewer (expect true)', :A, $q$ select public.is_reviewer()::text $q$);
select _t('14: A queue shows S CNIC', :A, $q$ select string_agg(kind || ' ' || status || ' ' || display_name || ' docs ' || cardinality(document_paths), ',') from public.review_queue() $q$);
select _t('14: A sees S documents (expect 1)', :A, $q$ select count(*)::text from storage.objects where bucket_id = 'verification-docs' and name like '22222222%' $q$);
select _t('14: H still cannot see S documents (expect 0)', :H, $q$ select count(*)::text from storage.objects where bucket_id = 'verification-docs' and name like '22222222%' $q$);
select _t('14: A rejects without reason (expect PT422)', :A, $q$ select public.review_decide(id, false, '  ') from public.review_queue() where kind = 'cnic' $q$);
select _t('14: A rejects with reason', :A, $q$ select public.review_decide(id, false, 'Back side is blurry') from public.review_queue() where kind = 'cnic' $q$);
select _t('14: S sees the reason', :S, $q$ select status || ': ' || rejection_reason from public.user_verifications where kind = 'cnic' $q$);
select _t('14: S got a rejected notification', :S, $q$ select string_agg(kind || ' | ' || title || ' | ' || body || ' | ' || (data->>'type'), ',') from public.notifications where kind like 'verification%' $q$);
select id as s_cnic from public.user_verifications where user_id = '22222222-2222-2222-2222-222222222222' and kind = 'cnic' \gset
select _t('14: A decides again (expect PT409 already_decided)', :A, format($q$ select public.review_decide(%L, true) $q$, :'s_cnic'));
select _t('14: queue now empty', :A, $q$ select count(*)::text from public.review_queue() $q$);
select _t('14: S resubmits', :S, $q$ update public.user_verifications set status = 'submitted', document_paths = array['22222222-2222-2222-2222-222222222222/cnic/g.jpg'] where kind = 'cnic' returning status::text $q$);
select _t('14: S cannot call decide (expect PT403)', :S, $q$ select public.review_decide(id, true) from public.user_verifications where kind = 'cnic' $q$);
select _t('14: A approves', :A, $q$ select public.review_decide(id, true) from public.review_queue() where kind = 'cnic' $q$);
select _t('14: S now CNIC verified, reviewed_by A', :S, $q$ select p.cnic_verified::text || ' ' || (v.reviewed_by = '33333333-3333-3333-3333-333333333333')::text || ' ' || coalesce(v.rejection_reason, 'no reason') from public.profiles p join public.user_verifications v on v.user_id = p.id and v.kind = 'cnic' where p.id = auth.uid() $q$);
select _t('14: S approved notification', :S, $q$ select title || ' | ' || body from public.notifications where kind = 'verification_approved' $q$);
select _t('14: A submits own licence', :A, $q$ insert into public.user_verifications (kind, status) values ('licence', 'submitted') returning status::text $q$);
select _t('14: A reviews own (expect PT403 cannot_review_own)', :A, $q$ select public.review_decide(id, true) from public.review_queue() where kind = 'licence' $q$);
select _t('14: H cannot insert notifications (expect denied)', :H, $q$ insert into public.notifications (user_id, kind, title, body) values (auth.uid(), 'verification_approved', 'x', 'y') returning 'x' $q$);

-- Migration 15: self-review exemption
update public.reviewers set can_review_own = true where user_id = '33333333-3333-3333-3333-333333333333';
select _t('15: A with exemption approves own licence', :A, $q$ select public.review_decide(id, true, null, current_date + 365) from public.review_queue() where kind = 'licence' $q$);
select _t('15: A licence verified', :A, $q$ select licence_verified::text from public.profiles where id = auth.uid() $q$);
select _t('15: S cannot set the exemption (expect denied)', :S, $q$ update public.reviewers set can_review_own = true returning 'x' $q$);
