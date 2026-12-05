# OnMyWay — "Post your route" Implementation Plan (offline-first, end to end)

> **For the coding agent (Gemini in Android Studio).**
> Goal: a member picks pickup/drop-off areas, times and days, publishes a ride offer or request. The post is saved on the
> phone immediately (works offline), queued in the outbox, sent to Supabase when online, and listed under **My rides**
> with its sync state. Members can pause/resume and delete their posts.
> Backend contract: `supabase/README.md`. Architecture: `AGENTS.md` §0. Offline rules: `docs/decisions/offline_first.md`.
> Unattended rules as in `UI_REDESIGN_IMPLEMENTATION.md` §0: no questions; fallbacks and decisions go in
> `docs/decisions/post_route_notes.md`; branch `feature/post-route` from `develop`; one commit per phase with explicit
> `git add` paths; never push/merge; never touch files outside `OnMyWay/OnMyWay/`; never create Gradle files elsewhere;
> never edit `local.properties` or `iosApp/Configuration/Secrets.xcconfig`.

Paths relative to `OnMyWay/OnMyWay/`. `<common>` = `shared/src/commonMain/kotlin/org/onmyway/project`.

### Verify commands
```bash
./gradlew :shared:compileCommonMainKotlinMetadata
./gradlew :androidApp:assembleDebug
./gradlew :shared:compileKotlinIosArm64
./gradlew :shared:testAndroidHostTest
```

---

## 0. Owner setup (ALREADY DONE before you start — do not attempt)
Migration `supabase/migrations/20261204140000_10_areas.sql` has been run in Supabase. It creates table `areas`
(`id text, name text, city text, lat float8, lng float8, kind text, sort_order int, coords_verified bool, is_active bool, updated_at timestamptz`), readable by signed-in members.

---

## Phase 1 — Areas (catalogue for pickup and drop-off)

### 1.1 Domain
`<common>/domain/model/Area.kt`:
```kotlin
data class Area(val id: String, val name: String, val city: String, val point: GeoPoint, val kind: AreaKind)
enum class AreaKind { OFFICE_HUB, NEIGHBOURHOOD, LANDMARK }
```
`<common>/domain/repository/AreaRepository.kt`:
```kotlin
interface AreaRepository {
    fun observeAreas(): Flow<List<Area>>          // sorted: office hubs first, then by sort order, then name
    suspend fun refreshAreas(): AppResult<Unit>
}
```

### 1.2 Data
- `AreaEntity` (table `areas`): `@PrimaryKey id`, `name`, `city`, `lat`, `lng`, `kind: String`, `sortOrder: Int`, `updatedAt: Instant`.
- `AreaDao`: `observeAll(): Flow<List<AreaEntity>>` (`ORDER BY sortOrder, name`), `@Upsert upsertAll(list)`, `deleteNotIn(ids: List<String>)` (`DELETE FROM areas WHERE id NOT IN (:ids)`), `deleteAll()` (add to `LocalDataCleaner`? **No** — areas are not personal data; keep them on sign-out).
- `AppDatabase`: add the entity and DAO, `version = 3`, add `AutoMigration(from = 2, to = 3)`. Commit `3.json`.
  **Fallback**: as in the auth plan (destructive migration on both builders), noted.
- Remote: `@Serializable AreaDto(id, name, city, lat: Double, lng: Double, kind: String, @SerialName("sort_order") sortOrder: Int)`;
  `AreaRemoteDataSource` interface + `SupabaseAreaRemoteDataSource`: `supabase.from("areas").select().decodeList<AreaDto>()`.
- `AreaRepositoryImpl.refreshAreas()`: fetch → `upsertAll` → `deleteNotIn(fetched ids)` (only when the fetch returned ≥ 1 row). Errors → `toAppError()`.
- Koin bindings in `repositoryModule` / `databaseModule`.

### Verify → commit `post: phase 1 — areas`

---

## Phase 2 — Commute-post data layer

### 2.1 Payload mapper — `<common>/data/remote/CommutePostPayload.kt`
Build the `p_post` JSON for `upsert_my_commute_post` from `MyCommutePostWithDetails` using `kotlinx.serialization.json.buildJsonObject`:

| key | value |
|---|---|
| `id` | post id |
| `post_type` | `"ride_offer"` / `"ride_request"` |
| `status` | `"active"` / `"paused"` / `"draft"` (lower-case enum name) |
| `visibility` | `"public"` |
| `pickup_title`, `pickup_lat`, `pickup_lng`, `dropoff_title`, `dropoff_lat`, `dropoff_lng` | from the entity |
| `departure_from`, `departure_to` | `"HH:mm"` (zero-padded) |
| `commute_days` | bitmask, bit n = `DayOfWeek.entries[n]` (Mon = bit 0) — reuse `RoomTypeConverters.daysToMask` logic |
| `time_zone_id` | entity value |
| `note` | entity value or omit |
| `offer` | `{total_seats, vehicle_id?, fuel_share_suggestion_pkr?, pickup_radius_m, dropoff_radius_m, ac_available, smoking_allowed}` |
| `request` | `{seats_needed, budget_min_pkr?, budget_max_pkr?, latest_arrival? ("HH:mm"), can_walk_to_pickup}` |

Null optional values are **omitted**, not sent as `null`.

### 2.2 Remote — `<common>/data/remote/CommutePostRemoteDataSource.kt`
```kotlin
interface CommutePostRemoteDataSource {
    suspend fun upsert(post: JsonObject, expectedVersion: Long?): UpsertResult   // {version, availableSeats?}
    suspend fun delete(postId: String): Unit
    suspend fun fetchMine(): List<MyPostDto>
}
data class UpsertResult(val version: Long, val availableSeats: Int?)
```
`SupabaseCommutePostRemoteDataSource`:
- `upsert`: `supabase.postgrest.rpc("upsert_my_commute_post", buildJsonObject { put("p_post", post); put("p_expected_version", expectedVersion?.let(::JsonPrimitive) ?: JsonNull) })` → decode `{"version":…, "available_seats":…}`.
- `delete`: `rpc("delete_my_commute_post", { "p_id": postId, "p_expected_version": null })` — delete always wins.
- `fetchMine`: `from("commute_posts").select(Columns.raw("*, ride_offer_details(*), ride_request_details(*)")) { filter { exact("deleted_at", null) } }.decodeList<MyPostDto>()`.
  `MyPostDto` mirrors the table columns (snake_case `@SerialName`) plus `@SerialName("ride_offer_details") val offer: OfferDto? = null` and `@SerialName("ride_request_details") val request: RequestDto? = null`.
  PostgREST returns these one-to-one embeds as an object; if decoding fails because an array comes back, change the two fields to `List<…> = emptyList()` and use `firstOrNull()`.
- Times come back as `"08:00:00"` → parse with `LocalTime.parse(value.take(5))`.

### 2.3 Outbox executor — `<common>/data/sync/CommutePostExecutor.kt`
`class CommutePostExecutor(dao: MyCommutePostDao, remote: CommutePostRemoteDataSource, clock: Clock) : RemoteOperationExecutor`, `entityType = COMMUTE_POST`.

`execute(item)`:
- **Build the payload at execution time from the current local row** (not from `item.payloadJson`) so the newest local edit is sent. Add `@Transaction @Query("SELECT * FROM my_commute_posts WHERE id = :id") suspend fun getById(id): MyCommutePostWithDetails?` to the DAO.
- `CREATE`: row missing → `Success(0)` (nothing to send). Else `remote.upsert(payload, expectedVersion = null)`.
- `UPDATE`: row missing → `Success(0)`. Else `remote.upsert(payload, expectedVersion = row.post.version.takeIf { it > 0 })`.
- `DELETE`: `remote.delete(item.entityId)`.
- Keep the last `UpsertResult` in a private map keyed by `item.id` for `onResult` (or return it through a field — simplest working way, note it).
- Errors: `HttpRequestException` / timeouts / HTTP ≥ 500 → `RetryableFailure`; HTTP 409 with message `version_conflict` → `Conflict`; any other HTTP 4xx → `PermanentFailure(message)`; `CancellationException` rethrow; other exceptions → `RetryableFailure`.

`onResult(item, result, stillHasPendingWork)`:
- `Success` + `DELETE` → `dao.hardDelete(id)` (details cascade).
- `Success` + create/update → if the row exists: set `version = result.version`; set offer `availableSeats` from the response when present; set `syncStatus = SYNCED, lastSyncedAt = now` **only if `!stillHasPendingWork`** (otherwise keep `PENDING`). Add DAO queries as needed (`updateVersion`, `updateAvailableSeats`).
- `Conflict` → `syncStatus = CONFLICT`. `PermanentFailure` → `syncStatus = FAILED`. `RetryableFailure` → keep `PENDING`.

### 2.4 Sync coordinator — `<common>/data/sync/SyncCoordinator.kt`
Runs the outbox while the app is open (background scheduling comes later):
```kotlin
class SyncCoordinator(
    private val processor: OutboxProcessor,
    private val networkMonitor: NetworkMonitor,
    private val authRepository: AuthRepository,
    private val scope: CoroutineScope,            // Koin single: CoroutineScope(SupervisorJob() + Dispatchers.Default)
) {
    private val wake = Channel<Unit>(Channel.CONFLATED)
    fun start()          // idempotent; launches once
    fun requestSync() = wake.trySend(Unit)
}
```
`start()`: `processor.recoverAfterRestart()`, then one loop that wakes on: `requestSync()`, the network turning online, the session becoming `SignedIn`, and a 60 s ticker. On wake, if online and signed in: call `processDue()` repeatedly until it returns 0. Catch and log exceptions (Kermit); never crash the loop.
Start it once from `App()` with `LaunchedEffect(Unit) { koinInject<SyncCoordinator>().start() }` (resolve the instance outside the effect).
`SyncScheduler` stays an interface; implement it with `requestImmediate() = coordinator.requestSync()` and `schedulePeriodic() = Unit // TODO(sync-background)`.

`SyncRepositoryImpl`: `pendingCount` = new DAO query `observeOpenCount(): Flow<Int>` (`status != 'FAILED_PERMANENT'`); `processOutbox()` = `coordinator.requestSync()`, return Success; add `suspend fun retryFailed(entityId: String)` → DAO `UPDATE sync_outbox SET status='PENDING', attemptCount=0, nextAttemptAt=:now WHERE entityId=:id AND status='FAILED_PERMANENT'` + mark the post `PENDING` + `requestSync()`. Add `retryFailed` to the `SyncRepository` interface.

### 2.5 `CommutePostRepositoryImpl` — `<common>/data/repository/`
Dependencies: `AppDatabase`, `MyCommutePostDao`, `OutboxWriter`, `CommutePostRemoteDataSource`, `AuthRepository`, `IdGenerator`, `Clock`, `SyncScheduler`.

- `observeMyPosts()` = `dao.observeAll().map { list -> list.map { it.toDomain() } }`; `observeMyPost(id)` likewise.
- `createPost(draft)`: `ownerId = authRepository.currentUserId() ?: return Error(AppError.Auth("Not signed in"))`; `id = ids.newId()`; entities from the existing mapper with `syncStatus = PENDING`, `version = 0`, `status = ACTIVE`, timestamps now. In **one** Room transaction (`database.useWriterConnection { it.immediateTransaction { … } }`): upsert post + the matching details row, then `outboxWriter.enqueue(CREATE, COMMUTE_POST, id, payloadJson = "{}")`. After the transaction: `syncScheduler.requestImmediate()`. Return `Success(id)`.
- `updatePost(id, draft)`: same pattern, `UPDATE`, keep `version`, `createdAt`; `syncStatus = PENDING`. (No edit screen yet; implement anyway.)
- `setStatus(id, status)`: only `ACTIVE`/`PAUSED`; update the row (`status`, `syncStatus = PENDING`, `updatedAt`) + enqueue `UPDATE`.
- `deletePost(id)`: set `deletedAt = now`, `syncStatus = PENDING` + enqueue `DELETE`. (The coalescer turns CREATE + DELETE into "drop both" — then also `hardDelete` the row in the same transaction when `enqueue` returns `DropBoth`.)
- `refreshMyPosts()`: `remote.fetchMine()`; for each DTO: if a local row exists with `syncStatus != SYNCED` **skip it**; else upsert post + details as `SYNCED` (`version` from server, `lastSyncedAt = now`). Then hard-delete local rows that are `SYNCED` and not in the fetched list. Errors → `toAppError()`.

### 2.6 Koin
Register: `CommutePostRemoteDataSource`, `CommutePostExecutor`, `OutboxProcessor(dao, executors = listOf(get<CommutePostExecutor>()), RetryPolicy(), networkMonitor, clock)`, `OutboxWriter`, the app `CoroutineScope`, `SyncCoordinator`, `SyncScheduler`, `SyncRepository`, `CommutePostRepository`, `AreaRepository`.

### Verify → commit `post: phase 2 — commute-post data and sync`

---

## Phase 3 — "Post your route" form (wire to real data)

### 3.1 State changes — `CreatePostUiState`
Replace the free-text fields:
```kotlin
val pickup: Area? = null,
val dropOff: Area? = null,
val departFrom: LocalTime? = null,
val departTo: LocalTime? = null,
val arriveBy: LocalTime? = null,
val fuelSharePkr: String = "",      // digits only
val budgetMinPkr: String = "",      // digits only
val budgetMaxPkr: String = "",      // digits only
val areaPicker: AreaPickerTarget? = null,   // which picker is open
val timePicker: TimeTarget? = null,         // which time dialog is open
val areas: List<AreaUi> = emptyList(),
val areaQuery: String = "",
```
`enum class AreaPickerTarget { Pickup, DropOff }`, `enum class TimeTarget { From, To, ArriveBy }`, `data class AreaUi(val id: String, val name: String, val city: String)`.

`CreatePostViewModel(areaRepository, commutePostRepository)`: collect `observeAreas()` into `areas` (filtered by `areaQuery`, case-insensitive on name and city); call `refreshAreas()` once on init (ignore errors if the cache is not empty; if both cache and refresh are empty show the picker's error line "Couldn't load areas. Check your connection.").

### 3.2 UI changes — `CreatePostScreen`
- **Route card**: the two rows become buttons (keep the ring/square markers). Label "Pickup area" / "Drop-off area"; value = `name` (+ ` · city` in `label` style) or placeholder "Choose an area" in `textMuted`. Tap → `AreaPickerOpened(target)`.
- **Area picker**: `ModalBottomSheet` (Material3) with: title `titleS` "Choose pickup area" / "Choose drop-off area"; a search field (`FieldCard` style, placeholder "Search areas"); a `LazyColumn` of rows grouped by city (`labelStrong` `textMuted` city header), each row 52.dp: name `bodyStrong`, city `label` `textMuted`; selected row shows `Check` icon. Tap → `AreaPicked(id)` closes the sheet. The other end's area is shown but disabled ("Already your drop-off").
- **Times**: "Leave between" card becomes two chips side by side ("From" / "To"), "Arrive by" stays one chip ("Optional"). Each chip shows `HH:mm` in `numeral` or "--:--" placeholder; tap → `TimeChipClicked(target)` → Material3 `TimePicker` in an `AlertDialog` ("OK" / "Cancel"), 24-hour off (`is24Hour = false`), display stored as `LocalTime`. Show times to the user as `h:mm a` ("8:05 AM").
- **Fuel share** / **Budget**: numeric `FieldCard`s (keyboard `KeyboardType.Number`, digits only, max 6 digits), prefix text "Rs". Budget becomes two cards "Min" / "Max".
- Everything else (kind cards, days, steppers, privacy note, pinned Publish button) stays as built.

### 3.3 Validation (on Publish)
Errors map keys and messages:
- `pickup` "Choose a pickup area", `dropOff` "Choose a drop-off area", `sameArea` "Pickup and drop-off must be different" (shown under drop-off),
- `departFrom` "Pick a departure time", `departTo` "Pick the latest departure time", `window` "The second time must be after the first",
- `days` "Pick at least one day", `budget` "Max must be at least the min".
Defaults when valid: if `departTo` is null use `departFrom + 15 min`.

### 3.4 Publish
Map state → `CommutePostDraft` (`Place(title = area.name, point = area.point)`, `CommuteSchedule(departFrom, departTo, days, "Asia/Karachi")`, offer/request details from the form; `visibility = PUBLIC`, `note = null`). `isPublishing = true` → `commutePostRepository.createPost(draft)` → success: effect `Published` → navigate to **My rides** (`navController.navigate(Route.MyRides) { popUpTo(Route.Home) }`); error: `isPublishing = false` + error card with the message.
The post is created locally even when offline — that is the point; no network check here.

### Verify → commit `post: phase 3 — post your route form`

---

## Phase 4 — My rides lists my posts

### 4.1 State
```kotlin
data class MyRidesUiState(
    val activeOffer: ActiveOfferUi? = null,     // first ACTIVE offer, as now
    val myPosts: List<MyPostUi> = emptyList(),
    val requests: List<SeatRequestUi> = emptyList(),   // unchanged (seat requests come later)
    val confirmDeleteId: String? = null,
)
data class MyPostUi(
    val id: String, val isOffer: Boolean, val title: String,      // "Jinnah Garden → Blue Area (Jinnah Avenue)"
    val scheduleLine: String,                                     // "Mon–Fri · 8:00–8:15 AM"
    val detailLine: String,                                       // offer "2 of 3 seats open" / request "Needs 1 seat"
    val isPaused: Boolean, val sync: PostSyncUi,
)
enum class PostSyncUi { Synced, Pending, Failed, Conflict }
```
Days line: consecutive weekdays collapse ("Mon–Fri", "Mon, Wed, Fri", "Every day").

`MyRidesViewModel(commutePostRepository, syncRepository)`: observe `observeMyPosts()`; call `refreshMyPosts()` on init (ignore error, keep cache). `activeOffer.seatsLine` = "${taken} riders · ${open} seat(s) open".

### 4.2 UI — new section **"Your posts"** under the dark header, above "Seat requests"
Each post: `OmwCard(cardL, padding 14, gap 10)`:
- Row: `OfferPill()`/`RequestPill()` + if paused `OmwPill("Paused", Neutral)` + weight + overflow `IconButton` (3-dot, `contentDescription = "Post options"`) opening a `DropdownMenu`: "Pause" / "Resume", "Delete".
- Title `bodyStrong`; `scheduleLine` `label` `textMuted`; `detailLine` `label` `textMuted`.
- Sync line (only when not Synced): Pending → Clock icon 14 + "Waiting to sync" `label` `textMuted`; Failed → Info icon `danger` + "Couldn't sync" `label` `danger` + text button "Retry" (`labelStrong`) → `RetrySync(id)`; Conflict → Info icon `violet` + "Changed on another device" `label` `violet`.
- Delete asks first: `AlertDialog` "Delete this post?" / "People will no longer see it. Seat requests on it are cancelled." / "Delete" (`danger`) / "Cancel".
- Empty "Your posts": the existing "Offer seats" CTA card (keep).

Intents: `PauseClicked(id)` → `setStatus(PAUSED)`, `ResumeClicked(id)` → `setStatus(ACTIVE)`, `DeleteClicked(id)` → show dialog, `DeleteConfirmed` → `deletePost`, `DeleteDismissed`, `RetrySync(id)` → `syncRepository.retryFailed(id)`.

### Verify → commit `post: phase 4 — my rides`

---

## Phase 5 — Small fixes

1. **Profile step icons** (bug: unverified Phone showed a checkmark). Add `OmwIcons.Phone` (24×24 stroke: rounded rect `x=7 y=2 w=10 h=20 rx=2` + line `M11 18 H13`). In `ProfileScreen` choose the tile icon by **status first**: Done → `Check`; InReview → `Clock`; Todo → by kind: Phone → `Phone`, CNIC → `IdCard`, Licence → `IdCard`, Car → `Car`.
2. **Today** "Post route" / "Post your route" buttons already open Create Post — keep. After publishing, Today's "More on your route" stays empty (feed comes later) — fine.

### Verify → commit `post: phase 5 — fixes`

---

## Phase 6 — Tests and notes
Fakes: `FakeCommutePostRemote` (records calls; can throw), in-memory fake DAOs, `FakeAuthRepository`, fixed `Clock`, `kotlinx-coroutines-test`.
1. `CommutePostPayloadTest`: offer and request JSON — keys present/omitted, `"08:05"` format, Mon–Fri → `31`, lower-case enums.
2. `CommutePostExecutorTest`: CREATE sends `expectedVersion = null`; UPDATE sends the stored version; success sets SYNCED + version only when no pending work; 409 `version_conflict` → `Conflict` → row `CONFLICT`; network exception → `RetryableFailure`; DELETE success hard-deletes.
3. `CommutePostRepositoryImplTest`: `createPost` writes a PENDING row **and** one CREATE outbox item; delete of a never-synced post removes both (DropBoth); `refreshMyPosts` does not overwrite a PENDING row and removes SYNCED rows missing on the server.
4. `CreatePostViewModelTest` (update the existing one): validation keys from §3.3; same-area error; window order error; publish calls `createPost` with the mapped draft.
5. `MyRidesViewModelTest`: days line formatting ("Mon–Fri", "Mon, Wed, Fri", "Every day"); sync state mapping.

Write `docs/decisions/post_route_notes.md`: decisions, fallbacks, TODOs (`sync-background`, edit screen, conflict resolution UI), and the owner's manual check below.

### Verify → commit `post: phase 6 — tests and notes`

---

## Manual check for the owner (copy into the notes)
1. Today → **Post route** → "I'm driving" → pickup **Jinnah Garden**, drop-off **Blue Area (Jinnah Avenue)**, From 8:00 AM, To 8:15 AM, Mon–Fri, 3 seats, Rs 300 → **Publish ride offer**.
2. App opens **My rides**: the post shows, briefly "Waiting to sync", then the line disappears. The dark card shows the offer with "0 riders · 3 seats open".
3. Supabase → Table Editor → `commute_posts`: the row exists (`status = active`, `version = 1`), and `ride_offer_details` has `total_seats = 3`, `available_seats = 3`.
4. Turn on **airplane mode**, post a ride request → it shows "Waiting to sync". Turn the network back on → within a few seconds it syncs and appears in Supabase.
5. Overflow → **Pause** → "Paused" pill; Supabase `status = paused`, `version` went up by one. **Resume** → back to active.
6. Overflow → **Delete** → confirm → gone from the list; in Supabase the row has `deleted_at` set and `status = deleted`.
7. Profile: unverified Phone now shows a phone icon, not a checkmark.

## Out of scope
Feed / matching screen data, post detail data, seat requests, chat, editing a post, background sync (WorkManager / BGTaskScheduler), map search (Google Places), current-location pickup.
