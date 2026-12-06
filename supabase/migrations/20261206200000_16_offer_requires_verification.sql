-- OnMyWay · 16 · Only verified members can offer rides
-- An active ride offer needs CNIC, driving licence and a car verified (profiles flags, set by review).
-- Drafts and paused offers are allowed, so nothing is lost while a member waits for review.
-- If a member loses any of the three later, their active offers are paused.
-- Safe to run more than once.

create or replace function internal.tg_offer_requires_verification()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  -- Only the owner's own changes are checked; system updates (bookings, clean-up) pass.
  if new.post_type = 'ride_offer'
     and new.status = 'active'
     and new.deleted_at is null
     and new.owner_id = (select auth.uid())
     and not exists (
       select 1 from public.profiles p
       where p.id = new.owner_id and p.cnic_verified and p.licence_verified and p.has_verified_vehicle
     ) then
    raise exception 'offer_requires_verification' using errcode = 'PT403',
      detail = 'CNIC, driving licence and car must be verified to offer rides';
  end if;
  return new;
end;
$$;

drop trigger if exists commute_posts_offer_verified on public.commute_posts;
create trigger commute_posts_offer_verified
  before insert or update on public.commute_posts
  for each row execute function internal.tg_offer_requires_verification();

-- Verification lost (rejected after approval, expired, car removed): pause active offers.
create or replace function internal.tg_pause_offers_when_unverified()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  if (old.cnic_verified and old.licence_verified and old.has_verified_vehicle)
     and not (new.cnic_verified and new.licence_verified and new.has_verified_vehicle) then
    update public.commute_posts
    set status = 'paused'
    where owner_id = new.id and post_type = 'ride_offer' and status = 'active' and deleted_at is null;
  end if;
  return new;
end;
$$;

drop trigger if exists profiles_pause_offers on public.profiles;
create trigger profiles_pause_offers
  after update of cnic_verified, licence_verified, has_verified_vehicle on public.profiles
  for each row execute function internal.tg_pause_offers_when_unverified();

revoke execute on function
  internal.tg_offer_requires_verification(),
  internal.tg_pause_offers_when_unverified()
from public, anon, authenticated;

-- One-time: pause active offers from members who are not fully verified today.
update public.commute_posts c
set status = 'paused'
where c.post_type = 'ride_offer' and c.status = 'active' and c.deleted_at is null
  and not exists (
    select 1 from public.profiles p
    where p.id = c.owner_id and p.cnic_verified and p.licence_verified and p.has_verified_vehicle
  );
