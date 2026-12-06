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

## iOS: prepare now, switch on after buying the Apple Developer Program
Bundle id: `org.onmyway.project.OnMyWay`. The server (migration 12 + `send-push`) already supports iOS: FCM delivers to iPhones via APNs.

Can be done now (free):
1. Owner: Firebase console → Add app → iOS, bundle id above → download `GoogleService-Info.plist` → put it in `iosApp/iosApp/`
   (git-ignore it like google-services.json; add it to the Xcode target).
2. Owner: Xcode → File → Add Package Dependencies → `https://github.com/firebase/firebase-ios-sdk` → add **FirebaseMessaging** only.
3. Claude: Swift `AppDelegate` (via `@UIApplicationDelegateAdaptor`) wrapped in `#if canImport(FirebaseMessaging)` so the app still
   builds without the package: call `FirebaseApp.configure()` only when GoogleService-Info.plist is in the bundle; set
   `UNUserNotificationCenter` + `Messaging` delegates; ask permission after sign-in; `registerForRemoteNotifications()`
   (fails harmlessly without the entitlement); pass the FCM token and taps to Kotlin.
4. Claude: Kotlin `iosMain/core/push/IosPushBridge` (token holder + `onNewToken` → `PushRepository.registerToken`,
   `onNotificationTapped(userInfo)` → `NotificationRouter.open`, foreground presentation rules shared with Android);
   `IosPushTokenProvider` reads the bridge instead of returning null.

After buying the program (owner, ~15 min):
5. Xcode → target → Signing & Capabilities → **+ Push Notifications** and **+ Background Modes → Remote notifications**.
6. Apple Developer → Keys → **+** → enable **Apple Push Notifications service (APNs)** → download the `.p8` (once only), note Key ID + Team ID.
7. Firebase console → Project settings → Cloud Messaging → Apple app → **Upload APNs Authentication Key** (.p8, Key ID, Team ID).
8. Run on the iPhone → allow notifications → `device_push_tokens` shows an `ios` row → test from Android.

## Not finished
- **iOS**: `IosPushTokenProvider` returns null. Needs the paid Apple Developer Program (APNs key), the Firebase iOS SDK
  (Swift Package) and Push Notifications capability in Xcode.
- No in-app notifications list yet (the table supports it: `read_at`).
