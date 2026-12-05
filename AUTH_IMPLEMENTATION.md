# OnMyWay — Auth & Profile Implementation Plan

> **For the coding agent (Gemini in Android Studio).**
> Goal: a member can sign in with Google, lands on Today with their own name, stays signed in after
> restarting the app, sees their real profile, and can sign out.
> Backend contract: `supabase/README.md` (tables, functions, errors). Architecture rules: `AGENTS.md` §0.
> Same unattended rules as `UI_REDESIGN_IMPLEMENTATION.md` §0 apply here (no questions, fallbacks noted in
> `docs/decisions/auth_notes.md`, commit per phase on branch `feature/auth` from `develop`, explicit `git add` paths,
> never push/merge, never touch files outside `OnMyWay/OnMyWay/`, never create Gradle files elsewhere).

Paths are relative to `OnMyWay/OnMyWay/`. `<common>` = `shared/src/commonMain/kotlin/org/onmyway/project`,
`<android>` = `shared/src/androidMain/kotlin/org/onmyway/project`, `<ios>` = `shared/src/iosMain/kotlin/org/onmyway/project`.

### Verify commands
```bash
./gradlew :shared:compileCommonMainKotlinMetadata
./gradlew :androidApp:assembleDebug
./gradlew :shared:compileKotlinIosArm64
./gradlew :shared:testAndroidHostTest
```

---

## 0. Owner setup (ALREADY DONE by the owner before you start — do not attempt)

- Google Cloud: a **Web** OAuth client (its ID is `GOOGLE_WEB_CLIENT_ID`) and an **Android** OAuth client for package `org.onmyway.project` with the debug SHA-1.
- Supabase: Google provider enabled with the web client ID + secret; redirect URL `onmyway://login-callback` added.
- `local.properties` has `GOOGLE_WEB_CLIENT_ID=…`; `iosApp/Configuration/Secrets.xcconfig` has `GOOGLE_WEB_CLIENT_ID = …`.

If `GOOGLE_WEB_CLIENT_ID` is missing from `local.properties`, still implement everything (the value is read at build time and may be empty) and write that in the notes.

---

## Phase 1 — Config and Supabase client

### 1.1 `AppConfig`
`<common>/core/config/AppConfig.kt`:
```kotlin
data class AppConfig(
    val supabaseUrl: String,
    val supabaseAnonKey: String,
    val googleWebClientId: String,
    val appleSignInEnabled: Boolean = false, // Apple provider is not configured yet
)
```
- Android `androidApp/build.gradle.kts`: add `buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${localProps.getProperty("GOOGLE_WEB_CLIENT_ID", "")}\"")` next to the Supabase fields. Pass `googleWebClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID` in `OnMyWayApp`.
- `local.properties.example`: add an empty `GOOGLE_WEB_CLIENT_ID=` line.
- iOS: `Secrets.example.xcconfig` gains `GOOGLE_WEB_CLIENT_ID = your-web-client-id.apps.googleusercontent.com`; `Info.plist` gains key `GOOGLE_WEB_CLIENT_ID` = `$(GOOGLE_WEB_CLIENT_ID)`; `KoinIos.kt` becomes
  `fun initKoinIos(supabaseUrl: String, supabaseAnonKey: String, googleWebClientId: String) = initKoin(AppConfig(supabaseUrl, supabaseAnonKey, googleWebClientId))`;
  `iOSApp.swift` reads the third key the same way and calls `KoinIosKt.doInitKoinIos(supabaseUrl: url, supabaseAnonKey: key, googleWebClientId: google)`.

### 1.2 Dependency
`gradle/libs.versions.toml`: `supabase-compose-auth = { module = "io.github.jan-tennert.supabase:compose-auth" }` (version from the existing Supabase BOM). Add `implementation(libs.supabase.compose.auth)` to `commonMain`.
If Android classes such as `androidx.credentials.*` are reported missing at build time, add the credential libraries that `compose-auth`'s own POM lists, with the versions from that POM. Do not add anything else.

### 1.3 Supabase client — `<common>/core/network/SupabaseProvider.kt`
```kotlin
object SupabaseProvider {
    const val AUTH_SCHEME = "onmyway"
    const val AUTH_HOST = "login-callback"

    fun create(config: AppConfig): SupabaseClient = createSupabaseClient(
        supabaseUrl = config.supabaseUrl,
        supabaseKey = config.supabaseAnonKey,
    ) {
        install(Auth) {
            scheme = AUTH_SCHEME
            host = AUTH_HOST
            flowType = FlowType.PKCE
        }
        install(ComposeAuth) {
            googleNativeLogin(serverClientId = config.googleWebClientId)
            // appleNativeLogin() — added when the Apple provider is configured
        }
        install(Postgrest)
        install(Realtime)
        install(Storage)
        install(Functions)
    }
}
```
Update `NetworkModule` to call `SupabaseProvider.create(get())`.

### Verify → commit `auth: phase 1 — config and supabase client`

---

## Phase 2 — Deep links (needed for Google sign-in on iOS and any browser sign-in)

### 2.1 Android
- `AndroidManifest.xml`, on `MainActivity`: `android:launchMode="singleTask"` and a second intent filter:
```xml
<intent-filter>
    <action android:name="android.intent.action.VIEW" />
    <category android:name="android.intent.category.DEFAULT" />
    <category android:name="android.intent.category.BROWSABLE" />
    <data android:scheme="onmyway" android:host="login-callback" />
</intent-filter>
```
- `<android>/core/auth/AuthDeeplinkAndroid.kt`:
```kotlin
fun handleAuthDeeplink(intent: Intent) {
    KoinPlatform.getKoin().get<SupabaseClient>().handleDeeplinks(intent)
}
```
- `MainActivity`: call `handleAuthDeeplink(intent)` at the end of `onCreate`, and override `onNewIntent(intent: Intent)` → `super.onNewIntent(intent); setIntent(intent); handleAuthDeeplink(intent)`.

### 2.2 iOS
- `<ios>/core/auth/AuthDeeplinkIos.kt`:
```kotlin
fun handleAuthDeeplink(url: NSURL) {
    KoinPlatform.getKoin().get<SupabaseClient>().handleDeeplinks(url)
}
```
- `iOSApp.swift`: `WindowGroup { ContentView().onOpenURL { url in AuthDeeplinkIosKt.handleAuthDeeplink(url: url) } }`
- `Info.plist`: add
```xml
<key>CFBundleURLTypes</key>
<array>
  <dict>
    <key>CFBundleURLName</key><string>org.onmyway.project.auth</string>
    <key>CFBundleURLSchemes</key><array><string>onmyway</string></array>
  </dict>
</array>
```

### Verify → commit `auth: phase 2 — deep links`

---

## Phase 3 — Session (domain + data)

### 3.1 Domain contract change — `<common>/domain/repository/AuthRepository.kt`
Native sign-in has to be started from a screen (it needs the Activity / view controller), so the repository only exposes the session and sign-out:
```kotlin
interface AuthRepository {
    val session: Flow<SessionState>
    fun currentUserId(): String?
    suspend fun signOut(): AppResult<Unit>
}
```
Record this change in `docs/decisions/auth_notes.md` ("sign-in starts in `core/auth/SignInLauncher`, session is the single source of truth").

### 3.2 Error mapping — `<common>/core/network/SupabaseErrors.kt`
```kotlin
fun Throwable.toAppError(): AppError = when (this) {
    is HttpRequestException -> AppError.Offline            // io.github.jan.supabase.exceptions
    is RestException -> when (statusCode) {                 // message = server code, e.g. "version_conflict"
        401 -> AppError.Auth(error)
        403 -> AppError.AccessDenied
        404 -> AppError.NotFound
        409 -> AppError.Conflict(error)
        422 -> AppError.Validation(mapOf("server" to error))
        else -> AppError.Network(error, statusCode)
    }
    else -> AppError.Unknown(message ?: this::class.simpleName.orEmpty(), this)
}
```
(If property names differ in this supabase-kt version, use the equivalent ones; `RestException` carries the HTTP status and the server message.)

### 3.3 `AuthRepositoryImpl` — `<common>/data/repository/AuthRepositoryImpl.kt`
```kotlin
class AuthRepositoryImpl(
    private val supabase: SupabaseClient,
    private val localDataCleaner: LocalDataCleaner,
) : AuthRepository {
    override val session: Flow<SessionState> = supabase.auth.sessionStatus
        .map { status ->
            when (status) {
                is SessionStatus.Authenticated -> status.session.user?.id?.let { SessionState.SignedIn(it) } ?: SessionState.Unknown
                is SessionStatus.NotAuthenticated -> SessionState.SignedOut
                is SessionStatus.RefreshFailure -> // offline with a stored session: stay signed in
                    supabase.auth.currentUserOrNull()?.id?.let { SessionState.SignedIn(it) } ?: SessionState.Unknown
                SessionStatus.Initializing -> SessionState.Unknown
            }
        }
        .distinctUntilChanged()

    override fun currentUserId(): String? = supabase.auth.currentUserOrNull()?.id

    override suspend fun signOut(): AppResult<Unit> = try {
        supabase.auth.signOut()
        localDataCleaner.clearAll()
        AppResult.Success(Unit)
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }
}
```

### 3.4 `LocalDataCleaner` — `<common>/data/local/LocalDataCleaner.kt`
Add `@Query("DELETE FROM <table>") suspend fun deleteAll()` to each DAO (posts + both details tables, feed posts + feed queries, profiles, sync outbox) and a class that calls them all (details first, then posts, then the rest). Signing out must leave no previous member's data on the device.

### 3.5 Sign-in launcher — `<common>/core/auth/SignInLauncher.kt` (UI-side bridge, not in `feature/`)
```kotlin
sealed interface SignInOutcome {
    data object Success : SignInOutcome
    data object Cancelled : SignInOutcome
    data object Offline : SignInOutcome
    data class Failed(val message: String) : SignInOutcome
}

fun interface SignInLauncher { fun startGoogle() }

@Composable
fun rememberSignInLauncher(onOutcome: (SignInOutcome) -> Unit): SignInLauncher {
    val supabase = koinInject<SupabaseClient>()
    val google = supabase.composeAuth.rememberSignInWithGoogle(onResult = { onOutcome(it.toOutcome()) })
    return remember(google) { SignInLauncher { google.startFlow() } }
}

private fun NativeSignInResult.toOutcome(): SignInOutcome = when (this) {
    NativeSignInResult.Success -> SignInOutcome.Success
    NativeSignInResult.ClosedByUser -> SignInOutcome.Cancelled
    is NativeSignInResult.NetworkError -> SignInOutcome.Offline
    is NativeSignInResult.Error -> SignInOutcome.Failed(message)
}
```
On iOS this falls back to the browser OAuth flow; the session then arrives through the deep link (Phase 2), not through `onOutcome`.

### 3.6 Koin — `<common>/core/di/Modules.kt`
`repositoryModule`: `single { LocalDataCleaner(get(), …) }`, `single<AuthRepository> { AuthRepositoryImpl(get(), get()) }`, plus Phase 4 bindings. DAOs: add `single { get<AppDatabase>().profileDao() }` etc. in `databaseModule` (common part) if not already there.

### Verify → commit `auth: phase 3 — session`

---

## Phase 4 — Profile (remote → Room → domain)

### 4.1 Room version 2
`ProfileEntity` gains (keep existing fields):
```kotlin
@ColumnInfo(defaultValue = "0") val phoneVerified: Boolean,
@ColumnInfo(defaultValue = "0") val licenceVerified: Boolean,
val homeAreaTitle: String?,
```
`verificationStatus` keeps meaning **CNIC** status. `AppDatabase`: `version = 2`, `autoMigrations = [AutoMigration(from = 1, to = 2)]`. Commit the new `shared/schemas/.../2.json`.
**Fallback** if auto-migration fails 3 times: keep `version = 2`, remove `autoMigrations`, add `.fallbackToDestructiveMigration(dropAllTables = true)` to both platform builders (no user data exists yet), and note it.

### 4.2 Domain model — `Profile`
```kotlin
data class Profile(
    val id: String,
    val displayName: String,
    val bio: String?,
    val avatarUrl: String?,
    val homeAreaTitle: String?,
    val phoneVerified: Boolean,
    val cnicStatus: VerificationStatus,
    val licenceVerified: Boolean,
    val canOfferRides: Boolean, // has a verified vehicle
)
```
Update `ProfileMapper` and its test.

### 4.3 Remote — `<common>/data/remote/`
```kotlin
@Serializable data class ProfileDto(
    val id: String,
    @SerialName("display_name") val displayName: String,
    val bio: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("home_area_title") val homeAreaTitle: String? = null,
    @SerialName("phone_verified") val phoneVerified: Boolean = false,
    @SerialName("cnic_verified") val cnicVerified: Boolean = false,
    @SerialName("licence_verified") val licenceVerified: Boolean = false,
    @SerialName("has_verified_vehicle") val hasVerifiedVehicle: Boolean = false,
    val version: Long,
    @SerialName("updated_at") val updatedAt: Instant,
)
@Serializable data class VerificationDto(val kind: String, val status: String)

interface ProfileRemoteDataSource {
    suspend fun fetchProfile(userId: String): ProfileDto?
    suspend fun fetchMyVerifications(): List<VerificationDto>
}
class SupabaseProfileRemoteDataSource(private val supabase: SupabaseClient) : ProfileRemoteDataSource {
    override suspend fun fetchProfile(userId: String) =
        supabase.from("profiles").select { filter { eq("id", userId) } }.decodeSingleOrNull<ProfileDto>()
    override suspend fun fetchMyVerifications() =
        supabase.from("user_verifications").select(Columns.list("kind", "status")).decodeList<VerificationDto>()
}
```
`Instant` here is `kotlin.time.Instant`; if kotlinx-serialization has no serializer for it in this version, deserialize `updated_at` as `String` and parse with `Instant.parse`.

Mapper `ProfileDto.toEntity(verifications, now)`: CNIC status = `APPROVED` if `cnicVerified`, otherwise the `cnic` row's status mapped to `VerificationStatus` (snake → enum), otherwise `NOT_SUBMITTED`; `syncStatus = SYNCED`, `lastSyncedAt = now`.

### 4.4 `ProfileRepositoryImpl` — `<common>/data/repository/`
- `observeProfile(userId)` = `profileDao.observe(userId).map { it?.toDomain() }`.
- `refreshProfile(userId)`: fetch profile + verifications; `null` profile → `AppResult.Error(AppError.NotFound)`; if the local row exists with `syncStatus != SYNCED`, **do not overwrite it** (offline-first rule); else upsert. Exceptions → `toAppError()`.
- `updateMyProfile(...)`: `// TODO(feature-profile-edit): local write + outbox` → return `AppResult.Error(AppError.Unknown("Profile editing is not available yet"))`. No fake success.
- Koin: `single<ProfileRemoteDataSource> { SupabaseProfileRemoteDataSource(get()) }`, `single<ProfileRepository> { ProfileRepositoryImpl(get(), get(), get()) }` (DAO, remote, `Clock`).

### Verify → commit `auth: phase 4 — profile data`

---

## Phase 5 — Screens and navigation

ViewModels now take dependencies. Create them in each `Route` with
`val repo = koinInject<AuthRepository>()` (from `koin-compose`) and `viewModel { XViewModel(repo) }`. Do not add Koin ViewModel artifacts.

### 5.1 Splash
`SplashViewModel(authRepository)`: wait for **both** 600 ms and the first session value that is not `Unknown` (timeout 5 s → treat as `SignedOut`), then emit `NavigateToToday` or `NavigateToWelcome`. `AppNavHost`: Splash → Home (pop Splash) or → Auth (pop Splash).

### 5.2 Welcome
- State: `isSigningIn`, `errorMessage`, `showApple` (= `AppConfig.appleSignInEnabled`, read via `koinInject<AppConfig>()` in the route and passed to the ViewModel).
- `WelcomeRoute`: `val launcher = rememberSignInLauncher { vm.onIntent(WelcomeUiIntent.SignInFinished(it)) }`. Effect `StartGoogleSignIn` → `launcher.startGoogle()`.
- Intents: `GoogleClicked` → `isSigningIn = true`, effect `StartGoogleSignIn`. `SignInFinished(outcome)`: `Success` → keep `isSigningIn` (navigation comes from the session); `Cancelled` → `isSigningIn = false`; `Offline` → false + "You're offline. Check your connection and try again."; `Failed` → false + "Couldn't sign in with Google. Please try again." `ScreenResumed` → if still on this screen, `isSigningIn = false` (covers closing the iOS browser). Use `LifecycleResumeEffect` (lifecycle-runtime-compose) to send `ScreenResumed`.
- Error message: show in a `surface` card under the buttons, `body` text `danger`, dismiss with "OK" (`ErrorDismissed`).
- Apple button only when `showApple`.
- Remove the `onSignedIn` navigation from Welcome — see 5.3.

### 5.3 Session-driven navigation — `AppNavHost`
Add `AppSessionViewModel(authRepository)` exposing `session: StateFlow<SessionState>`. In `AppNavHost`, `LaunchedEffect(session)`:
- `SignedOut` and current destination is not `Splash`/`Auth` → `navigate(Route.Auth) { popUpTo(0) { inclusive = true } }`.
- `SignedIn` and current destination is `Auth` → `navigate(Route.Home) { popUpTo(Route.Auth) { inclusive = true } }`.
(`popUpTo(0)` fallback: `popUpTo(navController.graph.id) { inclusive = true }`.)

### 5.4 Today
`TodayViewModel(authRepository, profileRepository, clock)`: on init collect `session` → for `SignedIn(id)` collect `observeProfile(id)` and call `refreshProfile(id)` once. `greetingName` = first word of `displayName` (blank → "Good morning" fallback already exists). Everything else on Today stays as it is (empty states).

### 5.5 Profile
`ProfileViewModel(authRepository, profileRepository)`:
- Same session → profile observation + one refresh.
- `initials` = first letters of the first and last words of `displayName` (max 2, uppercase); `name` = `displayName` (blank → "Your profile"); `subtitle` = `homeAreaTitle ?: "OnMyWay member"`; `stats` = empty list (no ride stats yet — the screen already hides the row when empty).
- Steps: Phone = `phoneVerified` ? Done : Todo; CNIC = `cnicStatus` (`APPROVED` → Done, `SUBMITTED`/`UNDER_REVIEW` → InReview, else Todo); Licence = `licenceVerified`; Car = `canOfferRides`.
- `SignOutClicked` → `authRepository.signOut()`; on error show the message in a snackbar-style card; navigation happens through 5.3.
- Refresh failure (e.g. offline) keeps showing the cached profile; show nothing extra.

### 5.6 Konsist
Existing rules must keep passing. `feature/` must not import `io.github.jan.supabase` — that is why sign-in goes through `core/auth`.

### Verify → commit `auth: phase 5 — screens and navigation`

---

## Phase 6 — Tests and notes

Add `kotlinx-coroutines-test` (`org.jetbrains.kotlinx:kotlinx-coroutines-test`, `version.ref = "coroutines"`) to the catalog and `commonTest` if it is not already there. Use `Dispatchers.setMain(StandardTestDispatcher())` / `resetMain()` and `runTest`.

Tests (`commonTest`), with hand-written fakes (`FakeAuthRepository` with a `MutableStateFlow<SessionState>`, `FakeProfileDao`, `FakeProfileRemoteDataSource`):
1. `SplashViewModelTest`: SignedIn → `NavigateToToday`; SignedOut → `NavigateToWelcome`; stays Unknown → `NavigateToWelcome` after 5 s (virtual time).
2. `ProfileRepositoryImplTest`: refresh upserts a SYNCED entity with CNIC status mapped from verifications; refresh does **not** overwrite a local row whose `syncStatus` is `PENDING`; remote `null` → `NotFound`.
3. `ProfileMapperTest`: DTO → entity → domain round trip; CNIC status precedence (`cnicVerified` wins).
4. `WelcomeViewModelTest`: Google click sets `isSigningIn` and emits `StartGoogleSignIn`; `Cancelled` clears it; `Failed` sets the error message.

Write `docs/decisions/auth_notes.md`: the AuthRepository contract change, deep-link scheme, Room v2 (or the fallback), every TODO you added, and anything the owner must check manually (below).

### Verify → commit `auth: phase 6 — tests and notes`

---

## Manual check for the owner (write this list at the end of `auth_notes.md`)

1. Android: Welcome → **Continue with Google** → account picker → app opens **Today** with "Morning, <first name>".
2. Supabase → Table Editor → `profiles`: a row with your name exists.
3. Close the app completely, open it again → it goes straight to Today (session kept).
4. Profile tab → your name and initials; verification steps show "Add"; **Sign out** → back to Welcome.
5. iOS (real iPhone): Continue with Google opens the browser → after choosing the account it returns to the app on Today.

Common failures: Android "Couldn't sign in" right away → the Android OAuth client's SHA-1 or package name is wrong, or `GOOGLE_WEB_CLIENT_ID` is empty. iOS stays on Welcome after the browser → `onmyway://login-callback` is missing from Supabase Redirect URLs or the URL type is missing in Info.plist.

## Out of scope
Apple sign-in, phone OTP, profile editing, avatar upload, verification upload, posting/feed/seats/chat data layers, push notifications.
