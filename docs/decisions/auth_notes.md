# Auth & Profile Implementation Notes

## Architectural Decisions & Contract Changes

1. **AuthRepository Contract Change**
   - Native sign-in flows start from UI screens via `core/auth/SignInLauncher` (needed to bridge Android Activity and iOS UIViewController).
   - `AuthRepository` only exposes `val session: Flow<SessionState>`, `fun currentUserId(): String?`, and `suspend fun signOut(): AppResult<Unit>`.
   - `session` status is the single source of truth for UI state and app navigation.

2. **Deep-Link Configuration**
   - Scheme: `onmyway://login-callback`
   - Android: Registered on `MainActivity` with `android:launchMode="singleTask"` and intent filter for `onmyway://login-callback`. `onNewIntent` and `onCreate` delegate to `AuthDeeplinkAndroid.kt`.
   - iOS: Configured via `CFBundleURLTypes` in `Info.plist` and `onOpenURL` in `iOSApp.swift` delegating to `AuthDeeplinkIos.kt`.

3. **Room Database Schema v2**
   - Updated `ProfileEntity` with `@ColumnInfo(defaultValue = "0") val phoneVerified: Boolean`, `@ColumnInfo(defaultValue = "0") val licenceVerified: Boolean`, and `val homeAreaTitle: String?`.
   - `AppDatabase` version bumped from `1` to `2` with `AutoMigration(from = 1, to = 2)`.
   - Generated and committed `shared/schemas/org.onmyway.project.core.database.AppDatabase/2.json`.

4. **Offline-First & Local Data Cleanup**
   - `LocalDataCleaner` clears local tables upon sign-out (details first, then posts, queries, profiles, and sync outbox).
   - `ProfileRepositoryImpl.refreshProfile` fetches remote profile + verifications and updates local Room storage only if the local record is clean (`syncStatus == SYNCED`), preserving unsynced pending local changes.

## TODOs Added

- `ProfileRepositoryImpl.updateMyProfile`: `// TODO(feature-profile-edit): local write + outbox` (currently returns `AppError.Unknown("Profile editing is not available yet")`).
- `WelcomeViewModel`: Apple sign-in native integration placeholder (`showApple` flag read from `AppConfig.appleSignInEnabled`).
- `TodayViewModel`: Placeholders for notification center, arrival chat message trigger, and find ride.

## Manual Check List for Owner

1. **Android Google Sign-In Flow**: Open app on Welcome screen → tap **Continue with Google** → choose account → app navigates automatically to **Today** screen showing "Morning, <first name>".
2. **Supabase Persistence**: Check Supabase Dashboard → Table Editor → `profiles` table: a profile row for the signed-in user exists with `display_name` and `updated_at`.
3. **Session Persistence**: Force-close the app and re-launch → Splash screen resolves session and opens directly to **Today** screen without showing Welcome.
4. **Profile Tab & Sign-Out**: Open **You / Profile** tab → verify initials, display name, and verification step statuses → tap **Sign out** → local DB is cleared and app navigates back to **Welcome** screen.
5. **iOS Deep Link Flow**: On iOS device/simulator, tapping Continue with Google opens browser → complete Google OAuth → redirects back via `onmyway://login-callback` → app enters **Today** screen.
