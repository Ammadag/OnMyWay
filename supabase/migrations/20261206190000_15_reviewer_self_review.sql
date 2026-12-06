-- OnMyWay · 15 · Reviewer self-review exemption
-- A reviewer with can_review_own = true may decide their own verifications (for the owner's testing).
-- Everyone else still cannot. Set it only in the SQL editor:
--   update public.reviewers set can_review_own = true where user_id = '<uuid>';
-- Safe to run more than once.

alter table public.reviewers add column if not exists can_review_own boolean not null default false;

create or replace function public.review_decide(p_id uuid, p_approve boolean, p_reason text default null)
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

  v_status := case when p_approve then 'approved' else 'rejected' end;
  update public.user_verifications
  set status = v_status,
      rejection_reason = case when p_approve then null else left(v_reason, 300) end,
      reviewed_by = auth.uid()
  where id = p_id;

  v_what := case v.kind
    when 'cnic' then 'CNIC'
    when 'licence' then 'Driving licence'
    when 'vehicle' then 'Car'
    else 'Phone number'
  end;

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

revoke execute on function public.review_decide(uuid, boolean, text) from public, anon;
grant execute on function public.review_decide(uuid, boolean, text) to authenticated;
