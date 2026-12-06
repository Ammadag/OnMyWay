-- OnMyWay · 14 · Verification review
-- Reviewers (added by hand, see supabase/README.md) see submitted verifications and their
-- documents, and approve or reject them. Approval flips the trust flags through the existing
-- status trigger (03). The member gets a push notification either way.
-- Safe to run more than once.

-- Who may review. No client access at all: rows are added in the SQL editor.
create table if not exists public.reviewers (
  user_id uuid primary key references public.profiles (id) on delete cascade,
  created_at timestamptz not null default now()
);
alter table public.reviewers enable row level security;
revoke all on public.reviewers from anon, authenticated;

alter table public.user_verifications
  add column if not exists reviewed_by uuid references public.profiles (id) on delete set null;

create or replace function public.is_reviewer()
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select exists (select 1 from public.reviewers where user_id = (select auth.uid()));
$$;

-- Reviewers can read (and so create signed links for) every verification document.
drop policy if exists "Reviewers view verification documents" on storage.objects;
create policy "Reviewers view verification documents"
  on storage.objects for select to authenticated
  using (bucket_id = 'verification-docs' and (select public.is_reviewer()));

-- New notification kinds.
alter table public.notifications drop constraint if exists notifications_kind_check;
alter table public.notifications add constraint notifications_kind_check check (kind in (
  'seat_request', 'seat_approved', 'seat_declined', 'request_withdrawn',
  'ride_unavailable', 'booking_cancelled', 'chat_message',
  'verification_approved', 'verification_rejected'
));

-- Items waiting for a decision, oldest first.
create or replace function public.review_queue()
returns table (
  id uuid,
  user_id uuid,
  kind text,
  status text,
  document_paths text[],
  submitted_at timestamptz,
  display_name text,
  member_since timestamptz,
  cnic_verified boolean,
  licence_verified boolean,
  vehicle_id uuid,
  vehicle_make_model text,
  vehicle_color text,
  vehicle_registration text,
  vehicle_seats integer
)
language plpgsql
stable
security definer
set search_path = ''
as $$
begin
  if auth.uid() is null then
    raise exception 'not_authenticated' using errcode = 'PT401';
  end if;
  if not public.is_reviewer() then
    raise exception 'forbidden' using errcode = 'PT403';
  end if;

  return query
  select v.id, v.user_id, v.kind::text, v.status::text, v.document_paths, v.submitted_at,
         p.display_name, p.created_at, p.cnic_verified, p.licence_verified,
         ve.id, ve.make_model, ve.color, ve.registration_number, ve.seats_total::integer
  from public.user_verifications v
  join public.profiles p on p.id = v.user_id
  left join public.vehicles ve on ve.id = v.vehicle_id
  where v.status in ('submitted', 'under_review')
  order by v.submitted_at nulls last, v.created_at;
end;
$$;

-- Approve or reject one item. A reason is required to reject; the member sees it.
-- Reviewers cannot decide their own items.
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
  if v.user_id = auth.uid() then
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

revoke execute on function public.is_reviewer(), public.review_queue(), public.review_decide(uuid, boolean, text)
  from public, anon;
grant execute on function public.is_reviewer(), public.review_queue(), public.review_decide(uuid, boolean, text)
  to authenticated;
