# Milestone: Account deletion (decided 6 Dec 2026)

Google Play and the App Store require that members can delete their account **in the app**; Google also
requires a **web link** where deletion can be requested without the app.

## Decisions (owner approved)
1. **Immediate deletion**, no grace period. Confirmation by typing `DELETE`.
2. **Chats are deleted for both members** (whole conversation), together with the chat pushes that quoted them.
3. **Ride history the other member needs stays**, under "Deleted member": bookings, seat requests, and ratings
   the deleted member gave (stars only; the comment is cleared). Their posts are soft-deleted, the note cleared
   and exact points snapped to the ~550 m grid.
4. **Lost property goes through support**, never member to member. Before deleting, the app lists active rides
   and this week's co-riders. For 30 days a **sealed contact** (sign-in email, phone, recent booking ids) is kept in
   `internal.deleted_account_contacts` (no API access). Members report a lost item on the booking
   ("Left something behind?" in My rides); reviewers get a push; the owner contacts both sides by email/WhatsApp.
   Contact details are never shown to the other member.
5. **Reports by or about a deleted member are deleted 30 days after the deletion**, with the sealed contact.
6. **Support email**: factostic@gmail.com (in the app and on the web page).

## How it works
- The profile row outlives the login (migration 18 drops `profiles.id → auth.users`). It is emptied and
  marked `deleted_at`; RLS already hid deleted profiles; the feed already skipped deleted owners.
- `internal.anonymize_account()` does the clean-up and is safe to repeat. It runs from:
  - the Edge Function `delete-account` (app; user id from the session, never from the body), and
  - a trigger on `auth.users` delete (dashboard deletions, and the function's own last step).
- The other members get **one** push ("X left OnMyWay · route"); the usual "X cancelled your seat" pushes are
  silenced for that member during the clean-up (`omw.silent_about`).
- A deleted member's session can stay valid for up to an hour: a trigger on every writable table rejects their
  writes (`401 account_deleted`). Nobody can open a chat with, or rate, a deleted member (`409 member_deleted`).
- Files (`avatars/<uid>/`, `verification-docs/<uid>/`) go through the Storage API: right away in
  `delete-account`, and nightly in `daily-maintenance` for anything left (also files uploaded by a lingering
  session). `daily-maintenance` also finishes deletions that stopped half-way and runs the 30-day purge.
- App: Profile → **Delete account** → screen with warnings → `DELETE` → success dialog → local data wiped,
  session cleared, welcome screen. Room v6 adds `otherDeleted` to bookings and seat requests.

## Not covered / later
- Sign in with Apple: deletion must also revoke the Apple token (add when Apple sign-in ships).
- Someone banned for safety could delete and sign up again with a new Google account. Later: keep a hash of
  the phone number / CNIC of members removed for safety reasons.
- The privacy policy must state the 30-day sealed contact and report retention (privacy policy is parked).
- The reviewer's "Lost item reported" push opens the app's home screen; there is no in-app support inbox
  (the owner handles reports in the SQL editor, see supabase/README.md).
