-- OnMyWay · 17 · Licence expiry and document retention
-- Licence: the reviewer records the expiry date when approving. Members get a reminder 14 days
-- before; on expiry the licence stops counting (status 'expired', flag off, offers pause via 16)
-- and the member can resubmit.
-- Documents: photos are deleted 30 days after the review decision, and files no row points at
-- (replaced on resubmission) are deleted after 30 days. The Edge Function "daily-maintenance"
-- does the deleting through the Storage API, using the functions below.
-- Safe to run more than once.

alter table public.user_verifications add column if not exists expires_on date;
alter table public.user_verifications add column if not exists expiry_reminded_at timestamptz;
alter table public.user_verifications add column if not exists documents_deleted_at timestamptz;

-- Members can also resubmit an expired item.
drop policy if exists "Members edit draft or rejected verifications" on public.user_verifications;
drop policy if exists "Members edit draft, rejected or expired verifications" on public.user_verifications;
create policy "Members edit draft, rejected or expired verifications"
  on public.user_verifications for update to authenticated
  using (user_id = (select auth.uid()) and status in ('draft', 'rejected', 'expired'))
  with check (user_id = (select auth.uid()) and status in ('draft', 'submitted'));

-- New notification kinds.
alter table public.notifications drop constraint if exists notifications_kind_check;
alter table public.notifications add constraint notifications_kind_check check (kind in (
  'seat_request', 'seat_approved', 'seat_declined', 'request_withdrawn',
  'ride_unavailable', 'booking_cancelled', 'chat_message',
  'verification_approved', 'verification_rejected', 'verification_expiring', 'verification_expired'
));

-- review_decide gains p_expires_on (required to approve a driving licence).
drop function if exists public.review_decide(uuid, boolean, text);

create or replace function public.review_decide(
  p_id uuid, p_approve boolean, p_reason text default null, p_expires_on date default null
)
returns text
language plpgsql
security definer
set search_path = ''
as $$
declare
  v public.user_verifications;
  v_reason text := nullif(btrim(p_reason), '');
  v_what text;
  v_ready boolean;
  v_status public.verification_status;
  v_today date := (now() at time zone 'Asia/Karachi')::date;
begin
  if auth.uid() is null then
    raise exception 'not_authenticated' using errcode = 'PT401';
  end if;
  if not public.is_reviewer() then
    raise exception 'forbidden' using errcode = 'PT403';
  end if;

  select * into v from public.user_verifications where id = p_id for update;
  if not found then
    raise exception 'verification_not_found' using errcode = 'PT404';
  end if;
  if v.user_id = auth.uid()
     and not exists (select 1 from public.reviewers where user_id = auth.uid() and can_review_own) then
    raise exception 'cannot_review_own' using errcode = 'PT403';
  end if;
  if v.status not in ('submitted', 'under_review') then
    raise exception 'already_decided' using errcode = 'PT409', detail = v.status::text;
  end if;
  if not p_approve and v_reason is null then
    raise exception 'reason_required' using errcode = 'PT422';
  end if;
  if p_approve and v.kind = 'licence' then
    if p_expires_on is null then
      raise exception 'expiry_required' using errcode = 'PT422';
    end if;
    if p_expires_on <= v_today then
      raise exception 'expiry_in_past' using errcode = 'PT422';
    end if;
  end if;

  v_status := case when p_approve then 'approved' else 'rejected' end;
  update public.user_verifications
  set status = v_status,
      rejection_reason = case when p_approve then null else left(v_reason, 300) end,
      reviewed_by = auth.uid(),
      expires_on = case when p_approve then p_expires_on else null end,
      expiry_reminded_at = null
  where id = p_id;

  v_what := internal.verification_title(v.kind);

  if p_approve then
    select cnic_verified and licence_verified and has_verified_vehicle into v_ready
    from public.profiles where id = v.user_id;
    perform internal.notify(
      v.user_id, null, 'verification_approved',
      v_what || ' verified',
      case when v_ready then 'You can now offer rides.' else 'Thanks. Finish the remaining steps to offer rides.' end,
      jsonb_build_object('type', 'verification', 'verification_id', p_id::text)
    );
  else
    perform internal.notify(
      v.user_id, null, 'verification_rejected',
      v_what || ' needs another look',
      left(v_reason, 200),
      jsonb_build_object('type', 'verification', 'verification_id', p_id::text)
    );
  end if;

  return v_status::text;
end;
$$;

create or replace function internal.verification_title(p_kind public.verification_kind)
returns text
language sql
immutable
set search_path = ''
as $$
  select case p_kind
    when 'cnic' then 'CNIC'
    when 'licence' then 'Driving licence'
    when 'vehicle' then 'Car'
    else 'Phone number'
  end;
$$;

-- Daily: expiry reminders and expiries. Returns counts. Server only (Edge Function "daily-maintenance").
create or replace function public.run_verification_expiry()
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_today date := (now() at time zone 'Asia/Karachi')::date;
  r record;
  v_reminded int := 0;
  v_expired int := 0;
begin
  for r in
    update public.user_verifications
    set expiry_reminded_at = now()
    where status = 'approved' and expires_on is not null and expiry_reminded_at is null
      and expires_on >= v_today and expires_on <= v_today + 14
    returning id, user_id, kind, expires_on
  loop
    perform internal.notify(
      r.user_id, null, 'verification_expiring',
      internal.verification_title(r.kind) || ' expires soon',
      'It expires on ' || to_char(r.expires_on, 'DD Mon YYYY') || '. Upload the renewed one to keep offering rides.',
      jsonb_build_object('type', 'verification', 'verification_id', r.id::text)
    );
    v_reminded := v_reminded + 1;
  end loop;

  -- The status trigger (03) turns the flag off; trigger 16 pauses active offers.
  for r in
    update public.user_verifications
    set status = 'expired'
    where status = 'approved' and expires_on is not null and expires_on < v_today
    returning id, user_id, kind
  loop
    perform internal.notify(
      r.user_id, null, 'verification_expired',
      internal.verification_title(r.kind) || ' expired',
      'Your ride offers are paused. Upload the renewed one to offer rides again.',
      jsonb_build_object('type', 'verification', 'verification_id', r.id::text)
    );
    v_expired := v_expired + 1;
  end loop;

  return jsonb_build_object('reminded', v_reminded, 'expired', v_expired);
end;
$$;

-- Files to delete: documents of items decided more than 30 days ago, plus files older than
-- 30 days that no verification points at. verification_id is null for the second kind.
create or replace function public.verification_docs_due()
returns table (verification_id uuid, path text)
language sql
stable
security definer
set search_path = ''
as $$
  select v.id, p.path
  from public.user_verifications v
  cross join lateral unnest(v.document_paths) as p(path)
  where v.status in ('approved', 'rejected', 'expired')
    and v.reviewed_at < now() - interval '30 days'
    and v.documents_deleted_at is null
  union all
  select null::uuid, o.name
  from storage.objects o
  where o.bucket_id = 'verification-docs'
    and o.created_at < now() - interval '30 days'
    and not exists (
      select 1 from public.user_verifications v where o.name = any (v.document_paths)
    );
$$;

-- After the files are gone: clear the paths so the app and reviewers never point at missing files.
create or replace function public.mark_verification_docs_deleted(p_ids uuid[])
returns integer
language sql
security definer
set search_path = ''
as $$
  with u as (
    update public.user_verifications
    set document_paths = '{}', documents_deleted_at = now()
    where id = any (p_ids) and documents_deleted_at is null
    returning 1
  )
  select count(*)::integer from u;
$$;

revoke execute on function public.review_decide(uuid, boolean, text, date) from public, anon;
grant execute on function public.review_decide(uuid, boolean, text, date) to authenticated;

revoke execute on function
  internal.verification_title(public.verification_kind),
  public.run_verification_expiry(),
  public.verification_docs_due(),
  public.mark_verification_docs_deleted(uuid[])
from public, anon, authenticated;
grant execute on function
  public.run_verification_expiry(),
  public.verification_docs_due(),
  public.mark_verification_docs_deleted(uuid[])
to service_role;
