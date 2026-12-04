# "Post your route" Implementation Notes

## Key Decisions & Architecture

1. **Areas Catalogue (Phase 1)**
   - Table `areas` serves as a curated list of pickup/drop-off areas until map search is added.
   - Areas are global/public metadata and are NOT deleted from the local database on user sign-out (`LocalDataCleaner` preserves areas).
   - `AreaDao` orders areas by `sortOrder, name` (office hubs have lower `sortOrder` values, placing them first).

2. **Offline-First Commute Post Sync (Phase 2)**
   - `CommutePostRepositoryImpl.createPost` creates a local Room record with `syncStatus = PENDING`, `version = 0L`, and enqueues a `CREATE` item in `sync_outbox`.
   - `CommutePostExecutor` builds the RPC payload dynamically from the local Room row at execution time, ensuring the latest local edits are sent.
   - `SyncCoordinator` runs in the background while the app is active, listening to network status changes, auth state changes, explicit sync triggers, and a 60-second ticker loop.
   - Coalescing: Creating and deleting an unsynced post drops both local outbox items (`DropBoth`) and hard-deletes the row locally.

3. **Form & Validation (Phase 3)**
   - Pickup and drop-off are chosen from `Area` models rather than free-text fields.
   - Validation ensures distinct pickup/drop-off areas, valid departure time window (`departTo > departFrom`), non-empty commute days, and valid budget range (`max >= min`).
   - Time selection uses Material3 `TimePicker` inside a dialog, displayed to members as `h:mm a` (e.g. "8:05 AM").

4. **My Rides Integration (Phase 4)**
   - "Your posts" section displays all local posts with their current sync status (`Pending` -> "Waiting to sync", `Failed` -> "Couldn't sync" with a "Retry" button, `Conflict` -> "Changed on another device").
   - Members can pause/resume posts and delete posts with an `AlertDialog` confirmation.

## TODOs & Future Work

- `sync-background`: Implement platform background sync (WorkManager on Android / BGTaskScheduler on iOS).
- `edit-screen`: Build a dedicated UI screen for editing existing commute posts.
- `conflict-resolution-ui`: Build a conflict resolution UI to let members resolve `SyncStatus.CONFLICT` rows manually when remote and local versions diverge.

## Manual Check List for Owner

1. **Create Ride Offer**: Go to Today → tap **Post route** → select "I'm driving" → choose pickup **Jinnah Garden**, drop-off **Blue Area (Jinnah Avenue)**, departure From 8:00 AM, To 8:15 AM, Mon–Fri, 3 seats, Rs 300 → tap **Publish ride offer**.
2. **My Rides Sync Indicator**: App navigates to **My rides**: the new post appears under "Your posts" showing "Waiting to sync" briefly, then syncs to the server. Active offer card shows "0 riders · 3 seats open".
3. **Supabase Verification**: Open Supabase Dashboard → Table Editor → `commute_posts`: the row exists with `status = active` and `version = 1`. Check `ride_offer_details` table: `total_seats = 3`, `available_seats = 3`.
4. **Offline Post Creation**: Enable **airplane mode**, post a ride request → post is saved locally and marked "Waiting to sync". Disable airplane mode → post automatically syncs to Supabase within seconds.
5. **Pause & Resume**: Tap post overflow menu → **Pause** → status pill changes to "Paused"; check Supabase `status = paused` and `version = 2`. Tap overflow → **Resume** → post becomes active again.
6. **Delete Post**: Tap post overflow → **Delete** → confirm in dialog → post disappears locally; check Supabase `deleted_at` is set and `status = deleted`.
7. **Profile Step Icons**: Open Profile tab → unverified Phone step shows a phone icon (not a checkmark).
