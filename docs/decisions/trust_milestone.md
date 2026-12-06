# Milestone: Trust — phone, verification, vehicles (decided 6 Dec 2026)

## Decisions (owner approved)
1. **Phone verification is required for everyone**, as an onboarding step right after the first Google sign-in, before the app opens.
   Google stays the sign-in method; the phone is linked to the same Supabase user (`auth.updateUser { phone }` → OTP → verify
   `phone_change`). One number per account. Never shown to other members.
2. **OTP channel: WhatsApp** (preferred in Pakistan), via Twilio Verify's WhatsApp channel or the Supabase **Send SMS hook**
   (Edge Function → WhatsApp/regional gateway). Rate-limit sends. Use Supabase test numbers/OTPs during development.
3. **Create post opens on "Need a ride".** Choosing **"Offer a ride"** without verification shows a sheet listing
   phone ✓/✗, CNIC ✓/✗, driving licence ✓/✗, car ✓/✗ with "Go to verification"; return to the form afterwards.
4. **Offers only after approval** (not just submission). While under review the sheet says "Under review — usually within a day";
   ride requests stay allowed. Push notification on approval/rejection (reason shown).
   **Enforced on the server**: `upsert_my_commute_post` rejects `ride_offer` unless phone + CNIC + licence verified and a verified vehicle exists.
5. **CNIC for riders is optional**, shown as a "CNIC verified" badge (later: car owners may choose "verified riders only").

## How details are checked (manual review for launch)
NADRA Verisys is not available to us (licensed to SBP-regulated entities / approved partners); revisit NADRA's newer APIs when registered as a business.
| Item | Member submits | Reviewer checks |
|---|---|---|
| CNIC | front + back photo, selfie | face vs selfie, name vs profile, not expired |
| Licence | licence photo, CNIC number | DLIMS Punjab (dlims.punjab.gov.pk/verify) or Islamabad Traffic Police portal by CNIC: valid, car category, expiry |
| Car | registration no., make/model, colour, seats, photo showing plate | MTMIS / Excise portal (or SMS 8521 ICT, 8785 Punjab): make, model, colour, owner; family-owned allowed with a note |

- **Reviewer tool**: list of submissions with document previews, Approve / Reject with reason (role-restricted; today only SQL).
- **Privacy**: documents in the private `verification-docs` bucket, readable by owner + reviewers only; after a decision keep status,
  expiry date and last 4 CNIC digits, **delete images after 30 days**. Registration number never shown publicly.
- **Expiry**: store licence expiry; ask to re-verify when it lapses.
- Later: on-device OCR to prefill CNIC number; paid face-match/KYC provider.

## Work split (see workflow.md)
- **Claude**: migration (phone linking trigger → `profiles.phone_verified`, unique phone, verification + vehicle RPCs, offer enforcement,
  reviewer role + review RPCs, document cleanup job), storage policies, Send SMS/WhatsApp hook Edge Function, notifications for decisions, tests.
- **Gemini brief**: onboarding phone screen (enter number → code → done), verification centre (CNIC / licence / car steps with photo picker
  and upload progress), offer-gating sheet in Create post, status badges, reviewer screen.
- **Owner**: WhatsApp/SMS provider account (Twilio or local gateway), Supabase Auth phone/hook settings, reviewing submissions.
