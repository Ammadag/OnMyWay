# Agent Instructions — KMP Carpool Community App

This repository is for a full-scale cross-platform carpool/community app built with Kotlin Multiplatform and Compose Multiplatform.

The product is **not** a taxi app, **not** a ride-hailing app, and **not** a payment/wallet app. It is a trusted daily commute community where passengers and car owners can post structured commute routes, discover matching commuters, chat safely, manage seat requests, and build recurring office commute relationships.

These instructions are strict. Follow them before creating, modifying, or deleting code.

---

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
16. The repository root **is** the Gradle root (`settings.gradle.kts`, `androidApp/`, `shared/`, `iosApp/`, `supabase/`).
    Never create a nested project folder or a second Gradle root, never move or flatten folders, never run
    `git init` or replace `.git`, and never delete files you did not create in the current task.

---

## 1. Product Context

The app connects daily office commuters on similar routes, initially inspired by Islamabad/Rawalpindi office routes such as:

- Jinnah Garden → Blue Area
- Naval Anchorage → Blue Area
- Soan Garden → Blue Area
- PWD / Bahria / DHA / Gulberg → major office areas

Both passengers and car owners can post.

### Passenger post

A passenger creates a structured **Ride Request** with:

- pickup area / landmark
- drop-off area / landmark
- preferred departure time window
- latest arrival time
- days of commute
- seats needed
- optional budget range
- pickup flexibility
- optional note

### Driver / car owner post

A car owner creates a structured **Ride Offer** with all common route fields plus:

- vehicle reference
- available seats
- total seats
- fare/fuel-share suggestion
- pickup radius
- drop-off radius
- AC availability
- smoking preference
- gender preference, later-stage
- recurring route availability

The app should feel like a structured community feed, not a free-text social media wall.

---

## 2. Non-Negotiable Product Decisions

Do not implement or add dependencies for:

- in-app payments
- wallet
- card payments
- commission handling
- driver payout
- refund flow
- paid ride boosts
- paid subscriptions
- ad monetization

Fuel-share settlement happens outside the app. The app may show an estimated/recommended fuel-share amount, but it must not collect, process, or settle money.

Do not position the product as Uber/Careem/Yango alternative in code, naming, UI copy, or data models. Use terms like:

- commuter
- car owner
- ride host
- ride request
- ride offer
- commute post
- route group
- seat request
- booking / reservation

Avoid terms like:

- taxi
- captain
- fare collection
- trip payment
- driver earning
- passenger fare paid

---

## 3. Technical Stack

Use the following base stack unless explicitly instructed otherwise by the human owner.

### Cross-platform app

- Kotlin Multiplatform
- Compose Multiplatform shared UI
- Android + iOS targets
- Clean Architecture
- MVI / unidirectional state flow
- Koin for dependency injection
- Kotlin Coroutines + Flow / StateFlow
- Kotlinx Serialization
- Kotlinx DateTime
- Ktor Client
- Room KMP for local database
- DataStore KMP for preferences
- Coil 3 for image loading
- Kermit or Napier for logging
- Compose Multiplatform Navigation, unless the owner approves Decompose/Voyager

### Backend

- Supabase Auth
- Supabase Postgres
- PostGIS for geo/radius queries
- Supabase Storage for documents/images
- Supabase Realtime for chat and update notifications
- Supabase Edge Functions for server-authoritative state transitions
- Firebase Cloud Messaging only for push notifications
- Google Maps / Places / Routes for maps, place search, and route distance/ETA

### Important backend boundary

Firebase must not be used as the primary database. Do not add Firestore or Realtime Database unless the owner explicitly changes the backend strategy.

---

## 4. Architecture Rules

Use Clean Architecture with strict dependency direction.

Allowed dependency direction:

```text
presentation → domain ← data
```

The domain layer must not depend on Compose, Supabase, Room, Ktor, Firebase, Google Maps, Android, or iOS APIs.

The UI must not directly call:

- Supabase client
- Ktor client
- Room DAO
- DataStore
- Firebase
- Google Maps services
- location/geofence APIs

All access must go through use cases and repository interfaces.

### Required feature structure

Each feature must follow this shape where applicable:

```text
feature/<feature_name>/
  presentation/
    <Feature>Screen.kt
    <Feature>ViewModel.kt
    <Feature>UiState.kt
    <Feature>UiIntent.kt
    <Feature>UiEffect.kt
  domain/
    model/
    repository/
    usecase/
  data/
    remote/
    local/
    mapper/
    repository/
```

Do not put business logic in composables.

Do not put API DTOs directly into UI state.

Do not expose Room entities directly to UI.

Do not expose Supabase DTOs directly to domain.

Mapping boundaries are required:

```text
Remote DTO ↔ Domain Model ↔ Local Entity ↔ UI Model
```

---

## 5. KMP Source-Set Rules

### commonMain

Common/shared code only:

- domain models
- use cases
- repository interfaces
- repository implementations if fully platform-neutral
- DTOs
- local entities/DAOs if Room KMP supports them in common code
- MVI state holders/ViewModels where possible
- shared Compose UI
- validation
- sync engine logic
- offline-first repository logic

### androidMain

Android-specific implementations only:

- FusedLocationProvider
- Android geofencing
- Firebase Messaging token retrieval
- Google Maps Android implementation
- Places SDK Android implementation
- Android Credential Manager / Google Sign-In bridge
- Android camera/file picker bridge
- Android notification permission bridge

### iosMain

iOS-specific implementations only:

- CoreLocation
- iOS geofencing/location monitoring
- APNs/FCM token bridge
- MapKit or Google Maps iOS bridge
- Apple Sign-In bridge
- iOS document/camera picker bridge
- Keychain bridge

Use `expect/actual` for platform-specific services.

Required platform service interfaces:

```kotlin
expect class LocationService {
    suspend fun getCurrentLocation(): GeoPoint
}

expect class NotificationService {
    suspend fun getPushToken(): String?
}

expect class PlatformAuthService {
    suspend fun signInWithGoogle(): PlatformAuthToken
    suspend fun signInWithApple(): PlatformAuthToken?
}

expect class FilePickerService {
    suspend fun pickImage(): PlatformFile?
    suspend fun pickDocument(): PlatformFile?
}

expect class GeofenceService {
    suspend fun registerGeofence(request: GeofenceRequest)
    suspend fun clearGeofence(id: String)
    suspend fun clearAllGeofences()
}
```

---

## 6. Offline-First Rules

The app must be offline-first from the beginning.

### Source of truth

Room KMP local database is the UI source of truth.

UI should observe local database flows. Remote responses should update local storage. UI should not render directly from remote responses except for short-lived actions such as auth status or upload progress.

Correct flow:

```text
Remote sync → local DB update → DAO Flow emits → repository emits domain → ViewModel updates UiState → UI renders
```

Incorrect flow:

```text
Remote response → ViewModel → UI directly
```

### Writes

All user writes must follow local-first or optimistic patterns where safe.

For simple non-critical writes:

```text
User action
→ write local pending state
→ enqueue sync_outbox operation
→ background/foreground sync sends to remote
→ remote success updates local synced state
```

For critical server-authoritative writes, such as approving a seat request or decrementing available seats:

```text
User action
→ create local pending operation
→ call Supabase Edge Function / RPC
→ server validates transition
→ server returns authoritative state
→ update local DB
```

Never decrement available seats only on the client. Seat locking must be server-authoritative.

### Required sync metadata on mutable local entities

Every syncable entity must include fields equivalent to:

```kotlin
val localId: String
val remoteId: String?
val syncStatus: SyncStatus
val pendingAction: PendingAction?
val version: Long
val createdAt: Instant
val updatedAt: Instant
val lastSyncedAt: Instant?
val deletedAt: Instant?
```

Recommended enums:

```kotlin
enum class SyncStatus {
    SYNCED,
    PENDING_CREATE,
    PENDING_UPDATE,
    PENDING_DELETE,
    SYNC_FAILED,
    CONFLICT
}

enum class PendingAction {
    CREATE,
    UPDATE,
    DELETE,
    APPROVE_SEAT_REQUEST,
    REJECT_SEAT_REQUEST,
    SEND_MESSAGE,
    MARK_MESSAGE_READ,
    UPLOAD_DOCUMENT
}
```

### Outbox pattern

Create a `sync_outbox` table before implementing major features.

Minimum fields:

```text
id
operation_type
entity_type
entity_local_id
entity_remote_id
payload_json
idempotency_key
retry_count
last_error
status
created_at
updated_at
next_retry_at
```

All remote mutations that can survive app restart should go through the outbox, except auth/token operations.

### Conflict rules

Default conflict strategy:

1. Server wins when the local row is clean/synced.
2. Local pending changes must not be overwritten by remote refresh.
3. If both server and local changed after last sync, mark local row as `CONFLICT`.
4. For chat messages, use immutable append-only records; do not edit message body in early base.
5. For seat availability and booking status, server state is authoritative.
6. For profile draft fields, local draft can be retained separately until submitted.

### Realtime rules

Supabase Realtime should be treated as an invalidation/update signal, not the only data source.

When Realtime event arrives:

```text
Realtime event
→ fetch or apply remote delta
→ update local DB
→ UI updates from local DB
```

Do not make UI depend directly on Realtime listeners.

### Cache freshness

Each cached feed/matching result must have:

- route/filter key
- last fetched timestamp
- stale-after duration
- source location/radius/time filter

Default behavior:

- Show cached feed immediately.
- Mark stale data visually only if needed.
- Refresh in background if online.
- Do not block the feed on network unless there is no cache.

---

## 7. Database Domains

Create local/domain structures with future backend alignment in mind.

Core domains:

```text
profiles
user_verifications
vehicles
vehicle_documents
commute_posts
ride_offer_details
ride_request_details
route_groups
route_group_members
seat_requests
bookings
recurring_commutes
chat_rooms
chat_messages
reports
blocks
ratings
notifications
sync_outbox
sync_metadata
```

### Main post model

Use one generalized `CommutePost` concept with `postType`.

```kotlin
enum class CommutePostType {
    RIDE_REQUEST,
    RIDE_OFFER
}
```

Do not create two completely separate feed systems for passenger and driver posts.

Use shared common post fields:

- post id
- user id
- post type
- pickup title
- pickup lat/lng
- drop-off title
- drop-off lat/lng
- departure time from
- departure time to
- commute days
- visibility
- status
- created/updated timestamps

Use separate details for driver offer and passenger request.

Driver offer details:

- vehicle id
- total seats
- available seats
- fare/fuel-share suggestion
- pickup radius meters
- drop-off radius meters
- AC available
- smoking allowed
- gender preference, future-ready

Passenger request details:

- seats needed
- budget min/max, optional
- latest arrival time
- can walk to pickup point
- gender preference, future-ready

---

## 8. Domain State Machines

Do not model important states as random strings in domain.

Use explicit enums.

### VerificationStatus

```kotlin
enum class VerificationStatus {
    NOT_SUBMITTED,
    DRAFT,
    SUBMITTED,
    UNDER_REVIEW,
    APPROVED,
    REJECTED,
    EXPIRED
}
```

### SeatRequestStatus

```kotlin
enum class SeatRequestStatus {
    PENDING,
    APPROVED,
    REJECTED,
    CANCELLED,
    EXPIRED
}
```

### BookingStatus

```kotlin
enum class BookingStatus {
    RESERVED,
    CONFIRMED,
    STARTED,
    COMPLETED,
    CANCELLED_BY_PASSENGER,
    CANCELLED_BY_DRIVER,
    NO_SHOW,
    DISPUTED
}
```

### CommutePostStatus

```kotlin
enum class CommutePostStatus {
    DRAFT,
    ACTIVE,
    PAUSED,
    EXPIRED,
    DELETED
}
```

### UserRole

```kotlin
enum class UserRole {
    PASSENGER,
    CAR_OWNER
}
```

Avoid `DRIVER` in user-facing models unless the owner explicitly approves. Prefer `CAR_OWNER` or `RIDE_HOST`.

---

## 9. Supabase Boundary Rules

Create a single Supabase client provider in the data layer.

Do not instantiate Supabase clients inside features.

Required data sources:

```text
AuthRemoteDataSource
ProfileRemoteDataSource
CommutePostRemoteDataSource
MatchingRemoteDataSource
SeatRequestRemoteDataSource
BookingRemoteDataSource
ChatRemoteDataSource
VerificationRemoteDataSource
StorageRemoteDataSource
NotificationRemoteDataSource
```

Server-authoritative operations must be implemented via Supabase RPC or Edge Functions later:

- approve seat request
- reject seat request
- cancel booking
- create booking from approved request
- decrement available seats
- restore available seats after cancellation
- submit verification documents
- block/report user
- mark ride started/completed when geofence/PIN rules are added

Do not implement these as naive client-side table updates.

---

## 10. Location and Maps Rules

Do not use continuous background tracking in the base setup.

Initial base should support:

- place search abstraction
- current location abstraction
- pickup/drop-off coordinates
- radius matching support
- route distance/ETA abstraction

Geofencing should be architecture-ready but not aggressively implemented until the owner asks.

Feed matching uses stored coordinates and backend/PostGIS logic, not live device tracking.

Route distance/ETA uses Google Routes abstraction, not hardcoded distance math.

---

## 11. Security and Privacy Rules

Never commit secrets.

Do not hardcode:

- Supabase URL/key
- Google Maps key
- Firebase sender IDs
- API keys
- OAuth client IDs

Use local properties, Gradle build config, xcconfig, environment variables, or platform-specific secure configuration.

Never expose these fields publicly in UI:

- CNIC number
- full phone number
- full home address
- exact live location
- document images
- license document numbers

Use approximate pickup/drop-off labels publicly. Exact pickup coordination happens through chat or confirmed booking flows.

Phone numbers must remain hidden by default. In-app chat is the primary communication layer.

---

## 12. UI and MVI Rules

Each screen must have:

- UiState
- UiIntent
- UiEffect for one-time events
- ViewModel/StateHolder

ViewModel exposes immutable state only:

```kotlin
val uiState: StateFlow<FeatureUiState>
val effects: Flow<FeatureUiEffect>
fun onIntent(intent: FeatureUiIntent)
```

Do not expose mutable state to composables.

Do not launch repository calls directly from composables, except through lifecycle-aware initial intent dispatch.

Use design system components. Do not create random one-off colors, typography, or spacing inside feature screens.

Create base design system package:

```text
core/designsystem/
  theme/
  components/
  icons/
  spacing/
```

---

## 13. Dependency Setup Rules

Use a Gradle Version Catalog.

File:

```text
gradle/libs.versions.toml
```

Do not scatter version strings in build files.

Before adding dependencies:

1. Prefer official stable releases.
2. Prefer KMP-compatible libraries for shared code.
3. Keep Android-only libraries in `androidMain`.
4. Keep iOS native APIs behind `expect/actual` wrappers.
5. Do not add large libraries without a clear feature owner.
6. Do not add payment libraries.
7. Do not add Firebase database libraries.
8. Do not add experimental libraries unless there is no stable alternative and the owner approves.

Recommended dependency groups:

```text
compose
navigation
lifecycle-viewmodel
coroutines
serialization
datetime
ktor
supabase
room-kmp
sqlite-bundled
datastore-kmp
koin
coil3
kermit
firebase-messaging
google-maps
google-places
google-location
credential-manager
```

Use latest stable versions after checking official docs or Gradle metadata. If uncertain, ask the owner before pinning versions.

---

## 14. Initial Implementation Order

Do not jump into feature screens before base setup.

### Step 1 — Inspect project

After the owner creates the KMP project, inspect:

- Gradle structure
- source sets
- Kotlin version
- Compose Multiplatform plugin
- Android target config
- iOS target config
- package name
- app name

If package name or app name is missing/temporary, ask one question before hardcoding.

### Step 2 — Version catalog

Create/clean:

```text
gradle/libs.versions.toml
```

Move dependency and plugin versions there.

### Step 3 — Base dependencies

Add only foundation dependencies:

- Compose Multiplatform
- Navigation
- Lifecycle/ViewModel
- Coroutines
- Serialization
- DateTime
- Ktor
- Supabase modules
- Room KMP
- DataStore KMP
- Koin
- Coil
- Logging
- Android-specific location/maps/Firebase/Credential Manager
- iOS Ktor Darwin support

Do not add feature-specific dependencies yet.

### Step 4 — Package skeleton

Create skeleton only:

```text
core/
  common/
  network/
  database/
  datastore/
  location/
  notification/
  auth/
  designsystem/
  validation/

domain/
  model/
  repository/
  usecase/

data/
  remote/
  local/
  mapper/
  repository/

feature/
  auth/
  onboarding/
  home/
  feed/
  create_post/
  post_detail/
  matching/
  seat_request/
  booking/
  recurring_commute/
  chat/
  verification/
  vehicle/
  route_group/
  reports/
  ratings/
  settings/
```

### Step 5 — Base primitives

Create:

- `AppResult`
- `AppError`
- `DispatchersProvider`
- `NetworkMonitor` abstraction
- `GeoPoint`
- `DateTime` helpers
- `SyncStatus`
- `PendingAction`
- base pagination model
- base validation result

### Step 6 — Local database shell

Create Room KMP database shell and initial sync/outbox entities first.

Do not implement the full database in one huge uncontrolled step.

Start with:

- SyncOutboxEntity
- ProfileEntity
- CommutePostEntity
- RideOfferDetailsEntity
- RideRequestDetailsEntity
- ChatMessageEntity, if needed for base cache

### Step 7 — Repository contracts

Create domain repository interfaces before repository implementations:

- AuthRepository
- ProfileRepository
- CommutePostRepository
- MatchingRepository
- SeatRequestRepository
- BookingRepository
- ChatRepository
- VerificationRepository
- VehicleRepository
- RouteGroupRepository
- SyncRepository

### Step 8 — DI

Create Koin modules:

```text
coreModule
databaseModule
networkModule
platformModule
repositoryModule
useCaseModule
featureModule
```

Keep platform dependencies in platform modules.

### Step 9 — Navigation shell

Create basic routes only:

- Splash
- Auth
- Home
- CreatePost
- ChatList
- Profile
- VerificationCenter

Do not build final UI yet unless the owner asks.

---

## 15. Acceptance Criteria for Base Setup

The base setup is complete only when:

1. Android project builds successfully.
2. iOS target still compiles or the generated iOS framework builds.
3. All versions are centralized in `libs.versions.toml`.
4. Shared dependencies are in correct source sets.
5. Android-only dependencies are not leaked into commonMain.
6. Supabase client is created through one provider only.
7. Room KMP database shell exists.
8. DataStore abstraction exists.
9. Koin DI starts without circular dependencies.
10. UI state follows MVI shape.
11. No payment/wallet dependency exists.
12. No Firestore/Realtime Database dependency exists.
13. No API key or secret is committed.
14. Offline-first rules are documented in code comments or docs.
15. At least one simple test or compile-safe placeholder exists for core mapping/sync primitives.

---

## 16. Communication Rules for the Agent

Work in small steps.

Before making code changes, state:

- what files will be touched
- why the change is needed
- whether it is safe or potentially destructive

Ask only one question at a time when blocked.

Do not ask multiple broad questions at once.

If a decision is not blocking, proceed with the safest assumption and document it in `docs/decisions/`.

If changing architecture, dependencies, database design, or naming conventions, ask the owner first.

Do not generate large feature implementations without approval.

Do not create fake/demo business logic that will need deletion later.

---

## 17. Current First Goal

The current goal is only:

```text
Set up the KMP project base correctly.
Add aligned dependencies.
Create architecture package structure.
Create offline-first local DB foundation.
Create repository/domain contracts.
Do not implement full product features yet.
```

After this goal is complete, stop and wait for the next instruction.

---

## 18. Open Questions to Ask Only When Needed

Ask these one by one only if required:

1. What is the final app name?
2. What is the final package/bundle identifier?
3. What Android minSdk and targetSdk should be used?
4. Should the first backend environment be dev-only Supabase?
5. Should Google Maps be added now or only the abstraction first?
6. Should Room schema include all future entities now or only foundation entities first?

Default assumptions if not blocked:

- app name is temporary
- package name is temporary
- backend keys are not available yet
- create abstractions first, real integrations second
- prioritize buildable skeleton over incomplete feature code

---

## 19. Definition of Done for Any Future Feature

A feature is not done unless it includes:

- domain model
- repository contract
- use case
- local cache model if persistent
- remote DTO if backend-backed
- mapper
- MVI state/intent/effect
- loading/error/empty states
- offline behavior
- sync behavior if writeable
- basic tests where practical
- no direct platform/backend access from UI

