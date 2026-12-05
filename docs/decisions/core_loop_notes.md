# Core Loop Implementation Notes

## Architecture Overview
- **Data Architecture**: Presentation -> Domain <- Data. Domain depends only on `core.common`.
- **Offline-First Storage**: Local database upgraded to Room v4 (schema `4.json`) with entities for `SeatRequestEntity`, `BookingEntity`, `ChatRoomEntity`, `ChatMessageEntity`, `SyncOutboxEntity`, `MyCommutePostEntity`, `FeedPostEntity`, `ProfileEntity`, `AreaEntity`.
- **Online vs Queued Operations**:
  - **Online-Only**: Seat request creation, approval (`rpc/approve_seat_request`), rejection (`rpc/reject_seat_request`), cancellation (`rpc/cancel_seat_request`), booking cancellation (`rpc/cancel_booking`), room opening (`rpc/open_room_for_post`, `rpc/open_room_for_request`). Fails fast with `AppError.Offline` when offline.
  - **Sync Outbox Queued**: Chat message send (`send_chat_message`) and mark read (`mark_chat_read`) are queued via `SyncOutboxDao` and executed by `ChatExecutor` / `OutboxProcessor`.

## Core Features Implemented
1. **Find Commuters / Feed**: Matching RPC `rpc/find_commuters` with Haversine distance filtering (`GeoDistance.kt`).
2. **Find a Ride Screen**: Tab switching (Offers/Requests), Area pickers (From/To), day toggle filter, swap areas.
3. **Seat Request & Booking Flow**:
   - Request seat dialog with stepper & note on `PostDetailScreen`.
   - Incoming seat request section on `MyRidesScreen` with Approve / Decline / Message actions.
   - Outgoing seat requests and confirmed bookings sections on `MyRidesScreen` with Cancel & Message actions.
   - Today screen active ride selector (`TodayRideSelector`).
4. **Chat Threads & Realtime Sync**:
   - `ChatListScreen` & `ChatThreadScreen` with message bubbles, quick replies, system pills, and instant local draft append.
   - `RealtimeCoordinator` observing Supabase postgres change flow for `chat_messages`, `chat_room_members`, `seat_requests`, and `bookings` tables with 500ms debounce.
5. **Post Management & Location Pick**:
   - Route post editing (Edit Route mode in `CreatePostScreen` with post type locked).
   - "Use my location" button in `AreaPickerSheet` using platform location providers (`AndroidLocationProvider` via FusedLocationProviderClient and `IosLocationProvider` via CLLocationManager).
6. **Background Sync**:
   - `BackgroundSyncRunner` processing outbox and refreshing local cache.
   - Android `OmwBackgroundSyncWorker` periodic work request via WorkManager.

## Verification
- All 10 phases built, tested, and verified across all 4 target platforms/verification commands:
  - `./gradlew :shared:compileCommonMainKotlinMetadata`
  - `./gradlew :androidApp:assembleDebug`
  - `./gradlew :shared:compileKotlinIosArm64`
  - `./gradlew :shared:testAndroidHostTest` (53 tests passed)

## Manual Check for the Owner
- Test Supabase RPC deployment (`approve_seat_request`, `reject_seat_request`, `cancel_seat_request`, `cancel_booking`, `open_room_for_post`, `open_room_for_request`, `send_chat_message`, `mark_chat_read`).
- Test Realtime postgres publication enabled on tables (`chat_messages`, `chat_room_members`, `seat_requests`, `bookings`).
