# OnMyWay — Architecture Improvements Plan

> **For the coding agent (Gemini in Android Studio).**
> This document is the owner-approved plan for fixing the build and revising the architecture.
> Where it conflicts with `AGENTS.md`, **this document wins** (Phase 2 updates `AGENTS.md` to match).
> Everything else in `AGENTS.md` (product rules, no payments, no Firebase DB, privacy, MVI) still applies.

---

## 0. How to work through this plan

1. Work **one phase at a time, in order**. Do not start a phase until the previous one passes its checks.
2. Before each phase, list the files you will create / modify / delete. Then do it.
3. After each phase, run that phase's **Verify** commands. If anything fails, fix it before moving on.
4. Commit after each phase on a branch named `arch-revision`, message: `arch: phase N — <title>`.
5. **Do not invent library versions.** Only change a version when the build requires it, and then take it from the library's official release notes / compatibility table.
6. **Do not add dependencies** other than those named in this document.
7. **Do not write fake/demo logic** (no hardcoded users, no fake locations, no `return ""` stubs). If something can't be implemented yet, create only the interface.
8. Project root for all paths below: the folder containing `settings.gradle.kts` (`OnMyWay/OnMyWay/`).
   Package root: `shared/src/<sourceSet>/kotlin/org/onmyway/project/` — written below as `<common>/`, `<android>/`, `<ios>/`.
9. If the build fails with a **configuration-cache** error, run the same command with `--no-configuration-cache` to see the real error, fix that, then go back to normal.

### Standard verify commands

```bash
./gradlew :shared:compileCommonMainKotlinMetadata
./gradlew :androidApp:assembleDebug
./gradlew :shared:compileKotlinIosSimulatorArm64
./gradlew :shared:testAndroidHostTest
```

---

## Phase 1 — Make the project compile

Keep the existing uncommitted fixes in `gradle/libs.versions.toml` and `shared/build.gradle.kts` (`auth-kt`, `coil-network-ktor3`, dotted accessor names). They are correct.

### 1.1 Supabase imports (wrong package names)

Maven group is `io.github.jan-tennert.supabase`, but the **Kotlin package is `io.github.jan.supabase`**.

`<common>/core/network/SupabaseProvider.kt` — replace the imports with:

```kotlin
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.functions.Functions
```

`<common>/core/di/NetworkModule.kt` — replace `import io.github.jan-tennert.supabase.SupabaseClient` with `import io.github.jan.supabase.SupabaseClient`.

### 1.2 Room database constructor

Room's KSP processor **generates** the `actual` for `AppDatabaseConstructor`. The hand-written ones clash with it.

- **Delete** `<android>/core/database/AppDatabaseConstructor.kt`
- **Delete** `<ios>/core/database/AppDatabaseConstructor.kt`
- In `<common>/core/database/AppDatabase.kt`, keep only this `expect` (remove the long comment block):

```kotlin
@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
```

- In `shared/build.gradle.kts` `dependencies { }` block: **remove** `add("kspCommonMainMetadata", libs.room.compiler)`. Keep `kspAndroid`, `kspIosArm64`, `kspIosSimulatorArm64`.
- `<ios>/core/di/DatabaseModule.kt`: remove the `factory = { ... }` argument (Room uses `@ConstructedBy`). Add `@OptIn(ExperimentalForeignApi::class)` for `URLForDirectory`.
- Both database builders: add `.setQueryCoroutineContext(Dispatchers.IO)` (import `kotlinx.coroutines.IO` in iOS/common code).

### 1.3 Time API (kotlinx-datetime 0.8.0)

From kotlinx-datetime 0.7+, `Instant` and `Clock` live in **`kotlin.time`**.

- Replace every `import kotlinx.datetime.Instant` → `import kotlin.time.Instant`
- Replace every `import kotlinx.datetime.Clock` → `import kotlin.time.Clock`
- In `shared/build.gradle.kts`, inside `kotlin { }`, add:

```kotlin
sourceSets.all {
    languageSettings.optIn("kotlin.time.ExperimentalTime")
    languageSettings.optIn("kotlin.uuid.ExperimentalUuidApi")
}
```

- **Delete** `<common>/core/common/DateTimeHelpers.kt` (date formatting belongs to UI; time source is injected — see Phase 4).

### 1.4 `Dispatchers.IO` in common code

`<common>/core/common/DispatchersProvider.kt`: add `import kotlinx.coroutines.IO`.

### 1.5 DataStore — one common factory, no `expect class`

Replace `<common>/core/datastore/DataStoreFactory.kt` with:

```kotlin
package org.onmyway.project.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import okio.Path.Companion.toPath

internal const val DATASTORE_FILE_NAME = "settings.preferences_pb"

fun createDataStore(producePath: () -> String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(produceFile = { producePath().toPath() })
```

- **Delete** `<android>/core/datastore/DataStoreFactory.kt` and `<ios>/core/datastore/DataStoreFactory.kt`.
- Android `platformModule`:
  `single<DataStore<Preferences>> { createDataStore { androidContext().filesDir.resolve(DATASTORE_FILE_NAME).absolutePath } }`
- iOS `platformModule`: same, using the `NSDocumentDirectory` path + `"/" + DATASTORE_FILE_NAME` (with `@OptIn(ExperimentalForeignApi::class)`).
- `CoreModule.kt`: remove `single { get<DataStoreFactory>().create() }`.
- If `okio` is unresolved, add `com.squareup.okio:okio` to the version catalog (use the version DataStore already depends on) and to `commonMain`.

### 1.6 Android manifest

Add inside `<manifest>` in `androidApp/src/main/AndroidManifest.xml`:

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
```

### 1.7 Version alignment (only if the build fails because of it)

The catalog pins pre-release versions (`navigation 2.8.0-alpha10`, `lifecycle 2.11.0-beta01`, `material3 1.11.0-alpha07`, `sqlite 2.5.0-alpha13`). If the build fails on these:
- align `org.jetbrains.androidx.navigation` and `org.jetbrains.androidx.lifecycle` with the versions listed in the **Compose Multiplatform 1.11 release notes**;
- align `androidx.sqlite:sqlite-bundled` with the version **Room 2.8.4** depends on.
Do not change versions that already work.

### Verify
All standard verify commands pass (the database has no DAOs yet — that's fine).

---

## Phase 2 — Record the decisions

### 2.1 Add to the top of `AGENTS.md` (right after the title block)

```markdown
## 0. Architecture Revision (Dec 2026) — overrides conflicting rules below

1. Dependency direction is `presentation → domain ← data`. Domain depends on nothing
   except `core.common`. Data implements domain repository interfaces.
2. Cross-feature domain (models, repository interfaces, shared use cases) lives in top-level
   `domain/`. `feature/<x>/` contains presentation + feature-specific use cases only.
3. One client-generated UUID per record is used both locally and on the server.
   No `localId`/`remoteId` pair. No `pendingAction` column — pending work lives in `sync_outbox`.
4. The UI watches local data with plain `Flow<T>`. Network refresh is a separate
   `suspend fun refresh…(): AppResult<Unit>`. `AppResult` has no `Loading` state;
   loading is a UI-state concern.
5. Own posts (`my_commute_posts`, syncable) and other people's posts (`feed_posts`,
   read-only cache with query key + fetchedAt) are separate tables.
6. A post and its offer/request details are one sync unit. Details tables use the post id
   as primary key with a foreign key + cascade delete and carry no sync columns.
7. Commute times are `LocalTime` + `Set<DayOfWeek>` + time-zone id. Never `Instant`.
8. Money amounts are `Long` whole PKR. Never `Double`.
9. Only these writes may be queued offline: create/update/delete own post, update own profile,
   send chat message, mark chat read. Seat request create/approve/reject/cancel and booking
   actions are online-only and fail fast with `AppError.Offline`.
10. Platform services are plain interfaces in common code, implemented per platform and bound
    in the platform Koin module. Do not use `expect class` for injectable services.
11. "Car owner" is a capability (user has a verified vehicle), not a fixed user role.
    A user can post both requests and offers.
12. Other people's posts expose approximate pickup/drop-off only; exact points are
    shared only after a confirmed booking (enforced server-side).
13. Secrets come from `local.properties` (Android) and a git-ignored `Secrets.xcconfig` (iOS),
    passed into `initKoin(AppConfig)`.
14. Google Routes calls go through a Supabase Edge Function, never directly from the app.
15. Layer rules are enforced by Konsist architecture tests in `androidHostTest`.
```

Also fix the diagram in `AGENTS.md` §4: change `presentation → domain → data` to `presentation → domain ← data`.

### 2.2 Create `docs/decisions/architecture_revision.md`

Copy the 15 points above, and for each add one line of "why" (use the reasons in this document's phases).

### Verify
Docs only — no build needed. Commit.

---

## Phase 3 — Local data model rework

The database has never shipped, so **edit in place and keep `version = 1`**. No migrations.

### 3.1 Move / replace sync enums

- Move `SyncStatus` to `<common>/domain/model/SyncStatus.kt` and simplify:

```kotlin
enum class SyncStatus { SYNCED, PENDING, FAILED, CONFLICT }
```

- **Delete** `<common>/core/database/PendingAction.kt`.

### 3.2 New domain enums (`<common>/domain/model/`)

```kotlin
enum class PostVisibility { PUBLIC, ROUTE_GROUP_ONLY, HIDDEN }
enum class VerificationStatus { NOT_SUBMITTED, DRAFT, SUBMITTED, UNDER_REVIEW, APPROVED, REJECTED, EXPIRED }
```
(`CommutePostType` and `CommutePostStatus` already exist — keep them.)

### 3.3 Type converters — replace `<common>/core/database/RoomTypeConverters.kt`

```kotlin
package org.onmyway.project.core.database

import androidx.room.TypeConverter
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.time.Instant

class RoomTypeConverters {
    @TypeConverter fun instantToLong(value: Instant?): Long? = value?.toEpochMilliseconds()
    @TypeConverter fun longToInstant(value: Long?): Instant? = value?.let(Instant::fromEpochMilliseconds)

    @TypeConverter fun localTimeToInt(value: LocalTime?): Int? = value?.toSecondOfDay()
    @TypeConverter fun intToLocalTime(value: Int?): LocalTime? = value?.let(LocalTime::fromSecondOfDay)

    /** Bitmask: bit n = DayOfWeek.entries[n] (MONDAY = bit 0). */
    @TypeConverter fun daysToMask(value: Set<DayOfWeek>): Int =
        value.fold(0) { acc, d -> acc or (1 shl d.ordinal) }
    @TypeConverter fun maskToDays(value: Int): Set<DayOfWeek> =
        DayOfWeek.entries.filter { value and (1 shl it.ordinal) != 0 }.toSet()
}
```

Enums are stored by Room natively (as their name) — no converters needed.

### 3.4 Entities — put all in `<common>/data/local/entity/`, delete the old files in `data/local/`

**`MyCommutePostEntity.kt`** (table `my_commute_posts`)

```kotlin
@Entity(tableName = "my_commute_posts", indices = [Index("status"), Index("syncStatus")])
data class MyCommutePostEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val postType: CommutePostType,
    val pickupTitle: String,
    val pickupLat: Double,
    val pickupLng: Double,
    val dropOffTitle: String,
    val dropOffLat: Double,
    val dropOffLng: Double,
    val departureFrom: LocalTime,
    val departureTo: LocalTime,
    val commuteDays: Set<DayOfWeek>,
    val timeZoneId: String,
    val note: String?,
    val visibility: PostVisibility,
    val status: CommutePostStatus,
    // sync
    val syncStatus: SyncStatus,
    val version: Long,
    val createdAt: Instant,
    val updatedAt: Instant,
    val lastSyncedAt: Instant?,
    val deletedAt: Instant?,
)
```

**`MyRideOfferDetailsEntity.kt`** (table `my_ride_offer_details`)

```kotlin
@Entity(
    tableName = "my_ride_offer_details",
    foreignKeys = [ForeignKey(
        entity = MyCommutePostEntity::class,
        parentColumns = ["id"], childColumns = ["postId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class MyRideOfferDetailsEntity(
    @PrimaryKey val postId: String,
    val vehicleId: String?,
    val totalSeats: Int,
    val availableSeats: Int,          // read-only mirror of server value
    val fuelShareSuggestionPkr: Long?,
    val pickupRadiusMeters: Int,
    val dropOffRadiusMeters: Int,
    val acAvailable: Boolean,
    val smokingAllowed: Boolean,
)
```

**`MyRideRequestDetailsEntity.kt`** (table `my_ride_request_details`) — same foreign-key pattern:

```kotlin
data class MyRideRequestDetailsEntity(
    @PrimaryKey val postId: String,
    val seatsNeeded: Int,
    val budgetMinPkr: Long?,
    val budgetMaxPkr: Long?,
    val latestArrival: LocalTime?,
    val canWalkToPickup: Boolean,
)
```

**`FeedPostEntity.kt`** (table `feed_posts`) — read-only cache of other users' posts, details flattened:

```kotlin
@Entity(tableName = "feed_posts", primaryKeys = ["queryKey", "postId"], indices = [Index("postId")])
data class FeedPostEntity(
    val queryKey: String,
    val postId: String,
    val position: Int,
    val ownerId: String,
    val ownerDisplayName: String,
    val ownerAvatarUrl: String?,
    val ownerVerified: Boolean,
    val postType: CommutePostType,
    val approxPickupTitle: String,
    val approxPickupLat: Double,
    val approxPickupLng: Double,
    val approxDropOffTitle: String,
    val approxDropOffLat: Double,
    val approxDropOffLng: Double,
    val departureFrom: LocalTime,
    val departureTo: LocalTime,
    val commuteDays: Set<DayOfWeek>,
    val timeZoneId: String,
    val status: CommutePostStatus,
    val availableSeats: Int?,          // offers
    val fuelShareSuggestionPkr: Long?, // offers
    val acAvailable: Boolean?,         // offers
    val smokingAllowed: Boolean?,      // offers
    val seatsNeeded: Int?,             // requests
    val budgetMinPkr: Long?,           // requests
    val budgetMaxPkr: Long?,           // requests
    val pickupDistanceMeters: Int?,
    val serverUpdatedAt: Instant,
)
```

**`FeedQueryEntity.kt`** (table `feed_queries`)

```kotlin
@Entity(tableName = "feed_queries")
data class FeedQueryEntity(
    @PrimaryKey val queryKey: String,
    val filterJson: String,
    val fetchedAt: Instant,
    val staleAfterSeconds: Long,
)
```

**`ProfileEntity.kt`** (table `profiles`) — no phone number, no email (own contact info comes from the auth session):

```kotlin
@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,          // = auth user id
    val displayName: String,
    val bio: String?,
    val avatarUrl: String?,
    val verificationStatus: VerificationStatus,
    val hasVerifiedVehicle: Boolean,
    val syncStatus: SyncStatus,
    val version: Long,
    val createdAt: Instant,
    val updatedAt: Instant,
    val lastSyncedAt: Instant?,
    val deletedAt: Instant?,
)
```

**`SyncOutboxEntity.kt`** (table `sync_outbox`) + enums in `<common>/data/sync/OutboxEnums.kt`:

```kotlin
enum class OutboxOperation { CREATE, UPDATE, DELETE, SEND_CHAT_MESSAGE, MARK_CHAT_READ }
enum class SyncEntityType { COMMUTE_POST, PROFILE, CHAT_MESSAGE }
enum class OutboxStatus { PENDING, IN_FLIGHT, FAILED_RETRYABLE, FAILED_PERMANENT }

@Entity(
    tableName = "sync_outbox",
    indices = [Index(value = ["entityType", "entityId"]), Index(value = ["status", "nextAttemptAt"])],
)
data class SyncOutboxEntity(
    @PrimaryKey val id: String,          // also the server idempotency key
    val operation: OutboxOperation,
    val entityType: SyncEntityType,
    val entityId: String,
    val payloadJson: String,
    val status: OutboxStatus,
    val attemptCount: Int,
    val lastError: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
    val nextAttemptAt: Instant,
)
```

### 3.5 DAOs — `<common>/data/local/dao/`

**`MyCommutePostDao`** — with a relation class:

```kotlin
data class MyCommutePostWithDetails(
    @Embedded val post: MyCommutePostEntity,
    @Relation(parentColumn = "id", entityColumn = "postId") val offer: MyRideOfferDetailsEntity?,
    @Relation(parentColumn = "id", entityColumn = "postId") val request: MyRideRequestDetailsEntity?,
)
```

Methods:
- `@Transaction @Query("SELECT * FROM my_commute_posts WHERE deletedAt IS NULL ORDER BY updatedAt DESC") fun observeAll(): Flow<List<MyCommutePostWithDetails>>`
- `@Transaction @Query("SELECT * FROM my_commute_posts WHERE id = :id") fun observeById(id: String): Flow<MyCommutePostWithDetails?>`
- `@Upsert suspend fun upsertPost(post: MyCommutePostEntity)`
- `@Upsert suspend fun upsertOffer(offer: MyRideOfferDetailsEntity)`
- `@Upsert suspend fun upsertRequest(request: MyRideRequestDetailsEntity)`
- `@Query("DELETE FROM my_ride_offer_details WHERE postId = :postId") suspend fun deleteOffer(postId: String)`
- `@Query("DELETE FROM my_ride_request_details WHERE postId = :postId") suspend fun deleteRequest(postId: String)`
- `@Query("UPDATE my_commute_posts SET syncStatus = :status, lastSyncedAt = :at, version = :version WHERE id = :id") suspend fun markSynced(id: String, status: SyncStatus, at: Instant, version: Long)`
- `@Query("DELETE FROM my_commute_posts WHERE id = :id") suspend fun hardDelete(id: String)`

Writing a post + details atomically must happen in one transaction. Do it in the repository with Room KMP's
`database.useWriterConnection { it.immediateTransaction { … } }`.

**`FeedDao`**
- `@Query("SELECT * FROM feed_posts WHERE queryKey = :key ORDER BY position") fun observePosts(key: String): Flow<List<FeedPostEntity>>`
- `@Query("SELECT * FROM feed_queries WHERE queryKey = :key") fun observeQuery(key: String): Flow<FeedQueryEntity?>`
- `@Query("DELETE FROM feed_posts WHERE queryKey = :key") suspend fun deletePosts(key: String)`
- `@Insert suspend fun insertPosts(posts: List<FeedPostEntity>)`
- `@Upsert suspend fun upsertQuery(query: FeedQueryEntity)`
- `@Query("DELETE FROM feed_queries WHERE fetchedAt < :before") suspend fun deleteQueriesOlderThan(before: Instant)` and the matching `feed_posts` cleanup (`DELETE FROM feed_posts WHERE queryKey NOT IN (SELECT queryKey FROM feed_queries)`).

**`ProfileDao`**: `observe(id): Flow<ProfileEntity?>`, `upsert(profile)`.

**`SyncOutboxDao`**
- `@Insert suspend fun insert(item: SyncOutboxEntity)`
- `@Update suspend fun update(item: SyncOutboxEntity)`
- `@Query("DELETE FROM sync_outbox WHERE id = :id") suspend fun delete(id: String)`
- `@Query("SELECT * FROM sync_outbox WHERE entityType = :type AND entityId = :entityId AND status = 'PENDING' ORDER BY createdAt") suspend fun pendingFor(type: SyncEntityType, entityId: String): List<SyncOutboxEntity>`
- `@Query("SELECT * FROM sync_outbox WHERE status IN ('PENDING','FAILED_RETRYABLE') AND nextAttemptAt <= :now ORDER BY createdAt LIMIT :limit") suspend fun due(now: Instant, limit: Int): List<SyncOutboxEntity>`
- `@Query("UPDATE sync_outbox SET status = 'PENDING' WHERE status = 'IN_FLIGHT'") suspend fun resetInFlight()`
- `@Query("SELECT COUNT(*) FROM sync_outbox WHERE entityType = :type AND entityId = :entityId AND status != 'FAILED_PERMANENT'") suspend fun openCountFor(type: SyncEntityType, entityId: String): Int`

### 3.6 Update `AppDatabase`

Register all 8 entities and expose the 4 DAOs as abstract functions. Keep `version = 1`.
Room will now write the schema into `shared/schemas/` — commit that folder.

### Verify
Standard verify commands. `shared/schemas/…/1.json` exists.

---

## Phase 4 — Domain layer reshape

### 4.1 Core primitives (`<common>/core/common/`)

**`AppResult.kt`** — remove `Loading`:

```kotlin
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val error: AppError) : AppResult<Nothing>
}
inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Error -> this
}
```

**`AppError.kt`** — add:

```kotlin
data object Offline : AppError
data class Conflict(val message: String) : AppError
data class ServerRejected(val code: String?, val message: String) : AppError
```

**`IdGenerator.kt`**

```kotlin
interface IdGenerator { fun newId(): String }
class UuidIdGenerator : IdGenerator {
    override fun newId(): String = kotlin.uuid.Uuid.random().toString()
}
```

Bind in `coreModule`: `single<IdGenerator> { UuidIdGenerator() }` and `single<kotlin.time.Clock> { kotlin.time.Clock.System }`.
Classes that need the current time take a `Clock` in their constructor (testable).

### 4.2 Domain models (`<common>/domain/model/`)

```kotlin
data class Place(val title: String, val point: GeoPoint)

data class CommuteSchedule(
    val departureFrom: LocalTime,
    val departureTo: LocalTime,
    val days: Set<DayOfWeek>,
    val timeZoneId: String = "Asia/Karachi",
)

sealed interface CommutePostDetails {
    data class Offer(
        val vehicleId: String?,
        val totalSeats: Int,
        val availableSeats: Int,
        val fuelShareSuggestionPkr: Long?,
        val pickupRadiusMeters: Int,
        val dropOffRadiusMeters: Int,
        val acAvailable: Boolean,
        val smokingAllowed: Boolean,
    ) : CommutePostDetails

    data class Request(
        val seatsNeeded: Int,
        val budgetMinPkr: Long?,
        val budgetMaxPkr: Long?,
        val latestArrival: LocalTime?,
        val canWalkToPickup: Boolean,
    ) : CommutePostDetails
}

/** A post owned by the current user. */
data class CommutePost(
    val id: String,
    val ownerId: String,
    val type: CommutePostType,
    val pickup: Place,
    val dropOff: Place,
    val schedule: CommuteSchedule,
    val note: String?,
    val visibility: PostVisibility,
    val status: CommutePostStatus,
    val details: CommutePostDetails,
    val syncStatus: SyncStatus,
    val createdAt: Instant,
    val updatedAt: Instant,
)

/** What the user fills in when creating/editing a post. No id, status or timestamps. */
data class CommutePostDraft(
    val type: CommutePostType,
    val pickup: Place,
    val dropOff: Place,
    val schedule: CommuteSchedule,
    val note: String?,
    val visibility: PostVisibility,
    val details: CommutePostDetails,
)

data class OwnerSummary(val id: String, val displayName: String, val avatarUrl: String?, val verified: Boolean)

/** Someone else's post, as returned by matching. Locations are approximate. */
data class FeedPost(
    val id: String,
    val owner: OwnerSummary,
    val type: CommutePostType,
    val approxPickup: Place,
    val approxDropOff: Place,
    val schedule: CommuteSchedule,
    val status: CommutePostStatus,
    val details: CommutePostDetails,
    val pickupDistanceMeters: Int?,
)

data class FeedFilter(
    val type: CommutePostType?,
    val pickupNear: GeoPoint,
    val pickupRadiusMeters: Int,
    val dropOffNear: GeoPoint?,
    val dropOffRadiusMeters: Int?,
    val departureAround: LocalTime?,
    val days: Set<DayOfWeek>,
) {
    /** Stable key for caching. Coordinates rounded to ~100 m so tiny GPS jitter reuses the cache. */
    fun cacheKey(): String = buildString {
        append(type?.name ?: "ANY"); append('|')
        append(pickupNear.latitude.round3()); append(','); append(pickupNear.longitude.round3()); append('|')
        append(pickupRadiusMeters); append('|')
        append(dropOffNear?.let { "${it.latitude.round3()},${it.longitude.round3()}" } ?: "-"); append('|')
        append(dropOffRadiusMeters ?: "-"); append('|')
        append(departureAround?.toSecondOfDay() ?: "-"); append('|')
        append(days.sortedBy { it.ordinal }.joinToString(",") { it.ordinal.toString() })
    }
}
private fun Double.round3(): String = ((this * 1000).roundToLong() / 1000.0).toString()

data class FeedSnapshot(val posts: List<FeedPost>, val fetchedAt: Instant?, val isStale: Boolean)

data class Profile(
    val id: String,
    val displayName: String,
    val bio: String?,
    val avatarUrl: String?,
    val verificationStatus: VerificationStatus,
    val canOfferRides: Boolean,   // = hasVerifiedVehicle
)

sealed interface SessionState {
    data object Unknown : SessionState
    data object SignedOut : SessionState
    data class SignedIn(val userId: String) : SessionState
}
```

Seat request / booking / chat models — minimal:

```kotlin
enum class SeatRequestStatus { PENDING, APPROVED, REJECTED, CANCELLED, EXPIRED }
data class SeatRequest(val id: String, val postId: String, val requesterId: String, val seats: Int,
                       val message: String?, val status: SeatRequestStatus, val createdAt: Instant)

enum class BookingStatus { RESERVED, CONFIRMED, STARTED, COMPLETED, CANCELLED_BY_PASSENGER,
                           CANCELLED_BY_HOST, NO_SHOW, DISPUTED }
data class Booking(val id: String, val postId: String, val passengerId: String, val hostId: String,
                   val seats: Int, val status: BookingStatus, val createdAt: Instant)

data class ChatRoom(val id: String, val otherUser: OwnerSummary, val lastMessagePreview: String?,
                    val lastMessageAt: Instant?, val unreadCount: Int)
data class ChatMessage(val id: String, val roomId: String, val senderId: String, val body: String,
                       val sentAt: Instant, val syncStatus: SyncStatus)
```

Delete the old `CommutePost.kt` / `Profile.kt` contents that these replace.

### 4.3 Repository interfaces (`<common>/domain/repository/`) — replace existing, add new

```kotlin
interface AuthRepository {
    val session: Flow<SessionState>
    suspend fun signInWithGoogle(): AppResult<Unit>
    suspend fun signInWithApple(): AppResult<Unit>
    suspend fun signOut(): AppResult<Unit>
}

interface ProfileRepository {
    fun observeProfile(userId: String): Flow<Profile?>
    suspend fun refreshProfile(userId: String): AppResult<Unit>
    suspend fun updateMyProfile(displayName: String, bio: String?): AppResult<Unit>   // queued
}

interface CommutePostRepository {            // own posts only
    fun observeMyPosts(): Flow<List<CommutePost>>
    fun observeMyPost(id: String): Flow<CommutePost?>
    suspend fun createPost(draft: CommutePostDraft): AppResult<String>               // queued, returns id
    suspend fun updatePost(id: String, draft: CommutePostDraft): AppResult<Unit>     // queued
    suspend fun setStatus(id: String, status: CommutePostStatus): AppResult<Unit>    // queued
    suspend fun deletePost(id: String): AppResult<Unit>                              // queued
    suspend fun refreshMyPosts(): AppResult<Unit>
}

interface MatchingRepository {               // other people's posts
    fun observeFeed(filter: FeedFilter): Flow<FeedSnapshot>
    suspend fun refreshFeed(filter: FeedFilter, force: Boolean = false): AppResult<Unit>
    suspend fun getFeedPost(id: String): AppResult<FeedPost>
}

interface SeatRequestRepository {            // all writes online-only
    fun observeIncoming(): Flow<List<SeatRequest>>
    fun observeOutgoing(): Flow<List<SeatRequest>>
    suspend fun refresh(): AppResult<Unit>
    suspend fun requestSeat(postId: String, seats: Int, message: String?): AppResult<SeatRequest>
    suspend fun approve(requestId: String): AppResult<Booking>
    suspend fun reject(requestId: String): AppResult<Unit>
    suspend fun cancel(requestId: String): AppResult<Unit>
}

interface BookingRepository {                // writes online-only
    fun observeMyBookings(): Flow<List<Booking>>
    suspend fun refresh(): AppResult<Unit>
    suspend fun cancel(bookingId: String): AppResult<Unit>
}

interface ChatRepository {
    fun observeRooms(): Flow<List<ChatRoom>>
    fun observeMessages(roomId: String): Flow<List<ChatMessage>>
    suspend fun refreshRooms(): AppResult<Unit>
    suspend fun refreshMessages(roomId: String): AppResult<Unit>
    suspend fun sendMessage(roomId: String, body: String): AppResult<String>   // queued
    suspend fun markRead(roomId: String): AppResult<Unit>                      // queued
}

interface SyncRepository {
    val pendingCount: Flow<Int>
    suspend fun processOutbox(): AppResult<Unit>
}
```

`VerificationRepository`, `VehicleRepository`, `RouteGroupRepository`: **do not create yet** — they are added with their features.

Do **not** write repository implementations in this phase (they need the Supabase schema). Keep Koin `repositoryModule` empty.

### 4.4 Platform service ports (`<common>/domain/service/`)

**Delete** `<common>/core/common/PlatformServices.kt` and both `actual` files (`<android>/core/common/PlatformServices.kt`, `<ios>/core/common/PlatformServices.kt`). Create interfaces only:

```kotlin
interface LocationProvider { suspend fun currentLocation(): AppResult<GeoPoint> }
interface PushTokenProvider { suspend fun currentToken(): String? }
interface FilePicker {
    suspend fun pickImage(): PickedFile?
    suspend fun pickDocument(): PickedFile?
}
data class PickedFile(val name: String, val mimeType: String?, val bytes: ByteArray)
data class GeofenceRequest(val id: String, val center: GeoPoint, val radiusMeters: Float)
interface GeofenceManager {
    suspend fun register(request: GeofenceRequest)
    suspend fun clear(id: String)
    suspend fun clearAll()
}
```

No implementations and no Koin bindings yet — each is implemented when its feature starts.

### Verify
Standard verify commands.

---

## Phase 5 — Mappers + unit tests

`<common>/data/mapper/`:
- `MyCommutePostWithDetails.toDomain(): CommutePost`
- `CommutePostDraft.toEntities(id, ownerId, now): Triple<MyCommutePostEntity, MyRideOfferDetailsEntity?, MyRideRequestDetailsEntity?>`
- `FeedPostEntity.toDomain(): FeedPost`
- `ProfileEntity.toDomain(): Profile`

Rules: an `Offer` draft produces only offer details, a `Request` draft only request details. If `type` and `details` don't match, throw `IllegalArgumentException` (validation happens earlier, in the use case).

Tests in `shared/src/commonTest/kotlin/…` (delete the `1 + 2 == 3` example tests):
- `RoomTypeConvertersTest` — round-trip `Instant`, `LocalTime`, and `Set<DayOfWeek>` (empty set, all 7 days, Mon+Wed+Fri).
- `FeedFilterTest` — same filter → same key; GPS change of < 50 m → same key; different days → different key.
- `CommutePostMapperTest` — draft → entities → domain round-trip for both offer and request.

### Verify
`./gradlew :shared:testAndroidHostTest` and `./gradlew :shared:iosSimulatorArm64Test` pass.

---

## Phase 6 — Sync engine foundation

All in `<common>/data/sync/`.

### 6.1 `OutboxCoalescer` (pure function)

When enqueuing a new operation for an entity that already has a `PENDING` (not `IN_FLIGHT`) item:

| Existing | Incoming | Result |
|---|---|---|
| CREATE | UPDATE | keep CREATE, replace payload with the new one |
| CREATE | DELETE | remove existing item, enqueue nothing, hard-delete the local row |
| UPDATE | UPDATE | keep one UPDATE with the new payload |
| UPDATE | DELETE | replace with DELETE |
| none / IN_FLIGHT only | any | enqueue incoming as a new item |

`SEND_CHAT_MESSAGE` and `MARK_CHAT_READ` are never merged (`MARK_CHAT_READ` for the same room may replace an older pending one).

```kotlin
sealed interface CoalesceResult {
    data class Insert(val item: SyncOutboxEntity) : CoalesceResult
    data class Replace(val existingId: String, val item: SyncOutboxEntity) : CoalesceResult
    data class DropBoth(val existingId: String) : CoalesceResult
}
object OutboxCoalescer {
    fun coalesce(existingPending: SyncOutboxEntity?, incoming: SyncOutboxEntity): CoalesceResult
}
```

### 6.2 `RetryPolicy` (pure function)

```kotlin
class RetryPolicy(
    private val baseDelaySeconds: Long = 30,
    private val maxDelaySeconds: Long = 3600,
    val maxAttempts: Int = 10,
) {
    /** 30s, 60s, 120s … capped at 1 h. */
    fun nextDelaySeconds(attemptCount: Int): Long
}
```

### 6.3 `OutboxWriter`

```kotlin
class OutboxWriter(private val dao: SyncOutboxDao, private val ids: IdGenerator,
                   private val clock: Clock, private val json: Json) {
    suspend fun enqueue(operation: OutboxOperation, entityType: SyncEntityType,
                        entityId: String, payloadJson: String): CoalesceResult
}
```
It loads `dao.pendingFor(...)`, calls `OutboxCoalescer`, applies the result. Repositories must call it **in the same Room transaction** as the local entity write.

### 6.4 `RemoteOperationExecutor` + `OutboxProcessor`

```kotlin
sealed interface ExecutionResult {
    data class Success(val serverVersion: Long) : ExecutionResult
    data class RetryableFailure(val message: String) : ExecutionResult
    data class PermanentFailure(val message: String) : ExecutionResult
    data object Conflict : ExecutionResult
}

interface RemoteOperationExecutor {
    val entityType: SyncEntityType
    suspend fun execute(item: SyncOutboxEntity): ExecutionResult
    /** Update the local row after success / failure / conflict. */
    suspend fun onResult(item: SyncOutboxEntity, result: ExecutionResult, stillHasPendingWork: Boolean)
}

class OutboxProcessor(
    private val dao: SyncOutboxDao,
    private val executors: List<RemoteOperationExecutor>,
    private val retryPolicy: RetryPolicy,
    private val networkMonitor: NetworkMonitor,
    private val clock: Clock,
) {
    suspend fun recoverAfterRestart() = dao.resetInFlight()
    /** Returns number of items processed. Stops early if offline. */
    suspend fun processDue(batchSize: Int = 20): Int
}
```

`processDue` rules:
1. If `networkMonitor.isOnline.first()` is false → return 0.
2. For each due item: set `IN_FLIGHT`; call the matching executor.
3. `Success` → delete outbox row; call `onResult` with `stillHasPendingWork = dao.openCountFor(...) > 0`
   (the entity must only be marked `SYNCED` when no newer work is waiting).
4. `RetryableFailure` → `attemptCount + 1`; if it reaches `maxAttempts` → `FAILED_PERMANENT`, otherwise `FAILED_RETRYABLE` with `nextAttemptAt = now + nextDelaySeconds`.
5. `PermanentFailure` → `FAILED_PERMANENT`; `Conflict` → `FAILED_PERMANENT` and `onResult` marks the entity `CONFLICT`.
6. Process items for the same entity in `createdAt` order; if one fails, skip the rest for that entity in this run.

No executor implementations yet (they need the Supabase backend).

### 6.5 `SyncScheduler` interface

```kotlin
interface SyncScheduler {
    fun schedulePeriodic()   // Android: WorkManager, iOS: BGTaskScheduler — implemented later
    fun requestImmediate()
}
```
Interface only.

### 6.6 Tests (`commonTest`)
- `OutboxCoalescerTest` — every row of the table above.
- `RetryPolicyTest` — attempts 0, 1, 2, 7 and the cap.
- `OutboxProcessorTest` — use an in-memory fake `SyncOutboxDao` + fake executor + fake `NetworkMonitor` (test fakes are allowed; they live only in test source sets). Cover: offline → nothing happens; success deletes the item; retryable failure schedules the next attempt; max attempts → permanent; failure blocks later items of the same entity.

### Verify
Standard verify commands + both test tasks.

---

## Phase 7 — Platform implementations: NetworkMonitor + config + session cleanup

### 7.1 NetworkMonitor

Keep the interface in `<common>/core/network/NetworkMonitor.kt`.

`<android>/core/network/AndroidNetworkMonitor.kt`:

```kotlin
class AndroidNetworkMonitor(context: Context) : NetworkMonitor {
    private val cm = context.getSystemService(ConnectivityManager::class.java)

    override val isOnline: Flow<Boolean> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(isConnected()) }
            override fun onLost(network: Network) { trySend(isConnected()) }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) { trySend(isConnected()) }
        }
        trySend(isConnected())
        cm.registerDefaultNetworkCallback(callback)
        awaitClose { cm.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged().conflate()

    private fun isConnected(): Boolean =
        cm.activeNetwork?.let(cm::getNetworkCapabilities)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
}
```

`<ios>/core/network/IosNetworkMonitor.kt`:

```kotlin
class IosNetworkMonitor : NetworkMonitor {
    override val isOnline: Flow<Boolean> = callbackFlow {
        val monitor = nw_path_monitor_create()
        nw_path_monitor_set_update_handler(monitor) { path ->
            trySend(nw_path_get_status(path) == nw_path_status_satisfied)
        }
        nw_path_monitor_set_queue(monitor, dispatch_get_main_queue())
        nw_path_monitor_start(monitor)
        awaitClose { nw_path_monitor_cancel(monitor) }
    }.distinctUntilChanged()
}
```
(imports from `platform.Network.*` and `platform.darwin.dispatch_get_main_queue`)

Bind `single<NetworkMonitor> { … }` in each platform's `platformModule`.

### 7.2 Secrets via `AppConfig`

`<common>/core/config/AppConfig.kt`:

```kotlin
data class AppConfig(val supabaseUrl: String, val supabaseAnonKey: String)
```

`Koin.kt`:

```kotlin
fun initKoin(config: AppConfig, appDeclaration: KoinAppDeclaration = {}) = startKoin {
    appDeclaration()
    modules(module { single { config } } + appModules)
}
```
Remove the old no-arg `initKoin()` overloads.

`<ios>/core/di/KoinIos.kt`:

```kotlin
fun initKoinIos(supabaseUrl: String, supabaseAnonKey: String) =
    initKoin(AppConfig(supabaseUrl, supabaseAnonKey))
```

`NetworkModule.kt`: build the Supabase client from `get<AppConfig>()`. Remove the standalone `HttpClient` single (nothing uses it). Keep the `Json` single but set `prettyPrint = false`, `isLenient = false`, keep `ignoreUnknownKeys = true`, add `encodeDefaults = true`.

**Android** — `androidApp/build.gradle.kts`:

```kotlin
import java.util.Properties

val localProps = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
android {
    buildFeatures { buildConfig = true }
    defaultConfig {
        buildConfigField("String", "SUPABASE_URL", "\"${localProps.getProperty("SUPABASE_URL", "")}\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"${localProps.getProperty("SUPABASE_ANON_KEY", "")}\"")
    }
}
```
`OnMyWayApp.kt`: `initKoin(AppConfig(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY)) { androidLogger(); androidContext(this@OnMyWayApp) }`.

**iOS**:
- Create `iosApp/Configuration/Secrets.xcconfig` (add to `.gitignore`) and `Secrets.example.xcconfig` (committed):
  ```
  // xcconfig treats // as a comment — keep the $() trick in URLs
  SUPABASE_URL = https:/$()/YOUR-PROJECT.supabase.co
  SUPABASE_ANON_KEY = your-anon-key
  ```
- In `Config.xcconfig` add `#include? "Secrets.xcconfig"`.
- In `Info.plist` add keys `SUPABASE_URL` = `$(SUPABASE_URL)` and `SUPABASE_ANON_KEY` = `$(SUPABASE_ANON_KEY)`.
- `iOSApp.swift`:
  ```swift
  init() {
      let url = Bundle.main.object(forInfoDictionaryKey: "SUPABASE_URL") as? String ?? ""
      let key = Bundle.main.object(forInfoDictionaryKey: "SUPABASE_ANON_KEY") as? String ?? ""
      KoinIosKt.doInitKoinIos(supabaseUrl: url, supabaseAnonKey: key)
  }
  ```

Add a `local.properties.example` (committed) with empty `SUPABASE_URL=` and `SUPABASE_ANON_KEY=` lines.

### 7.3 Remove the self-managed auth token

Supabase Auth manages and persists the session itself. In `SettingsDataStore.kt` remove `saveToken`, `token` and `TOKEN_KEY`. Keep the class (empty for now, used later for app preferences such as "onboarding completed").

### Verify
Standard verify commands. App launches on Android with no crash (Koin starts; Supabase client is created lazily).

---

## Phase 8 — Architecture tests (Konsist)

Add `com.lemonappdev:konsist` (latest **stable** version from Maven Central) to the catalog and to the `androidHostTest` dependencies of `shared`.

Create `shared/src/androidHostTest/kotlin/org/onmyway/project/architecture/LayerRulesTest.kt` with these rules (adapt to the Konsist API if method names differ):

1. Files in package `org.onmyway.project.domain..` must not import anything starting with:
   `androidx.`, `android.`, `io.github.jan.supabase`, `io.ktor`, `org.jetbrains.compose`, `platform.`, `org.koin`,
   `org.onmyway.project.data`, `org.onmyway.project.feature`, `org.onmyway.project.core.database`, `org.onmyway.project.core.network`.
2. Files in `org.onmyway.project.feature..` must not import `org.onmyway.project.data..`, `io.github.jan.supabase`, `io.ktor`, `androidx.room`, `androidx.datastore`.
3. Classes ending in `Entity` must reside in `org.onmyway.project.data.local..`.
4. Classes ending in `Dto` must reside in `org.onmyway.project.data.remote..`.
5. No file anywhere may import `com.google.firebase.firestore` or `com.google.firebase.database`.
6. No `expect class` declarations except in `org.onmyway.project.core.database` (Room constructor) and the template `Platform` (until it's removed in Phase 9).

Delete the example test `SharedLogicAndroidHostTest.kt`.

### Verify
`./gradlew :shared:testAndroidHostTest` passes. Temporarily add `import androidx.room.Entity` to a domain file → the test must fail → remove it.

---

## Phase 9 — App shell (replace the template UI)

1. Create `<common>/core/designsystem/theme/` with `OnMyWayTheme` (Material 3 color scheme, typography) and `<common>/core/designsystem/spacing/Spacing.kt` (`xs=4.dp, sm=8.dp, md=16.dp, lg=24.dp, xl=32.dp`). No feature screen may define its own colors or spacing.
2. Create `<common>/navigation/AppNavHost.kt` using the existing `Route` sealed interface with type-safe `composable<Route.X>` destinations. Graph: `Splash` → (`Auth` | `Home`). `Home` hosts `CreatePost`, `ChatList`, `Profile`, `VerificationCenter`.
3. Each destination is a placeholder composable in `feature/<name>/presentation/<Name>Screen.kt` showing only its title from a string resource — **no fake data**.
4. `App.kt`: `OnMyWayTheme { AppNavHost() }`. Splash does not decide auth yet (no `AuthRepository` implementation); it navigates to `Auth`. Leave a `// TODO(auth): route by SessionState` comment.
5. Delete the template: `Greeting.kt`, `GreetingUtil.kt`, `Platform.kt`, `Platform.android.kt`, `Platform.ios.kt`, `composeResources/drawable/compose-multiplatform.xml`, and the `AppAndroidPreview` in `MainActivity.kt`.

### Verify
Standard verify commands; app opens to the Auth placeholder on Android and iOS.

---

## Explicitly NOT in scope (do not do these)

- Splitting `shared` into multiple Gradle modules (deferred; Konsist tests enforce the boundaries for now).
- Relaxing the DTO ↔ Domain ↔ Entity ↔ UI mapping rule (owner hasn't decided).
- Repository implementations, Supabase DTOs, remote data sources (need the backend schema first).
- Supabase SQL: tables, RLS, approximate-location view, versioned-update RPC, Edge Functions (backend work, done separately).
- Google Maps / Places / Routes integration, FCM, WorkManager / BGTaskScheduler implementations, `compose-auth`.
- Any payment, wallet, ads or Firebase database dependency.

## Final acceptance checklist

- [ ] All standard verify commands pass, plus `./gradlew :shared:iosSimulatorArm64Test`.
- [ ] `shared/schemas/` committed; `AppDatabase` has 8 entities, 4 DAOs, `version = 1`.
- [ ] No `localId`/`remoteId`/`pendingAction` anywhere; no `kotlinx.datetime.Instant` imports.
- [ ] No `Loading` in `AppResult`; repository reads are plain `Flow`s.
- [ ] No `expect class` services; `NetworkMonitor` implemented on both platforms.
- [ ] No Supabase URL/key in git; `local.properties.example` and `Secrets.example.xcconfig` exist.
- [ ] Konsist layer tests pass.
- [ ] `AGENTS.md` §0 added and §4 diagram fixed; `docs/decisions/architecture_revision.md` exists.
