# OnMyWay — Core Loop Implementation Plan (find → request → approve → chat → ride day)

> **For the coding agent (Gemini in Android Studio). The owner is away. Work through every phase, in order,
> without stopping and without asking questions.**
>
> Goal: turn the remaining placeholder screens into the real product loop, all offline-first:
> 1. **Find** people on your route (Today "More on your route" + a new **Find a ride** screen).
> 2. **Post detail** loads the real post; **request a seat** or **message** the owner.
> 3. The car owner sees **seat requests** in My rides, **approves / declines**; both sides see **bookings**.
> 4. **Chat** works (rooms list, thread, sending works offline through the outbox, unread counts, mark read).
> 5. **Realtime** keeps requests, bookings and chat fresh.
> 6. **Today** shows today's confirmed ride and the week strip from real bookings.
> 7. **Edit post**, **"Use my location"** in the area picker, and **background sync** (Android WorkManager, iOS background refresh).
>
> Backend contract: `supabase/README.md` §3 (read it fully before Phase 2). Architecture: `AGENTS.md` §0.
> Offline rules: `docs/decisions/offline_first.md`. Previous milestone: `docs/decisions/post_route_notes.md`.

Paths are relative to the repository root (it is also the Gradle root). `<common>` = `shared/src/commonMain/kotlin/org/onmyway/project`,
`<android>` = `shared/src/androidMain/kotlin/org/onmyway/project`, `<ios>` = `shared/src/iosMain/kotlin/org/onmyway/project`.

---

## 0. Rules for this run (read first)

1. **No questions.** When something is unclear, choose the safest option that fits this document, write the decision
   in `docs/decisions/core_loop_notes.md` (create it in Phase 0), and continue.
2. **Git:** Phase 0 creates branch `feature/core-loop`. **One commit per phase** with the exact message given, using
   explicit `git add <paths>` (never `git add -A` / `git add .`). Never push, merge, rebase or delete branches.
   Never commit `local.properties`, `iosApp/Configuration/Secrets.xcconfig`, or anything under `build/`.
   Leave `iosApp/iosApp.xcodeproj/project.pbxproj` out of commits.
3. **Scope:** work only inside this repository. Never create another Gradle root or nested project folder. Never edit
   `local.properties`, `Secrets.xcconfig`, or any file in `supabase/migrations/` (the server is finished — see §1).
4. **Verify after every phase** (all four must pass before committing):
   ```bash
   ./gradlew :shared:compileCommonMainKotlinMetadata
   ./gradlew :androidApp:assembleDebug
   ./gradlew :shared:compileKotlinIosArm64
   ./gradlew :shared:testAndroidHostTest
   ```
   If a phase cannot be made to pass after **3 honest attempts**, apply that phase's **Fallback** (if it has one),
   otherwise revert only the failing part, note it in `core_loop_notes.md` under "Not finished", commit what passes,
   and **continue with the next phase**. Never leave the build broken between phases.
5. **Architecture (unchanged, enforced by Konsist):** `presentation → domain ← data`. ViewModels receive **domain
   repository interfaces** only (never DAOs, DTOs, Supabase). Screens follow the existing pattern:
   `XxxRoute(...)` creates the ViewModel with `viewModel { XxxViewModel(...) }` and `koinInject()` repositories,
   collects effects, and calls a stateless `XxxScreen(state, onIntent)`. Every screen keeps `UiState`/`UiIntent`/`UiEffect`.
   Preview data lives only in `presentation/preview/`. No hard-coded colours in `feature/` (use `OmwTheme`).
6. **Product words:** commuter, car owner, ride offer, ride request, seat request, booking. Never taxi/fare/driver
   earnings/payment. Fuel share is always labelled *suggested* and settled outside the app.
7. **Privacy:** other members appear with short names ("Hamza R.") and approximate areas only. Never show phone
   numbers. Never log message bodies.
8. **Online-only actions** (AGENTS §0.9): request seat, approve, reject, cancel request, cancel booking, open chat room.
   Check `NetworkMonitor.isOnline.first()` first; if offline return `AppResult.Error(AppError.Offline)` without calling
   the server. **Queued offline:** send chat message, mark chat read (plus the existing post writes).
9. Keep every new class small and in the package named below. Add KDoc only where behaviour is not obvious.

---

## 1. Owner setup (NOT done yet — do not attempt, do not wait for it)

The owner will run `supabase/migrations/20261205100000_11_app_lists.sql` in Supabase after this run. It adds the
functions `my_seat_requests`, `my_bookings`, `my_chat_rooms`, `open_request_chat`, `send_chat_message`, `mark_chat_read`
(contract in `supabase/README.md` §3). It is already tested locally (`supabase/tests/scenario_11.sql`).
Write the app code against that contract; you cannot test it against the server, so unit-test the mapping instead.

---

## Phase 0 — Branch and notes

1. `git checkout feature/post-route` (it contains the previous milestone; `develop` does not have it yet).
2. `git checkout -b feature/core-loop`.
3. Create `docs/decisions/core_loop_notes.md` with headings: `## Decisions`, `## Fallbacks used`, `## Not finished`,
   `## Manual check for the owner` (filled in Phase 10).
4. Commit the brief and the server files that the owner prepared:
   ```bash
   git add CORE_LOOP_IMPLEMENTATION.md docs/decisions/core_loop_notes.md \
     supabase/migrations/20261205100000_11_app_lists.sql supabase/tests/scenario_11.sql \
     supabase/tests/run_local_test.sh supabase/README.md
   git commit -m "core: phase 0 — brief, migration 11, notes"
   ```

---

## Phase 1 — Shared helpers, domain models, local database v4

### 1.1 Formatting helpers — `<common>/core/presentation/Formatters.kt`
Move `LocalTime.formatAmPm()` out of `CreatePostScreen.kt` into this file (keep the same behaviour, `"8:05 AM"`) and
update its imports. Add (all pure functions, unit-tested in Phase 10):

| function | example output |
|---|---|
| `LocalTime.formatClock(): String` | `08:05` → `"8:05"`, `17:45` → `"5:45"` (12-hour, no AM/PM) |
| `formatWindow(from: LocalTime, to: LocalTime): String` | `"8:00–8:15 AM"`; if AM/PM differ `"11:45 AM–12:15 PM"` |
| `Set<DayOfWeek>.daysLabel(): String` | Mon–Fri → `"Mon–Fri"`, all 7 → `"Every day"`, Sat+Sun → `"Weekends"`, Mon–Sat → `"Mon–Sat"`, else short names joined with `", "` in week order (`"Mon, Wed, Fri"`), empty → `"No days"` |
| `DayOfWeek.shortName(): String` | `"Mon"` … `"Sun"` |
| `initialsOf(name: String): String` | `"Hamza R."` → `"HR"`, `"Sana"` → `"S"`, blank → `"?"` (max 2 letters, upper-case) |
| `routeTitle(from: String, to: String): String` | `"Jinnah Garden → Blue Area"` |
| `formatChatTime(at: Instant, now: Instant, tz: TimeZone): String` | same day `"10:24"` (24-hour), yesterday `"Yesterday"`, within 6 days `"Mon"`, else `"3 Dec"` |
| `formatMinutesUntil(minutes: Long): String` | `≤ 0` → `"now"`, `< 60` → `"in 25 min"`, else `"in 2 h 10 min"` (drop `" 0 min"`) |
| `AppError.toUserMessage(): String` | see table below |

`AppError.toUserMessage()`:

| error | text |
|---|---|
| `Offline` | `You're offline. Try again when you're connected.` |
| `Conflict` with message `not_enough_seats` | `Not enough seats left on this ride.` |
| `Conflict` `already_requested` | `You've already asked for a seat on this ride.` |
| `Conflict` `post_not_active` / `post_deleted` | `This ride is paused or no longer active.` |
| `Conflict` `request_not_pending` | `This request has already been answered.` |
| `Conflict` `booking_not_cancellable` | `This booking can't be cancelled any more.` |
| `NotFound` | `This ride is no longer available.` |
| `AccessDenied` | `You can't do that.` |
| `Validation` | `Please check the details and try again.` |
| `Auth` | `Please sign in again.` |
| anything else | `Something went wrong. Please try again.` |

`AppError.Conflict.message` holds the raw server message; match with `contains(...)` because PostgREST may wrap it.

### 1.2 Domain models (`<common>/domain/model/`)
Replace / extend as follows (update every compile error the change causes; these models are barely used yet):

```kotlin
/** Route + times of a post, used by requests, bookings and chat rooms. */
data class RouteSummary(
    val type: CommutePostType,
    val pickupTitle: String,
    val dropOffTitle: String,
    val schedule: CommuteSchedule,
)

// SeatRequest.kt
enum class SeatRequestStatus { PENDING, APPROVED, REJECTED, CANCELLED, EXPIRED }
data class SeatRequest(
    val id: String,
    val postId: String,
    val seats: Int,
    val message: String?,
    val status: SeatRequestStatus,
    val isIncoming: Boolean,          // true = someone asked for a seat on MY post
    val otherMember: OwnerSummary,    // requester (incoming) or car owner (outgoing)
    val route: RouteSummary,
    val bookingId: String?,
    val roomId: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

// Booking.kt (keep BookingStatus as is)
data class Booking(
    val id: String,
    val seatRequestId: String,
    val postId: String,
    val seats: Int,
    val status: BookingStatus,
    val isHost: Boolean,              // true = I am the car owner
    val otherMember: OwnerSummary,
    val route: RouteSummary,
    val vehicleMakeModel: String?,
    val vehicleColor: String?,
    val roomId: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

// Chat.kt
data class ChatRoom(
    val id: String,
    val postId: String?,
    val otherUser: OwnerSummary,
    val routeTitle: String?,          // "Jinnah Garden → Blue Area" or null
    val lastMessagePreview: String?,
    val lastMessageFromMe: Boolean,
    val lastMessageAt: Instant?,
    val unreadCount: Int,
    val createdAt: Instant,
)
data class ChatMessage(              // unchanged fields
    val id: String, val roomId: String, val senderId: String, val body: String,
    val sentAt: Instant, val syncStatus: SyncStatus,
)

// FeedPost.kt — add three fields
data class FeedPost(
    /* existing fields */,
    val note: String?,
    val ownerRating: Double?,
    val ownerCompletedCommutes: Int,
)
```

### 1.3 Repository interfaces (`<common>/domain/repository/`)
```kotlin
interface MatchingRepository {                       // unchanged signatures
    fun observeFeed(filter: FeedFilter): Flow<FeedSnapshot>
    suspend fun refreshFeed(filter: FeedFilter, force: Boolean = false): AppResult<Unit>
    suspend fun getFeedPost(id: String): AppResult<FeedPost>
}

interface SeatRequestRepository {
    fun observeIncoming(): Flow<List<SeatRequest>>          // pending first, then newest
    fun observeOutgoing(): Flow<List<SeatRequest>>          // newest first
    fun observeMyRequestFor(postId: String): Flow<SeatRequest?> // my newest outgoing request for that post, any status
    suspend fun refresh(): AppResult<Unit>
    suspend fun requestSeat(postId: String, seats: Int, message: String?): AppResult<Unit>   // online-only
    suspend fun approve(requestId: String): AppResult<String>   // online-only; returns chat room id
    suspend fun reject(requestId: String): AppResult<Unit>      // online-only
    suspend fun cancel(requestId: String): AppResult<Unit>      // online-only
}

interface BookingRepository {
    fun observeMyBookings(): Flow<List<Booking>>            // newest first
    suspend fun refresh(): AppResult<Unit>
    suspend fun cancel(bookingId: String): AppResult<Unit>  // online-only
}

interface ChatRepository {
    fun observeRooms(): Flow<List<ChatRoom>>                // newest activity first
    fun observeRoom(roomId: String): Flow<ChatRoom?>
    fun observeMessages(roomId: String): Flow<List<ChatMessage>>   // oldest first
    fun observeUnreadTotal(): Flow<Int>
    suspend fun refreshRooms(): AppResult<Unit>
    suspend fun refreshMessages(roomId: String): AppResult<Unit>
    suspend fun sendMessage(roomId: String, body: String): AppResult<String>   // queued; returns message id
    suspend fun retryMessage(messageId: String): AppResult<Unit>
    suspend fun markRead(roomId: String): AppResult<Unit>   // queued
    suspend fun openRoomForPost(postId: String): AppResult<String>        // online-only
    suspend fun openRoomForRequest(requestId: String): AppResult<String>  // online-only
}

interface AreaRepository {                                   // add one function
    fun observeAreas(): Flow<List<Area>>
    suspend fun refreshAreas(): AppResult<Unit>
    /** Nearest active area within [maxMeters] of [point], from the local list. Null if none. */
    suspend fun nearestArea(point: GeoPoint, maxMeters: Int = 3000): Area?
}
```
`nearestArea`: read the current list once (`observeAreas().first()`), compute haversine distance in common code
(`<common>/core/common/GeoDistance.kt`: `fun distanceMeters(a: GeoPoint, b: GeoPoint): Double`, earth radius 6 371 000 m),
return the closest within `maxMeters`.

### 1.4 Room entities and DAOs (`<common>/data/local/`)
**FeedPostEntity** — add **nullable** columns (nullable so the automatic migration works):
`note: String?`, `totalSeats: Int?`, `latestArrival: LocalTime?`, `canWalkToPickup: Boolean?`,
`ownerRating: Double?`, `ownerCompletedCommutes: Int?`. Fix `FeedMapper`: `totalSeats = totalSeats ?: availableSeats ?: 0`,
`latestArrival`, `canWalkToPickup ?: false`, new FeedPost fields (`ownerCompletedCommutes ?: 0`).
**FeedDao** — add `@Query("SELECT * FROM feed_posts WHERE postId = :postId ORDER BY rowid DESC LIMIT 1") suspend fun findAnyByPostId(postId: String): FeedPostEntity?`.

New entities (all `@PrimaryKey val id: String`; enums stored by name like the existing entities; `Set<DayOfWeek>`,
`LocalTime`, `Instant` use the existing `RoomTypeConverters`):

```kotlin
@Entity(tableName = "seat_requests", indices = [Index("postId"), Index("isIncoming")])
data class SeatRequestEntity(
    @PrimaryKey val id: String, val postId: String, val seats: Int, val message: String?,
    val status: SeatRequestStatus, val isIncoming: Boolean,
    val otherUserId: String, val otherDisplayName: String, val otherAvatarUrl: String?, val otherVerified: Boolean,
    val postType: CommutePostType, val pickupTitle: String, val dropOffTitle: String,
    val departureFrom: LocalTime, val departureTo: LocalTime, val commuteDays: Set<DayOfWeek>,
    val bookingId: String?, val roomId: String?, val createdAt: Instant, val updatedAt: Instant,
)

@Entity(tableName = "bookings", indices = [Index("postId")])
data class BookingEntity(
    @PrimaryKey val id: String, val seatRequestId: String, val postId: String, val seats: Int,
    val status: BookingStatus, val isHost: Boolean,
    val otherUserId: String, val otherDisplayName: String, val otherAvatarUrl: String?, val otherVerified: Boolean,
    val pickupTitle: String, val dropOffTitle: String, val departureFrom: LocalTime, val departureTo: LocalTime,
    val commuteDays: Set<DayOfWeek>, val timeZoneId: String,
    val vehicleMakeModel: String?, val vehicleColor: String?, val roomId: String?,
    val createdAt: Instant, val updatedAt: Instant,
)

@Entity(tableName = "chat_rooms")
data class ChatRoomEntity(
    @PrimaryKey val id: String, val postId: String?,
    val otherUserId: String, val otherDisplayName: String, val otherAvatarUrl: String?, val otherVerified: Boolean,
    val pickupTitle: String?, val dropOffTitle: String?,
    val lastMessageBody: String?, val lastMessageSenderId: String?, val lastMessageAt: Instant?,
    val myLastReadAt: Instant?, val unreadCount: Int, val createdAt: Instant,
)

@Entity(tableName = "chat_messages", indices = [Index(value = ["roomId", "sentAt"])])
data class ChatMessageEntity(
    @PrimaryKey val id: String, val roomId: String, val senderId: String, val body: String,
    val sentAt: Instant, val syncStatus: SyncStatus,
)
```
`BookingEntity.postType` is not needed (bookings are always on ride offers): map `RouteSummary.type = RIDE_OFFER`.

DAOs (one file each in `data/local/dao/`):
- **SeatRequestDao**: `observeIncoming()` = `SELECT * FROM seat_requests WHERE isIncoming = 1 ORDER BY CASE status WHEN 'PENDING' THEN 0 ELSE 1 END, createdAt DESC`;
  `observeOutgoing()` = `... WHERE isIncoming = 0 ORDER BY createdAt DESC`;
  `observeLatestOutgoingFor(postId)` = `... WHERE isIncoming = 0 AND postId = :postId ORDER BY createdAt DESC LIMIT 1`;
  `@Upsert upsertAll(list)`; `deleteAll()`.
- **BookingDao**: `observeAll()` (`ORDER BY createdAt DESC`), `@Upsert upsertAll`, `deleteAll()`.
- **ChatDao**: `observeRooms()` (`ORDER BY COALESCE(lastMessageAt, createdAt) DESC`), `observeRoom(id)`, `observeUnreadTotal()`
  (`SELECT COALESCE(SUM(unreadCount), 0) FROM chat_rooms`), `@Upsert upsertRooms`, `deleteRoomsNotIn(ids)`, `deleteAllRooms()`,
  `updateRoomPreview(roomId, body, senderId, at)`, `markRoomReadLocal(roomId, at)` (sets `unreadCount = 0, myLastReadAt = :at`),
  `observeMessages(roomId)` (`ORDER BY sentAt ASC`), `getMessage(id)`, `@Upsert upsertMessages(list)`,
  `updateMessageStatus(id, status)`, `markMessageSynced(id, sentAt)` (status SYNCED + server time), `deleteAllMessages()`.

`AppDatabase`: add the four entities and three DAOs, `version = 4`, add `AutoMigration(from = 3, to = 4)`, commit the
exported `4.json` schema. **Fallback** (only if the auto-migration fails to compile/run): add
`fallbackToDestructiveMigration(dropAllTables = true)` to both platform builders and note it.
`LocalDataCleaner`: also clear seat requests, bookings, chat rooms, chat messages. Koin: expose the new DAOs in
`repositoryModule` like the existing ones.

### Verify → commit `core: phase 1 — helpers, models, database v4`
(`git add` the changed `<common>` files, `shared/schemas/**/4.json`, notes.)

---

## Phase 2 — Feed (matching) and Post detail

### 2.1 Remote — `<common>/data/remote/MatchingRemoteDataSource.kt`
```kotlin
@Serializable data class FeedPostDto(
    @SerialName("post_id") val postId: String,
    @SerialName("owner_id") val ownerId: String,
    @SerialName("owner_display_name") val ownerDisplayName: String,
    @SerialName("owner_avatar_url") val ownerAvatarUrl: String? = null,
    @SerialName("owner_verified") val ownerVerified: Boolean = false,
    @SerialName("owner_rating") val ownerRating: Double? = null,
    @SerialName("owner_completed_commutes") val ownerCompletedCommutes: Int? = null,
    @SerialName("post_type") val postType: String,
    val status: String,
    @SerialName("approx_pickup_title") val approxPickupTitle: String,
    @SerialName("approx_pickup_lat") val approxPickupLat: Double,
    @SerialName("approx_pickup_lng") val approxPickupLng: Double,
    @SerialName("approx_dropoff_title") val approxDropOffTitle: String,
    @SerialName("approx_dropoff_lat") val approxDropOffLat: Double,
    @SerialName("approx_dropoff_lng") val approxDropOffLng: Double,
    @SerialName("departure_from") val departureFrom: String,      // "08:00:00"
    @SerialName("departure_to") val departureTo: String,
    @SerialName("commute_days") val commuteDays: Int,
    @SerialName("time_zone_id") val timeZoneId: String = "Asia/Karachi",
    val note: String? = null,
    @SerialName("available_seats") val availableSeats: Int? = null,
    @SerialName("total_seats") val totalSeats: Int? = null,
    @SerialName("fuel_share_suggestion_pkr") val fuelShareSuggestionPkr: Long? = null,
    @SerialName("ac_available") val acAvailable: Boolean? = null,
    @SerialName("smoking_allowed") val smokingAllowed: Boolean? = null,
    @SerialName("seats_needed") val seatsNeeded: Int? = null,
    @SerialName("budget_min_pkr") val budgetMinPkr: Long? = null,
    @SerialName("budget_max_pkr") val budgetMaxPkr: Long? = null,
    @SerialName("latest_arrival") val latestArrival: String? = null,
    @SerialName("can_walk_to_pickup") val canWalkToPickup: Boolean? = null,
    @SerialName("pickup_distance_m") val pickupDistanceMeters: Int? = null,
    @SerialName("server_updated_at") val serverUpdatedAt: Instant,
)
interface MatchingRemoteDataSource {
    suspend fun matchFeed(filter: FeedFilter, limit: Int = 30): List<FeedPostDto>
    suspend fun getFeedPost(id: String): FeedPostDto?
}
```
`SupabaseMatchingRemoteDataSource`: `supabase.postgrest.rpc("match_feed", params).decodeList<FeedPostDto>()` with params
`p_pickup_lat`, `p_pickup_lng`, `p_pickup_radius_m`, and only when set: `p_dropoff_lat`, `p_dropoff_lng`, `p_dropoff_radius_m`,
`p_post_type` (`"ride_offer"`/`"ride_request"`), `p_depart_around` (`"HH:mm"`); always `p_days` (bitmask, Mon = bit 0;
empty set → 127) and `p_limit`. `getFeedPost`: `rpc("get_feed_post", {p_post_id}).decodeList<FeedPostDto>().firstOrNull()`.
Mapper `FeedPostDto.toEntity(queryKey, position)` in `data/mapper/FeedMapper.kt`: times via `LocalTime.parse(s.take(5))`,
status/type via lower-case enum names (unknown → `ACTIVE` / `RIDE_OFFER`), days via `RoomTypeConverters().maskToDays`.
Also `FeedPostDto.toDomain()` = `toEntity("detail", 0).toDomain()`.

### 2.2 Repository — `<common>/data/repository/MatchingRepositoryImpl.kt`
- `observeFeed(filter)`: `combine(feedDao.observePosts(key), feedDao.observeQuery(key))` →
  `FeedSnapshot(posts, fetchedAt, isStale = fetchedAt == null || now - fetchedAt > staleAfterSeconds)`.
- `refreshFeed(filter, force)`: if `!force` and the query is fresh (younger than **300 s**) → `Success`. Otherwise fetch,
  then in one write transaction: `deletePosts(key)`, `insertPosts(...)` with `position = index`,
  `upsertQuery(FeedQueryEntity(key, filterJson = key, fetchedAt = now, staleAfterSeconds = 300))`,
  `deleteQueriesOlderThan(now - 7 days)`, `deleteOrphanedPosts()`. Errors → `toAppError()` (offline stays cached).
- `getFeedPost(id)`: try remote; on success return it. On `AppError.Offline` fall back to `feedDao.findAnyByPostId(id)`;
  if nothing cached → the original error. Remote returns no row → `AppError.NotFound`.
- Koin: `single<MatchingRemoteDataSource>`, `single<MatchingRepository>`.

### 2.3 "My route" filter — `<common>/domain/usecase/MyRouteFilter.kt` (pure function, tested)
```kotlin
/** Builds the feed filter that matches the member's newest ACTIVE post: offers see requests, requests see offers. */
fun myRouteFilter(post: CommutePost): FeedFilter = FeedFilter(
    type = if (post.type == CommutePostType.RIDE_OFFER) CommutePostType.RIDE_REQUEST else CommutePostType.RIDE_OFFER,
    pickupNear = post.pickup.point, pickupRadiusMeters = 2000,
    dropOffNear = post.dropOff.point, dropOffRadiusMeters = 3000,
    departureAround = post.schedule.departureFrom, days = post.schedule.days,
)
```

### 2.4 Shared feed row — `<common>/core/designsystem/components/PostRowCard.kt` + `<common>/core/presentation/PostRowMapper.kt`
Today and Find a ride show the same row, so it moves out of `feature/home`:
- Rename `NearbyPostUi` to `PostRowUi(postId, initials, isOffer, title, subtitle)` and move it to `PostRowCard.kt`, together
  with a `@Composable fun PostRowCard(row: PostRowUi, onClick: () -> Unit)` extracted from the nearby-card code in
  `TodayScreen` (same look). `TodayUiState.nearby` becomes `List<PostRowUi>`; update previews.
- `fun FeedPost.toPostRowUi(): PostRowUi` in `PostRowMapper.kt`:
- `initials = initialsOf(owner.displayName)`, `isOffer = type == RIDE_OFFER`
- `title = "${owner.displayName} · ${formatWindow(schedule.departureFrom, schedule.departureTo)}"`
- `subtitle` = `"${routeTitle(approxPickup.title, approxDropOff.title)} · ${seatsPart}"` where `seatsPart` is
  offer: `"N seats open"` (`"1 seat open"`), request: `"needs N seat(s)"`.

### 2.5 Today — "More on your route"
`TodayViewModel` gets `CommutePostRepository` and `MatchingRepository` (update `TodayRoute`):
- Observe `commutePostRepository.observeMyPosts()`; take the newest with `status == ACTIVE`. If none → `nearby = emptyList()`
  and keep the existing empty card.
- Otherwise `filter = myRouteFilter(post)`; `observeFeed(filter)` → first **5** posts → `nearby`; call
  `refreshFeed(filter)` once per new filter (ignore errors — the cache is shown).
- Make the "Post route" chip in the section header clickable → `PostRouteClicked` (it currently does nothing).
- `FindRideClicked` → new effect `TodayUiEffect.OpenFindRide` → navigate to `Route.FindRide`.

### 2.6 Shared area picker — `<common>/core/designsystem/components/AreaPickerSheet.kt`
Move the bottom-sheet UI that `CreatePostScreen` uses for picking an area into a reusable component (no behaviour change):
```kotlin
data class PickerOption(val id: String, val title: String, val subtitle: String)
@Composable fun AreaPickerSheet(
    title: String, query: String, options: List<PickerOption>,
    onQueryChange: (String) -> Unit, onPick: (String) -> Unit, onDismiss: () -> Unit,
    topAction: (@Composable () -> Unit)? = null,   // used in Phase 7 for "Use my location"
)
```
`CreatePostScreen` uses it (map `AreaUi` → `PickerOption(id, name, city)`).

### 2.7 New screen — Find a ride (`<common>/feature/find_ride/presentation/`)
Files: `FindRideScreen.kt` (Route + Screen), `FindRideViewModel.kt`, `FindRideUiState.kt`, `FindRideUiIntent.kt`,
`FindRideUiEffect.kt`, `preview/FindRidePreviewData.kt`, `preview/FindRideScreenPreviews.kt`.
```kotlin
enum class FindKind { Offers, Requests }   // Offers = "People driving", Requests = "People looking for a ride"
data class FindAreaUi(val id: String, val name: String, val city: String, val point: GeoPoint)
enum class FindTarget { From, To }
data class FindRideUiState(
    val kind: FindKind = FindKind.Offers,
    val from: FindAreaUi? = null,
    val to: FindAreaUi? = null,
    val days: Set<DayOfWeek> = setOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY),
    val picker: FindTarget? = null,
    val query: String = "",
    val options: List<FindAreaUi> = emptyList(),
    val isLoading: Boolean = false,
    val results: List<PostRowUi> = emptyList(),
    val searched: Boolean = false,
    val showingSaved: Boolean = false,      // offline / stale results
    val message: String? = null,
)
sealed interface FindRideUiIntent {
    data object BackClicked : FindRideUiIntent
    data class KindSelected(val kind: FindKind) : FindRideUiIntent
    data class PickerOpened(val target: FindTarget) : FindRideUiIntent
    data object PickerClosed : FindRideUiIntent
    data class QueryChanged(val text: String) : FindRideUiIntent
    data class AreaPicked(val id: String) : FindRideUiIntent
    data class DayToggled(val day: DayOfWeek) : FindRideUiIntent
    data object SwapClicked : FindRideUiIntent
    data class ResultClicked(val postId: String) : FindRideUiIntent
    data object RetryClicked : FindRideUiIntent
    data object MessageShown : FindRideUiIntent
}
sealed interface FindRideUiEffect {
    data object Back : FindRideUiEffect
    data class OpenPost(val postId: String) : FindRideUiEffect
}
```
Behaviour:
- Areas from `AreaRepository` (same filtering as CreatePost). Prefill `from`/`to` with the areas whose names match the
  newest own post's pickup/drop-off titles (if any).
- Search runs automatically whenever `from` is set and kind/from/to/days change (debounce 300 ms):
  `FeedFilter(type = RIDE_OFFER for Offers / RIDE_REQUEST for Requests, pickupNear = from.point, pickupRadiusMeters = 2500,
  dropOffNear = to?.point, dropOffRadiusMeters = 3000, departureAround = null, days = days)`;
  `observeFeed` → `results` (all, mapped with `toPostRowUi()`), `refreshFeed(filter, force = false)`;
  on error set `message = error.toUserMessage()` and `showingSaved = results.isNotEmpty()`.
- UI (use existing components only): `DarkHeader` with back button and title **"Find a ride"**; a two-option segmented row
  ("People driving" / "Looking for a ride") built from `OmwPill`/`OmwButton`; two `FieldCard`s **From** / **To**
  (To shows "Anywhere" when empty) with a swap `IconCircleButton`; `DayToggleRow` for days; results as `PostRowCard`s; loading = `CircularProgressIndicator`; empty = `OmwCard` "No one on this route yet. Try a wider area or post
  your own route."; `showingSaved` = small `SystemPill` "Showing saved results"; `message` shown in a `SnackbarHost`.
- Navigation: add `@Serializable data object FindRide : Route` and its `composable` in `AppNavHost`
  (not a top-level tab — the bottom bar stays hidden there automatically).

### 2.8 Post detail (`feature/post_detail/presentation/`)
**In this phase** build loading, mapping and the screen states. The seat-request actions are wired in **Phase 3.5** and the
Message button in **Phase 4.6** (their repositories do not exist yet — never inject an unbound repository).
Final constructor: `PostDetailViewModel(postId, matchingRepository, seatRequestRepository, chatRepository, authRepository)`;
in this phase it takes only `matchingRepository` and `authRepository`. Update `PostDetailRoute`.
On start: `isLoading = true` → `getFeedPost(postId)`: success → map; `NotFound` → `notFound = true`; other errors →
`notFound = true` + `message = toUserMessage()`. Add `RetryClicked` intent on the not-found state.

`PostDetailUi` mapping — add a field `arriveLabel: String` and use it as the second `StatTile` label instead of the fixed "Arrives":
| field | ride offer | ride request |
|---|---|---|
| `badgeText` | `"Ride offer · ${days.daysLabel()}"` | `"Ride request · ${days.daysLabel()}"` |
| `title` | `"${pickup} to ${dropOff}"` (approx titles) | same |
| `leaveTime` | `departureFrom.formatClock()` | same |
| `arriveLabel` / `arriveTime` | `"Leaves by"` / `departureTo.formatClock()` | `latestArrival` → `"Arrive by"` / clock; else `"Leaves by"` / `departureTo` |
| `seatsText` (label stays "Seats left") | `"${available} of ${total}"` | `"Needs ${seatsNeeded}"` |
| `ownerName` / `ownerInitials` / `ownerFirstName` | short name / `initialsOf` / text before the first space | same |
| `ownerLine` | rating → `"4.7 rating · 12 commutes"`; no rating → `"New member · 0 commutes"` | same |
| `badges` | `listOf("CNIC verified")` when `owner.verified`, else empty | same |
| `features` | `"AC"` if ac, `"No smoking"` if !smoking | `"Can walk to pickup"` if true |
| `rows` | `"Days" to daysLabel`, `"Leaves" to formatWindow`, `"Suggested fuel share" to "~Rs N / day"` (if set), `"Note" to note` (if set) | `"Days"`, `"Leaves"`, `"Budget" to "Rs min–max / day"` (if set), `"Note"` |
| `privacyText` | `"Exact pickup point is shared in chat after ${first} approves your seat. Fuel share is settled between you, outside the app."` | `"${first} sees your profile when you message. Exact pickup is agreed in chat."` |

State additions: `requestStatus: SeatRequestStatus?` (from `observeMyRequestFor(postId)`), `isOwnPost: Boolean`
(`post.owner.id == authRepository.currentUserId()`), `busy: Boolean`, `message: String?`,
`seatDialog: SeatDialogUi?` with `data class SeatDialogUi(val seats: Int, val maxSeats: Int, val note: String)`.
Replace `requestSent` with `requestStatus` and update the screen's bottom bar:
- own post → bottom actions hidden, show `SystemPill("This is your post")`.
- ride **request** posts → only a wide "Message ${first}" button (no seat request).
- ride **offer**, no request (or REJECTED/CANCELLED/EXPIRED) → "Request a seat" (disabled when `available == 0`, text "Full").
  Tap → `seatDialog` (Material3 `AlertDialog` with `Stepper` 1..`min(4, available)` and an optional note `OutlinedTextField`,
  max 280 chars) → Confirm → `requestSeat(postId, seats, note.ifBlank { null })` → on error `message`.
- PENDING → "Request sent · waiting for ${first}" + text button "Cancel request" → `cancel(requestId)`.
- APPROVED → "Seat confirmed" + "Message ${first}".
- Message button: if the request has a `roomId` use it; else `chatRepository.openRoomForPost(postId)` → effect `OpenChat(roomId)`.
- `busy` disables the buttons while a call runs; show errors in a `SnackbarHost`.

### Verify → commit `core: phase 2 — feed, find a ride, post detail`

---

## Phase 3 — Seat requests and bookings

### 3.1 Remote — `<common>/data/remote/SeatRequestRemoteDataSource.kt` and `BookingRemoteDataSource.kt`
DTOs mirror the function results in `supabase/README.md` (`my_seat_requests`, `my_bookings`), `@SerialName` snake_case,
times as strings (`take(5)`), `Instant` for timestamps, optional fields default to `null`.
```kotlin
interface SeatRequestRemoteDataSource {
    suspend fun mine(): List<SeatRequestDto>                       // rpc my_seat_requests
    suspend fun request(id: String, postId: String, seats: Int, message: String?)   // rpc request_seat {p_request_id, p_post_id, p_seats, p_message}
    suspend fun approve(id: String): String                        // rpc approve_seat_request → read "room_id" from the JSON object
    suspend fun reject(id: String)                                 // rpc reject_seat_request {p_request_id}
    suspend fun cancel(id: String)                                 // rpc cancel_seat_request {p_request_id}
}
interface BookingRemoteDataSource {
    suspend fun mine(): List<BookingDto>                           // rpc my_bookings
    suspend fun cancel(id: String)                                 // rpc cancel_booking {p_booking_id}
}
```
For `approve`, decode the result as `JsonObject` and take `jsonObject["room_id"]!!.jsonPrimitive.content`.
Status strings map to enums with `uppercase()` (`cancelled_by_host` → `CANCELLED_BY_HOST`); unknown → `PENDING` / `CONFIRMED`.

### 3.2 Repositories
`SeatRequestRepositoryImpl(dao, remote, networkMonitor, idGenerator, bookingRepository, commutePostRepository)`:
- `refresh()`: fetch `mine()` → one transaction: `deleteAll()` + `upsertAll(mapped)` (the server list is the truth).
- `requestSeat`: online check → `remote.request(idGenerator.newId(), postId, seats, message)` → `refresh()` → `Success`.
- `approve`: online check → `roomId = remote.approve(id)` → `refresh()`, `bookingRepository.refresh()`,
  `commutePostRepository.refreshMyPosts()` (seat counts) → `Success(roomId)`.
- `reject` / `cancel`: online check → remote → `refresh()` (+ `bookingRepository.refresh()` for cancel).
- All errors → `toAppError()`.
`BookingRepositoryImpl(dao, remote, networkMonitor, commutePostRepository)`: `refresh()` same replace-all pattern;
`cancel`: online check → remote → `refresh()` + `commutePostRepository.refreshMyPosts()`.
Mappers in `data/mapper/SeatRequestMapper.kt`, `BookingMapper.kt` (DTO → entity → domain).
Koin: bind both data sources and repositories. Avoid a Koin cycle: `SeatRequestRepositoryImpl` depends on
`BookingRepository`, never the other way round.

### 3.3 My rides (`feature/my_rides/presentation/`)
`MyRidesViewModel` additionally gets `SeatRequestRepository` and `BookingRepository` now, and `ChatRepository` in Phase 4
(until then the Message actions open the room only when `roomId` is already known). On start call
`refresh()` on both (ignore errors). State additions:
```kotlin
data class OutgoingRequestUi(val id: String, val title: String, val subtitle: String, val statusText: String,
    val statusTone: PillTone, val canCancel: Boolean, val roomId: String?)
data class BookingUi(val id: String, val title: String, val subtitle: String, val roomId: String?, val canCancel: Boolean)
// MyRidesUiState: + outgoing: List<OutgoingRequestUi>, + bookings: List<BookingUi>,
//                  + confirmCancelBookingId: String?, + busyIds: Set<String>, + message: String?
```
Mapping:
- **Seat requests** (existing `requests` list, incoming, only PENDING): `title = "${name} · ${seats} seat(s)"`,
  `subtitle = "${routeTitle} · ${formatWindow}"`, `message`, `warning = "Only N seat(s) left"` when the request needs more
  seats than the matching own post has available (look up `observeMyPosts()`), `canApprove = seats <= available`.
  Approve → `approve(id)` → effect `OpenChat(roomId)` is **not** fired; show `message = "Seat confirmed. ${first} can now chat with you."`.
  Decline → `reject(id)`. Message → `chatRepository.openRoomForRequest(id)` → `OpenChat`.
- **activeOffer**: newest ACTIVE own offer → `totalSeats`, `takenSeats = total - available`,
  `seatsLine = "${taken} riders · ${available} seats open"`, `title = routeTitle`, `overline = "YOUR OFFER · ${daysLabel}"`.
- **Your requests** (new section, outgoing, all statuses from the last 14 days): `title = "${owner}'s ride · ${seats} seat(s)"`,
  `subtitle = "${routeTitle} · ${formatWindow}"`, status pill: PENDING "Waiting" (`PillTone.VioletSoft`),
  APPROVED "Confirmed" (`PillTone.Lime`), REJECTED "Declined", CANCELLED "Cancelled", EXPIRED "Expired" (all `PillTone.Neutral`);
  `canCancel` for PENDING/APPROVED; actions "Cancel" (→ `cancel`) and "Message" (when `roomId != null`).
- **Confirmed rides** (new section, bookings with status CONFIRMED): host → `title = "Driving ${name}"`, passenger →
  `title = "Riding with ${name}"`; `subtitle = "${routeTitle} · ${daysLabel} · ${formatWindow}"`; actions "Message"
  (if `roomId`) and "Cancel" → confirm `AlertDialog` ("Cancel this booking? ${name} will be told.") → `bookingRepository.cancel`.
- `busyIds` disables the buttons of the row being processed. Errors → `message` in a `SnackbarHost`.
Section order under the header: Seat requests (if any) → Your posts → Your requests (if any) → Confirmed rides (if any).
Update `MyRidesPreviewData` with examples for every new section.

### 3.4 Today — today's ride and the week strip
Pure function in `<common>/feature/home/presentation/TodayRideSelector.kt` (tested in Phase 10):
```kotlin
data class TodayRidePick(val postId: String, val bookings: List<Booking>)   // host: all riders of that post; passenger: one
fun selectTodayRide(bookings: List<Booking>, now: Instant): TodayRidePick?
```
Rules: only `CONFIRMED`; local date-time in `route.schedule.timeZoneId`; today's `DayOfWeek` must be in `route.schedule.days`;
`now ≤ departureTo + 60 min`; pick the earliest `departureFrom`; group host bookings by `postId`.
Week strip `fun buildWeek(bookings: List<Booking>, now: Instant, tz: TimeZone): List<WeekDayUi>`: Monday–Sunday of the
current week; `Today` for today, `Done` for earlier days with a confirmed booking, `Upcoming` for later days with one,
`None` otherwise; `statusText` = earliest `departureFrom.formatClock()` that day, or `"—"`; `dayShort` = `shortName()`.
`TodayViewModel` gets `BookingRepository` now and `ChatRepository` in Phase 4 (wire "I'm at pickup" and the unread badge then);
on start `bookingRepository.refresh()`; recompute every
60 s (ticker) and when bookings change.
`TodayRideUi` mapping:
- passenger: `leaveTime = departureFrom.formatClock()`, `inLabel = formatMinutesUntil(...)`, `pickupLabel = pickupTitle`,
  `dropOffLabel = dropOffTitle`, `arriveTime = ""` (change the screen to show only `dropOffLabel` when `arriveTime` is blank),
  `driverInitials = initialsOf(host)`, `driverLine = "$host · CNIC verified"` (or just name when not verified),
  `carLine = "$make · $color"` or `"Car details in chat"`, `riders = emptyList()`, `roomId`.
- host: `driverInitials = initialsOf(own display name)` (from the profile the ViewModel already observes), `driverLine = "You're driving"`,
  `carLine = "${n} rider(s) confirmed"`, `riders = bookings.map { initialsOf(name) to AvatarTone.Violet }`, `roomId` = first rider's room.
- If `roomId == null` the Message button opens the chats tab (new effect `OpenChats`).
- **"I'm at pickup"** (`ArrivedClicked`): when not yet sent and `roomId != null` → `chatRepository.sendMessage(roomId, "I'm at the pickup point.")`
  (works offline) → `arrivedSent = true`. Reset `arrivedSent` when the selected ride changes.
- `hasUnreadNotifications` = `chatRepository.observeUnreadTotal() > 0` (until notifications exist).

### 3.5 Post detail — seat-request actions
Add `seatRequestRepository` to `PostDetailViewModel` and wire everything described in 2.8 except the Message button:
`requestStatus` from `observeMyRequestFor(postId)`, the seat dialog → `requestSeat`, "Cancel request" → `cancel`.

### Verify → commit `core: phase 3 — seat requests and bookings`

---

## Phase 4 — Chat

### 4.1 Remote — `<common>/data/remote/ChatRemoteDataSource.kt`
```kotlin
@Serializable data class ChatRoomDto(/* every column of my_chat_rooms, snake_case @SerialName, nullable where README has "?" */)
@Serializable data class ChatMessageDto(val id: String, @SerialName("room_id") val roomId: String,
    @SerialName("sender_id") val senderId: String, val body: String, @SerialName("created_at") val createdAt: Instant)
interface ChatRemoteDataSource {
    suspend fun myRooms(): List<ChatRoomDto>                                   // rpc my_chat_rooms
    suspend fun latestMessages(roomId: String, limit: Int = 50): List<ChatMessageDto>
        // from("chat_messages").select { filter { eq("room_id", roomId) }; order("created_at", Order.DESCENDING); limit(limit) }
    suspend fun send(id: String, roomId: String, body: String): ChatMessageDto // rpc send_chat_message {p_id, p_room_id, p_body}
    suspend fun markRead(roomId: String, readAt: Instant): Unit                // rpc mark_chat_read {p_room_id, p_read_at}
    suspend fun openRoomForPost(postId: String): String                        // rpc open_chat_room {p_post_id} → uuid string
    suspend fun openRoomForRequest(requestId: String): String                  // rpc open_request_chat {p_request_id}
}
```
A function returning a bare `uuid` comes back as a JSON string: `decodeAs<String>()`.

### 4.2 Outbox executor — `<common>/data/sync/ChatExecutor.kt` (`entityType = SyncEntityType.CHAT_MESSAGE`)
- `SEND_CHAT_MESSAGE` (`entityId` = message id): load the local message; missing → `Success(0)`; else
  `remote.send(id, roomId, body)`; remember the returned `createdAt` (like `CommutePostExecutor` remembers results).
  `onResult` Success → `markMessageSynced(id, serverCreatedAt)` + `updateRoomPreview`; PermanentFailure → `FAILED`;
  RetryableFailure → keep `PENDING`.
- `MARK_CHAT_READ` (`entityId` = **room id**, payload `{"read_at":"<ISO instant>"}`): `remote.markRead(roomId, readAt)`;
  nothing to do in `onResult`.
- Error mapping: copy `mapException` from `CommutePostExecutor` (401/408/429 retryable, other 4xx permanent, 409 permanent here).
Register in Koin: `OutboxProcessor(get(), listOf(get<CommutePostExecutor>(), get<ChatExecutor>()), ...)`.

### 4.3 Repository — `<common>/data/repository/ChatRepositoryImpl.kt`
- `observeRooms/observeRoom/observeMessages/observeUnreadTotal` from `ChatDao`; map with the current user id
  (`lastMessageFromMe = lastMessageSenderId == me`, `routeTitle` when both titles exist).
- `refreshRooms()`: fetch → transaction: `upsertRooms(all)`, `deleteRoomsNotIn(ids)` (only when ≥ 1 row; when the server
  returns 0 rows delete all rooms). Keep local `unreadCount = 0` for a room whose local `myLastReadAt` is newer than the
  server's (a queued mark-read has not reached the server yet).
- `refreshMessages(roomId)`: fetch latest 50 → `upsertMessages(as SYNCED, sentAt = createdAt)`. Never delete local
  `PENDING`/`FAILED` messages.
- `sendMessage(roomId, body)`: trim; blank or > 2000 chars → `AppError.Validation`. In one write transaction: insert
  `ChatMessageEntity(id = newId(), roomId, senderId = me, body, sentAt = now, PENDING)`, `updateRoomPreview(...)`,
  `outboxWriter.enqueue(SEND_CHAT_MESSAGE, CHAT_MESSAGE, id, "{}")`. Then `syncScheduler.requestImmediate()`. Return id.
- `retryMessage(id)`: `updateMessageStatus(id, PENDING)` + `syncRepository`-style reset of the `FAILED_PERMANENT` outbox row
  (`syncOutboxDao.retryFailed(id, now)`) + `requestImmediate()`.
- `markRead(roomId)`: `markRoomReadLocal(roomId, now)` + enqueue `MARK_CHAT_READ` (entityId = roomId,
  payload `{"read_at": now}`) + `requestImmediate()`.
- `openRoomForPost` / `openRoomForRequest`: online check → remote → `refreshRooms()` → `Success(roomId)`.

### 4.4 Chat list (`feature/chat/presentation/`)
`ChatListViewModel(chatRepository, authRepository)`: observe rooms; `refreshRooms()` on start. Row mapping:
`name = otherUser.displayName`, `initials`, `tone` = a stable choice per member:
`if (otherUser.id.hashCode() % 2 == 0) AvatarTone.Lime else AvatarTone.Violet`, `contextLine = routeTitle ?: "Direct message"`,
`lastMessage = (if fromMe "You: " else "") + preview` or `"No messages yet"`, `time = formatChatTime(...)` or `""`, `unread`.
Empty state (`OmwCard`): "No chats yet. Message someone from a ride on your route."

### 4.5 Chat thread
`ChatThreadViewModel(roomId, chatRepository, bookingRepository, seatRequestRepository, authRepository)`.
On start: `refreshMessages(roomId)`, `markRead(roomId)`; call `markRead` again whenever a new incoming message appears
while the screen is open.
- `header`: `initials`, `name`, `roleLine` = `"CNIC verified"` or `"Member"`, `rideTitle = routeTitle ?: "Direct message"`,
  `rideStatus` = `"Confirmed"` if a CONFIRMED booking exists with this post+member, `"Request pending"` if a PENDING request
  exists, else `""`; `postId` = room's postId (`RideContextClicked` only when not null).
- `items`: a `System("Fuel share is settled between you, outside the app.")` item first, then messages:
  `Message(id, text, mine, meta)` with `meta` = `formatChatTime` + for my messages: PENDING → `" · Sending…"`,
  FAILED → `" · Not sent – tap to retry"`.
- New intent `MessageTapped(id)`: when it is my FAILED message → `retryMessage(id)`.
- `SendClicked`: `sendMessage(roomId, draft)`; clear the draft only on success; error → `message` (snackbar).
- Quick replies stay as they are.

### 4.6 Post detail and My rides — Message buttons
Add `chatRepository` to `PostDetailViewModel` and wire the Message button as described in 2.8. Check that My rides
"Message" actions (incoming request, outgoing request, booking) and Today's Message button open the right room.

### Verify → commit `core: phase 4 — chat`

---

## Phase 5 — Realtime and session refresh

`<common>/data/sync/RealtimeCoordinator.kt` (bound as Koin `single`, started from `App()` next to `SyncCoordinator`):
```kotlin
class RealtimeCoordinator(
    private val supabase: SupabaseClient,
    private val authRepository: AuthRepository,
    private val chatRepository: ChatRepository,
    private val seatRequestRepository: SeatRequestRepository,
    private val bookingRepository: BookingRepository,
    private val commutePostRepository: CommutePostRepository,
    private val networkMonitor: NetworkMonitor,
    private val scope: CoroutineScope,
)
```
- `start()` (idempotent): collect `authRepository.session` with `collectLatest`. On `SignedIn(userId)`:
  1. Refresh once: `chatRepository.refreshRooms()`, `seatRequestRepository.refresh()`, `bookingRepository.refresh()`,
     `commutePostRepository.refreshMyPosts()` (ignore errors).
  2. Open one channel `supabase.channel("omw-user-$userId")` with
     `postgresChangeFlow<PostgresAction>(schema = "public") { table = "chat_messages" }` and the same for
     `chat_room_members`, `seat_requests`, `bookings` — **create all flows before `channel.subscribe()`**.
  3. React (debounce 500 ms per table):
     - `chat_messages` → `refreshRooms()`; if the record has `room_id` (Insert: `action.record["room_id"]?.jsonPrimitive?.content`)
       → `refreshMessages(roomId)`.
     - `chat_room_members` → `refreshRooms()`.
     - `seat_requests` → `seatRequestRepository.refresh()` + `commutePostRepository.refreshMyPosts()`.
     - `bookings` → `bookingRepository.refresh()` + `commutePostRepository.refreshMyPosts()`.
  4. When the network comes back online (`networkMonitor.isOnline` false → true) repeat step 1.
  On `SignedOut` / cancellation: `supabase.realtime.removeChannel(channel)`.
- Never render from events; they only trigger refreshes (AGENTS §6). Wrap everything in `try/catch` + Kermit `Logger.w`
  (never rethrow except `CancellationException`).
**Fallback**: if the realtime API does not compile after 3 attempts, replace step 2–3 with a 30-second polling loop
(refresh rooms, requests, bookings) while signed in, and note it.

### Verify → commit `core: phase 5 — realtime`

---

## Phase 6 — Edit post

- Navigation: add `@Serializable data class EditPost(val postId: String) : Route`; its composable shows `CreatePostRoute(postId = it.postId, ...)`.
- `CreatePostViewModel(areaRepository, commutePostRepository, postId: String? = null)`: when `postId != null`, load
  `observeMyPost(postId).first()` and fill the form (pickup/drop-off matched by area **name** == stored title; if no match keep the
  stored title/point as a custom `AreaUi` with id `"custom:<title>"`). The post type cannot change: hide/disable the kind switch.
  Publish button text **"Save changes"**; on publish call `updatePost(postId, draft)` and go back.
- My rides: add **Edit** to each own post's menu → effect `OpenEditPost(id)` → navigate to `Route.EditPost(id)`.
- Conflict rows ("Changed on another device"): add a **Reload** action → `commutePostRepository.refreshMyPosts()` (server wins).

### Verify → commit `core: phase 6 — edit post`

---

## Phase 7 — "Use my location" in the area picker

Privacy: only **coarse** location, used once, never stored or sent. It only selects the nearest listed area.

1. Interface already exists: `domain/service/LocationProvider` (`suspend fun currentLocation(): AppResult<GeoPoint>`).
2. Permission helper — `<common>/core/location/LocationPermission.kt`:
   ```kotlin
   /** Returns a function that asks for coarse location permission (if needed) and reports the result. */
   @Composable expect fun rememberLocationPermissionRequest(onResult: (granted: Boolean) -> Unit): () -> Unit
   ```
   - Android actual (`<android>/core/location/LocationPermission.android.kt`): `rememberLauncherForActivityResult(RequestPermission())`
     for `Manifest.permission.ACCESS_COARSE_LOCATION`; if already granted call `onResult(true)` directly.
   - iOS actual: `{ onResult(true) }` (the iOS provider asks for permission itself).
3. Android provider — `<android>/core/location/AndroidLocationProvider.kt`: add `com.google.android.gms:play-services-location`
   to `libs.versions.toml` (latest stable; if unsure use `21.3.0`) and to **androidMain** dependencies of `shared`.
   `FusedLocationProviderClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token)`
   awaited with `suspendCancellableCoroutine`; no permission → `AppError.AccessDenied`; null location / failure → `AppError.Unknown`.
   Add `<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />` to `androidApp/src/main/AndroidManifest.xml`.
4. iOS provider — `<ios>/core/location/IosLocationProvider.kt` (CoreLocation, main thread):
   ```kotlin
   @OptIn(ExperimentalForeignApi::class)
   class IosLocationProvider : LocationProvider {
       override suspend fun currentLocation(): AppResult<GeoPoint> = withContext(Dispatchers.Main) {
           suspendCancellableCoroutine { cont ->
               val manager = CLLocationManager()
               val delegate = OneShotLocationDelegate { result -> if (cont.isActive) cont.resume(result) }
               holder = manager to delegate                       // keep both alive until finished
               manager.delegate = delegate
               manager.desiredAccuracy = kCLLocationAccuracyKilometer
               when (manager.authorizationStatus) {
                   kCLAuthorizationStatusNotDetermined -> manager.requestWhenInUseAuthorization()  // delegate continues
                   kCLAuthorizationStatusDenied, kCLAuthorizationStatusRestricted -> cont.resume(AppResult.Error(AppError.AccessDenied))
                   else -> manager.requestLocation()
               }
               cont.invokeOnCancellation { holder = null }
           }
       }
       private var holder: Pair<CLLocationManager, OneShotLocationDelegate>? = null
   }
   private class OneShotLocationDelegate(val done: (AppResult<GeoPoint>) -> Unit) : NSObject(), CLLocationManagerDelegateProtocol {
       override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) { /* authorized → manager.requestLocation(); denied → done(AccessDenied) */ }
       override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
           val loc = didUpdateLocations.lastOrNull() as? CLLocation ?: return done(AppResult.Error(AppError.Unknown("no location")))
           loc.coordinate.useContents { done(AppResult.Success(GeoPoint(latitude, longitude))) }
       }
       override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) { done(AppResult.Error(AppError.Unknown(didFailWithError.localizedDescription))) }
   }
   ```
   Make `done` run only once. Add to `iosApp/iosApp/Info.plist`: `NSLocationWhenInUseUsageDescription` =
   "OnMyWay uses your approximate location once to pick the nearest pickup area. It is not stored or shared."
5. Bind `LocationProvider` in both `platformModule`s.
6. UI: in `AreaPickerSheet` pass `topAction` for **pickup / From** pickers only: a row with a new `OmwIcons.Location`
   (a simple map-pin vector drawn in the same style and stroke as the existing icons) and text **"Use my location"**. Flow (CreatePost + FindRide ViewModels get
   `LocationProvider`): tap → `rememberLocationPermissionRequest` → granted → intent `UseMyLocationClicked` → ViewModel calls
   `currentLocation()` → `areaRepository.nearestArea(point)` → select it and close the sheet; none within 3 km →
   message "No listed area near you. Please pick from the list."; denied → "Location is off. Pick your area from the list."
**Fallback**: if the iOS provider does not compile after 3 attempts, bind an iOS provider that returns
`AppError.Unknown("not available")`, hide the row on iOS (`expect val supportsLocationPick: Boolean`), and note it.

### Verify → commit `core: phase 7 — use my location`

---

## Phase 8 — Background sync

Common: `<common>/data/sync/BackgroundSync.kt`
```kotlin
/** Platform scheduler that runs the outbox when the app is in the background. */
interface BackgroundSync {
    fun schedulePeriodic()   // about every 15 min, only with network
    fun scheduleOneOff()     // as soon as the network is available
    fun cancelAll()
}
```
- `SyncSchedulerImpl(coordinator, backgroundSync)`: `requestImmediate()` → `coordinator.requestSync()` **and**
  `backgroundSync.scheduleOneOff()`; `schedulePeriodic()` → `backgroundSync.schedulePeriodic()`.
- `SyncCoordinator` gets `BackgroundSync` (update its Koin binding): on `SignedIn` call `backgroundSync.schedulePeriodic()`;
  on `SignedOut` call `cancelAll()`. Bind `BackgroundSyncRunner` as a Koin `single`.
- Shared entry point for workers: `<common>/data/sync/BackgroundSyncRunner.kt`
  ```kotlin
  class BackgroundSyncRunner(private val processor: OutboxProcessor, private val authRepository: AuthRepository) {
      /** Returns true when all due work was sent (or there was none). */
      suspend fun runOnce(): Boolean {
          if (authRepository.currentUserId() == null) return true
          processor.recoverAfterRestart()
          var rounds = 0
          while (processor.processDue() > 0 && rounds++ < 20) { /* keep going */ }
          return true
      }
  }
  ```

**Android** (`<android>/data/sync/`): add `androidx.work:work-runtime-ktx` (latest stable; if unsure `2.10.1`) to the catalog
and shared androidMain. `OutboxSyncWorker : CoroutineWorker, KoinComponent` → `get<BackgroundSyncRunner>().runOnce()`;
exceptions → `Result.retry()`. `AndroidBackgroundSync(context)`: unique periodic work `"omw-outbox-periodic"` (15 min,
`NetworkType.CONNECTED`, `ExistingPeriodicWorkPolicy.KEEP`); unique one-off `"omw-outbox-now"` (`CONNECTED`,
`ExistingWorkPolicy.KEEP`, exponential backoff 30 s); `cancelAll()` cancels both unique names. Koin is started in
`OnMyWayApp` (Application), so workers can use `KoinComponent`. Bind in the Android `platformModule`.

**iOS** (`<ios>/data/sync/IosBackgroundSync.kt`): identifier `"org.onmyway.project.sync"`.
- `fun registerBackgroundSync()` (top-level, called from Swift **right after** `doInitKoinIos(...)` in `iOSApp.init`, e.g.
  `IosBackgroundSyncKt.registerBackgroundSync()`):
  `BGTaskScheduler.sharedScheduler.registerForTaskWithIdentifier(ID, usingQueue = null) { task -> handle(task as BGAppRefreshTask) }`.
- `handle`: schedule the next request, launch a coroutine on `Dispatchers.Default` running `BackgroundSyncRunner.runOnce()`,
  `task.expirationHandler = { job.cancel() }`, finish with `task.setTaskCompletedWithSuccess(ok)`.
- `schedulePeriodic()` / `scheduleOneOff()`: submit `BGAppRefreshTaskRequest(ID)` with `earliestBeginDate` = now + 15 min /
  now + 1 min (ignore submit errors, log them). `cancelAll()`: `cancelTaskRequestWithIdentifier(ID)`.
- `fun onAppBecameActive()` (top-level): `SyncCoordinator.requestSync()` via Koin. In `iOSApp.swift` add
  `@Environment(\.scenePhase) private var scenePhase` and `.onChange(of: scenePhase) { if $0 == .active { IosBackgroundSyncKt.onAppBecameActive() } }`
  (use the Swift name Kotlin generates; check the generated header if the call does not compile).
- `Info.plist`: `BGTaskSchedulerPermittedIdentifiers` = `["org.onmyway.project.sync"]` and add `fetch` to `UIBackgroundModes`.
**Fallback**: if BGTaskScheduler code does not compile after 3 attempts, keep only `onAppBecameActive()` (foreground sync),
make the iOS `BackgroundSync` a no-op, and note it.

### Verify → commit `core: phase 8 — background sync`

---

## Phase 9 — Clean-up

1. Search `TODO(feature-post-detail)`, `TODO(feature-seat-request)`, `TODO(feature-chat)`, `TODO(feature-home)` and remove every
   TODO this plan resolved. Keep `NotificationsClicked` as a no-op with `TODO(notifications)`.
2. Delete `feature/home/presentation/HomeScreen.kt` and `feature/auth/presentation/AuthScreen.kt` if nothing references them.
3. Every new/changed screen has previews (loading, empty, filled, error/offline where it applies).
4. Konsist tests pass (no `data` imports in `feature`, no colour literals in `feature`).

### Verify → commit `core: phase 9 — clean-up`

---

## Phase 10 — Tests and notes

Unit tests in `shared/src/commonTest/...` (use fakes like `OutboxProcessorTest`; no network):
- `FormattersTest`: every row of the table in 1.1 (including `formatWindow` across noon, `daysLabel` cases, `initialsOf`,
  `formatChatTime` same day / yesterday / weekday / date, `formatMinutesUntil`, `toUserMessage` for each Conflict code).
- `GeoDistanceTest`: Blue Area (33.7009, 73.0387) ↔ F-9 (33.7021, 73.0227) ≈ 1.48 km (±50 m); `nearestArea` picks the closest
  and returns null beyond 3 km.
- `FeedMapperTest`: a `FeedPostDto` → entity → domain (times `"08:05:00"`, mask 31 → Mon–Fri, null seats, request fields).
- `MyRouteFilterTest`: offer → looks for requests (and vice versa), radii, days copied.
- `TodayRideSelectorTest`: no booking; booking not today; booking today but > 60 min after window; two passenger bookings →
  earliest; host with two riders on one post → one pick with 2 bookings; `buildWeek` statuses.
- `ChatExecutorTest`: send success marks SYNCED with server time; missing local message → Success; 401 → retryable;
  403 → permanent → FAILED; mark-read sends `read_at`.
- `SeatRequestMapperTest` / `BookingMapperTest`: status strings → enums (`cancelled_by_host`), incoming flag, nullable room.
- ViewModel tests (with fake repositories): `PostDetailViewModel` (offer → request dialog → requestSeat called with seats & note;
  offline → message text), `ChatThreadViewModel` (send clears draft only on success; FAILED tap → retry).

Fill `docs/decisions/core_loop_notes.md`: decisions, fallbacks used, anything not finished, and copy the manual check below.

### Verify → commit `core: phase 10 — tests and notes`

---

## Manual check for the owner (copy into the notes)

Before testing: run migration **11** in Supabase (SQL Editor → paste `supabase/migrations/20261205100000_11_app_lists.sql` → Run).
You need **two accounts** (A = car owner, B = rider), e.g. the Android phone and the iPhone.
1. **A** posts a ride offer Jinnah Garden → Blue Area, 8:00–8:15, Mon–Fri, 3 seats.
2. **B** posts a ride request on the same route. On **B**'s Today, "More on your route" lists A's offer; **A**'s Today lists B's request.
3. **B** → Today → *Find a ride* → From Jinnah Garden → A's offer appears. Open it: details, "2 of 3"/"3 of 3", privacy note.
4. **B** taps *Request a seat* → 1 seat + note → "Request sent". Within seconds **A**'s My rides shows the seat request (realtime).
5. **A** taps *Message* on the request → chat opens; send "Which gate?". **B** sees it in Chats with an unread badge; opening clears it.
6. **B** turns on airplane mode, sends "Main gate" → "Sending…"; airplane mode off → sent; **A** receives it.
7. **A** approves → "Seat confirmed"; A's offer shows "1 riders · 2 seats open"; both see it under *Confirmed rides*;
   on a weekday before 9:15, both Today screens show today's ride, and the week strip marks the days.
8. **B** taps *I'm at pickup* → A receives "I'm at the pickup point."
9. **B** cancels the booking → A's seats go back to 3 open.
10. **A** edits the offer (My rides → menu → Edit) to 8:10–8:25 → Supabase `commute_posts.version` goes up.
11. Area picker → *Use my location* → asks permission once → selects the nearest area (or explains why not).
12. Android: kill the app with a queued chat message offline, reconnect → the message is delivered within ~15 min without opening the app.

---

## Out of scope (do NOT build in this run)
Push notifications (needs Firebase/APNs setup by the owner), native iOS Google sign-in, Apple sign-in, verification
document upload and vehicles screens, ratings, reports/blocks UI, map/place search (Google Places / Geoapify), notifications
screen, post expiry job, removing the `-Xdisable-phases=CacheBuilder` flags, any change in `supabase/migrations/`.
