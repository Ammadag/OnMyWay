# OnMyWay — Supabase backend

Database schema, security rules and server functions for OnMyWay, as SQL migrations.

```
supabase/
  migrations/   run these, in order, once per Supabase project
  tests/        local test: plain Postgres 16 + stand-ins for Supabase/PostGIS
```

## 1. Apply the migrations

**Option A — SQL editor (no tools needed)**
In the Supabase dashboard → **SQL Editor** → **New query**, paste each file from `migrations/` **in filename order** and press **Run**. Every file must finish with "Success" before you run the next.

| # | File | What it creates |
|---|------|-----------------|
| 01 | `…_01_foundation.sql` | PostGIS, `internal` schema, enum types, shared triggers, `short_name()` |
| 02 | `…_02_profiles.sql` | `profiles`, `profile_private`, auto-create on sign-up |
| 03 | `…_03_vehicles_verification.sql` | `vehicles`, `user_verifications`, trust-flag trigger |
| 04 | `…_04_commute_posts.sql` | `commute_posts`, `ride_offer_details`, `ride_request_details` |
| 05 | `…_05_seat_requests_bookings.sql` | `seat_requests`, `bookings` |
| 06 | `…_06_safety.sql` | `blocks`, `reports`, `ratings`, `device_push_tokens` |
| 07 | `…_07_chat.sql` | `chat_rooms`, `chat_room_members`, `chat_messages` |
| 08 | `…_08_functions.sql` | all server functions (posts, seats, chat, feed, push) and execute grants |
| 09 | `…_09_storage_realtime.sql` | `avatars` + `verification-docs` buckets, realtime tables |
| 10 | `…_10_areas.sql` | `areas` catalogue for pickup / drop-off (read-only for members) |
| 11 | `…_11_app_lists.sql` | `my_seat_requests`, `my_bookings`, `my_chat_rooms`, `open_request_chat`, `send_chat_message`, `mark_chat_read` |
| 12 | `…_12_notifications.sql` | `notifications` table + triggers (seat requests, bookings, chat) that feed push notifications |
| 13 | `…_13_read_receipts.sql` | `my_chat_rooms` returns `other_last_read_at` (read ticks) |
| 14 | `…_14_verification_review.sql` | `reviewers`, `is_reviewer`, `review_queue`, `review_decide`, reviewer access to `verification-docs`, verification notifications |
| 15 | `…_15_reviewer_self_review.sql` | `reviewers.can_review_own` (lets a reviewer decide their own items; owner testing only) |
| 16 | `…_16_offer_requires_verification.sql` | active ride offers need CNIC + licence + verified car (`offer_requires_verification`, 403); offers pause when verification is lost |
| 17 | `…_17_expiry_and_retention.sql` | licence `expires_on` (required to approve a licence), 14-day reminder, expiry, document retention helpers for `daily-maintenance` |
| 18 | `…_18_account_deletion.sql` | account deletion (profile kept as "Deleted member", sealed contact for 30 days, clean-up trigger on `auth.users`), `report_lost_item`, `other_deleted` in `my_bookings` / `my_seat_requests` |

**Option B — Supabase CLI**: `supabase link --project-ref <ref>` then `supabase db push`.

**Rules for later changes:** never edit a migration that has been applied — add a new file with a later timestamp. Every new function in `public` must end with `revoke execute … from public, anon, authenticated;` and an explicit `grant execute … to authenticated;` (Supabase grants new functions to `anon` by default).

### Quick check after applying
Run in the SQL editor:
```sql
select count(*) from pg_tables where schemaname = 'public';           -- 17 (16 before migration 10)
select proname from pg_proc where pronamespace = 'public'::regnamespace and proname in
 ('upsert_my_commute_post','match_feed','approve_seat_request','open_chat_room'); -- 4 rows
```

## 2. Reviewing verifications

Reviewers use **Profile → Review queue** in the app. It lists submitted items with their photos
(10-minute signed links) and has Approve / Reject (reason required; the member sees it). Approval flips
the trust flags through the status trigger; the member gets a push either way. Reviewers cannot decide
their own items.

Make someone a reviewer (SQL editor; there is no way to do this from the app):

```sql
insert into public.reviewers (user_id)
select id from auth.users where email = 'reviewer@example.com';
```

Remove: `delete from public.reviewers where user_id = '<uuid>';`

Let a reviewer decide their own items (testing only): `update public.reviewers set can_review_own = true where user_id = '<uuid>';`

## 3. Contract for the app (data layer)

### Conventions
- **IDs:** posts, seat requests and chat messages use UUIDs generated on the device. Retrying the same call with the same ID is always safe.
- **Days:** `commute_days` is a bitmask, bit 0 = Monday … bit 6 = Sunday (the app's `DayOfWeek.ordinal`). Mon–Fri = `31`.
- **Times:** `time` values are wall-clock local times (`"08:05"`), with `time_zone_id` (default `Asia/Karachi`).
- **Money:** whole rupees, `integer` (`fuel_share_suggestion_pkr`, `budget_min_pkr`, `budget_max_pkr`).
- **Versions:** `commute_posts.version` starts at 1 and goes up by one on every change. Store the last synced version locally.
- **Approximate locations:** other members' posts come only through `match_feed` / `get_feed_post`, with coordinates snapped to a ~550 m grid and names shortened ("Hamza R."). Exact coordinates of other people's posts are never sent to the device.

### Errors
Functions raise PostgREST errors: HTTP status from the code, stable snake_case **message**:

| HTTP | message examples | AppError |
|---|---|---|
| 401 | `not_authenticated`, `account_deleted` (session of a deleted account) | `Auth` |
| 403 | `forbidden` | `AccessDenied` |
| 404 | `post_not_available`, `request_not_found`, `booking_not_found`, `vehicle_not_found` | `NotFound` |
| 409 | `version_conflict`, `post_deleted`, `already_requested`, `not_enough_seats`, `request_not_pending`, `post_not_active`, `total_seats_below_booked`, `booking_not_cancellable`, `member_deleted`, `booking_too_old` | `Conflict` (`version_conflict` → mark the local row `CONFLICT`) |
| 422 | `invalid_post`, `invalid_status`, `offer_details_required`, `invalid_seats`, `cannot_request_own_post`, … | `Validation` |

### Direct table access (supabase `from(...)`)
| Table | Read | Write |
|---|---|---|
| `profiles` | any signed-in member | own row: `display_name`, `bio`, `avatar_url`, `home_area_title` |
| `profile_private` | own row | own `phone_e164` |
| `vehicles` | own | insert own; update `make_model`, `color`, `registration_number`, `seats_total`, `ac_available`, `deleted_at` |
| `user_verifications` | own | insert (`draft`/`submitted`); update `document_paths`, `status` while draft/rejected |
| `commute_posts`, `ride_offer_details`, `ride_request_details` | **own posts only** | none — use functions |
| `seat_requests`, `bookings` | where you are requester/passenger or car owner | none — use functions |
| `chat_rooms`, `chat_room_members` | rooms you are in | `chat_room_members.last_read_at` on your own row (mark read) |
| `chat_messages` | rooms you are in | send with the `send_chat_message` function (repeat-safe) |
| `blocks` | own | insert / delete own |
| `reports` | own | insert |
| `ratings` | where you are rater or ratee | insert for a booking you shared (confirmed/completed) |
| `areas` | active rows | none (edit in the dashboard; see below) |

### Functions (supabase `postgrest.rpc(...)`)
| Function | Params | Returns | Notes |
|---|---|---|---|
| `upsert_my_commute_post` | `p_post jsonb`, `p_expected_version bigint?` | `{id, version, updated_at, available_seats}` | create: version `null`; update: last synced version. `p_post` = `{id, post_type, status?, visibility?, pickup_title, pickup_lat, pickup_lng, dropoff_title, dropoff_lat, dropoff_lng, departure_from, departure_to, commute_days, time_zone_id?, note?, offer: {total_seats, vehicle_id?, fuel_share_suggestion_pkr?, pickup_radius_m?, dropoff_radius_m?, ac_available?, smoking_allowed?, return_departure?} \| request: {seats_needed?, budget_min_pkr?, budget_max_pkr?, latest_arrival?, can_walk_to_pickup?}}` |
| `delete_my_commute_post` | `p_id uuid`, `p_expected_version bigint?` | `{id, deleted, version}` | soft delete; cancels open requests and bookings; repeat-safe |
| `match_feed` | `p_pickup_lat`, `p_pickup_lng`, `p_pickup_radius_m=1500`, `p_dropoff_lat?`, `p_dropoff_lng?`, `p_dropoff_radius_m=2000`, `p_post_type?`, `p_depart_around time?`, `p_depart_tolerance_min=45`, `p_days smallint=127`, `p_limit=30`, `p_offset=0` | rows of `feed_post` | nearest first; excludes own, blocked, full offers |
| `get_feed_post` | `p_post_id uuid` | 0–1 `feed_post` | for the detail screen |
| `request_seat` | `p_request_id uuid`, `p_post_id uuid`, `p_seats smallint=1`, `p_message text?` | seat request row | online-only in the app |
| `approve_seat_request` | `p_request_id uuid` | `{request, booking, room_id}` | car owner; locks and decrements seats on the server |
| `reject_seat_request` | `p_request_id uuid` | seat request row | car owner |
| `cancel_seat_request` | `p_request_id uuid` | seat request row | requester; restores seats if it was approved |
| `cancel_booking` | `p_booking_id uuid` | booking row | passenger or car owner; restores seats |
| `open_chat_room` | `p_post_id uuid` | room `uuid` | reuses the existing room with the post owner |
| `my_seat_requests` | — | rows: request + `is_incoming`, other member (`other_user_id`, `other_display_name` short, `other_avatar_url`, `other_verified`), post (`post_type`, `pickup_title`, `dropoff_title`, `departure_from`, `departure_to`, `commute_days`), `booking_id?`, `room_id?` | open requests always, closed ones from the last 14 days (migration 11) |
| `my_bookings` | — | rows: booking + `is_host`, other member, post times/titles, `time_zone_id`, `vehicle_make_model?`, `vehicle_color?`, `room_id?` | confirmed always, others from the last 14 days (migration 11) |
| `my_chat_rooms` | — | rows: `room_id, post_id?, other_user_id, other_display_name, other_avatar_url, other_verified, pickup_title?, dropoff_title?, last_message_body?, last_message_sender_id?, last_message_at?, my_last_read_at?, unread_count, created_at` | newest first (migration 11) |
| `open_request_chat` | `p_request_id uuid` | room `uuid` | car owner or requester; e.g. ask before approving (migration 11) |
| `send_chat_message` | `p_id uuid`, `p_room_id uuid`, `p_body text` | message `{id, room_id, sender_id, body, created_at}` | repeat-safe: same `p_id` = one message; use this instead of inserting into `chat_messages` (migration 11) |
| `mark_chat_read` | `p_room_id uuid`, `p_read_at timestamptz?` | new `last_read_at` | only moves forward; repeat-safe (migration 11) |
| `register_push_token` | `p_token text`, `p_platform 'android'\|'ios'` | — | moves the token if another account used it |
| `report_lost_item` | `p_id uuid`, `p_booking_id uuid`, `p_details text` | report `uuid` | passenger or car owner of the booking; works up to 30 days after it ended, also when the other member deleted their account; repeat-safe; reviewers get a push (migration 18) |

`my_bookings` and `my_seat_requests` also return `other_deleted` (migration 18): the other member deleted their account,
`other_display_name` is "Deleted member", `room_id` is null. Bookings with a deleted member are listed for 30 days.

**Account deletion** is not an RPC: the app calls the Edge Function `delete-account` (see below).

`feed_post` columns: `post_id, owner_id, owner_display_name, owner_avatar_url, owner_verified, owner_rating, owner_completed_commutes, post_type, status, approx_pickup_title, approx_pickup_lat, approx_pickup_lng, approx_dropoff_title, approx_dropoff_lat, approx_dropoff_lng, departure_from, departure_to, commute_days, time_zone_id, note, available_seats, total_seats, fuel_share_suggestion_pkr, ac_available, smoking_allowed, return_departure, seats_needed, budget_min_pkr, budget_max_pkr, latest_arrival, can_walk_to_pickup, pickup_distance_m, server_updated_at` — these map 1:1 to the app's `FeedPostEntity`.

### Realtime
Change events (respecting security rules) are published for `chat_messages`, `chat_room_members`, `seat_requests`, `bookings`. Treat each event as "refresh this from the server into Room"; never render straight from the event.

### Storage
- `avatars` (public): upload to `avatars/<user id>/<file>`; JPEG/PNG/WebP, max 2 MB.
- `verification-docs` (private): upload to `verification-docs/<user id>/<file>`; JPEG/PNG/PDF, max 5 MB; only the owner (and reviewers) can read.

### Areas
`areas` (`id, name, city, lat, lng, kind, sort_order, coords_verified, is_active`) is the pickup / drop-off list the app shows until map search exists. Rows with `coords_verified = false` are approximate centres: open the place in Google Maps, right-click it, copy the coordinates, update `lat` / `lng` in **Table Editor → areas** and set `coords_verified = true`. Add new areas the same way (lower-case `id` with dashes). Set `is_active = false` to hide one.

### Push notifications (migration 12 + Edge Function `send-push`)
- Triggers write one `notifications` row per recipient (never the member who acted, never across a block).
  Kinds: `seat_request`, `seat_approved`, `seat_declined`, `request_withdrawn`, `ride_unavailable`, `booking_cancelled`, `chat_message`.
  `data` holds string values: `type` (`seat_request` | `booking` | `chat`) and `request_id` / `post_id` / `booking_id` / `room_id`.
- Members can read their own rows and set `read_at`; nobody can insert from the app.
- A **Database Webhook** (INSERT on `notifications`, header `x-webhook-secret`) calls `functions/send-push`, which sends through
  Firebase Cloud Messaging and deletes device tokens Firebase reports as dead. Deploy it with **Verify JWT off**.
- Secrets: `FCM_SERVICE_ACCOUNT` (service-account JSON), `PUSH_WEBHOOK_SECRET` (random string, same as the webhook header).
- Tests: `SEND_PUSH_NO_SERVE=1 deno test --allow-env supabase/functions/send-push/`.

### Daily maintenance (migration 17 + Edge Function `daily-maintenance`)

- Once a day a **Cron job** (Integrations → Cron, type "Supabase Edge Function", header `x-cron-secret`) calls
  `functions/daily-maintenance`. It sends licence reminders 14 days before expiry, marks lapsed licences `expired`
  (flag off, offers pause), and deletes verification photos 30 days after the decision plus orphaned files older
  than 30 days, through the Storage API.
- Secret: `CRON_SECRET`. Deploy with **Verify JWT off**.
- Tests: `DAILY_MAINTENANCE_NO_SERVE=1 deno test --allow-env supabase/functions/daily-maintenance/`.

### Account deletion (migration 18 + Edge Function `delete-account`)

- The app calls `functions/delete-account` with the member's session (Profile → Delete account). It runs the clean-up
  (`delete_account_begin`), deletes the member's files in `avatars` and `verification-docs`, deletes the login, and marks
  the deletion finished. Deploy with **Verify JWT on**. No secrets of its own.
- What is removed and what stays: `docs/decisions/account_deletion.md`.
- `daily-maintenance` deletes files still left in deleted members' folders, finishes deletions that stopped half-way, and
  30 days after a deletion removes the sealed contact and the reports by or about the member.
- Tests: `DELETE_ACCOUNT_NO_SERVE=1 deno test --allow-env supabase/functions/delete-account/`.

**Deleting an account on request** (email to factostic@gmail.com, from the web page): check the request comes from the
account's sign-in email, then **Authentication → Users →** find the email **→ ⋯ → Delete user**. The trigger does the
clean-up; the nightly job deletes the files. Reply to the member when done.

**Lost items** (members tap "Left something behind?" on a ride; reviewers get a push). Open reports with both members'
contact details, in the SQL editor:

```sql
select r.id as report_id, r.created_at, r.details,
       reporter.email as reporter_email,
       coalesce(c.email, other.email) as other_email,
       coalesce(c.phone_e164, pp.phone_e164) as other_phone,
       (c.user_id is not null) as other_deleted_account
from public.reports r
join auth.users reporter on reporter.id = r.reporter_id
left join internal.deleted_account_contacts c on c.user_id = r.reported_user_id
left join auth.users other on other.id = r.reported_user_id
left join public.profile_private pp on pp.user_id = r.reported_user_id
where r.reason = 'lost_item' and r.status = 'open'
order by r.created_at;
```

Contact both sides yourself; never pass one member's email or phone to the other. When done:
`update public.reports set status = 'actioned' where id = '<report_id>';`

## 4. Not done yet
- Expiring old posts, Google Routes proxy (Edge Function), route groups.
- Phone verification codes (WhatsApp sender not set up yet).

## 5. Local test
`tests/` runs every migration on a plain Postgres 16 and plays through a scenario with four members (posting, feed, seat approval, chat, blocks, ratings, verification, storage). It uses small stand-ins for Supabase's `auth`/`storage` and for PostGIS distance, so it checks the logic and the security rules, not PostGIS itself.

```bash
PGPORT=5432 ./tests/run_local_test.sh   # needs psql access to a throwaway Postgres 16+ as a superuser
```
