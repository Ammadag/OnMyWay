# Push notifications

## How it works
1. Database triggers (migration 12) write one `notifications` row per recipient: seat request, approved, declined,
   withdrawn, ride removed, booking cancelled, chat message. Never to the member who acted; never across a block.
2. A Supabase Database Webhook (INSERT on `notifications`, header `x-webhook-secret`) calls the Edge Function
   `send-push`, which sends through Firebase Cloud Messaging (HTTP v1) and deletes dead device tokens.
3. The app registers this phone's token after sign-in (`PushRegistrar` → `register_push_token`) and removes it on sign-out.
4. Tapping a notification opens Chat (type `chat`) or My rides (types `seat_request`, `booking`) via `NotificationRouter`.

## Decisions
- **No google-services Gradle plugin.** `androidApp/build.gradle.kts` reads `androidApp/google-services.json`
  (git-ignored) into BuildConfig and `OnMyWayApp` calls `FirebaseApp.initializeApp`. Avoids plugin/AGP 9 coupling;
  without the file the app runs with push off.
- **Notification permission** (Android 13+) is asked once, after the first sign-in, not on the welcome screen.
- **Chat notifications are grouped per room** (same tag), so a new message replaces the previous one.
- **Message text in pushes**: chat pushes contain the first 140 characters of the message (sent via Google/Apple).
  Sender appears by short name only.
- Secrets live only in Supabase: `FCM_SERVICE_ACCOUNT`, `PUSH_WEBHOOK_SECRET`. The Edge Function is deployed with JWT verification off.

## Not finished
- **iOS**: `IosPushTokenProvider` returns null. Needs the paid Apple Developer Program (APNs key), the Firebase iOS SDK
  (Swift Package) and Push Notifications capability in Xcode.
- No in-app notifications list yet (the table supports it: `read_at`).
