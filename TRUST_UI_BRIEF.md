# Gemini Brief: Trust milestone — screens (verification centre, car, offer gating, phone screen)

> Do this **after** `BATCH_2_BRIEF.md` is fully committed. Background and decisions: `docs/decisions/trust_milestone.md`.
> Server work (phone linking, offer enforcement, reviewer tool, document clean-up) is **not** part of this brief — Claude does it.

## Rules
- Work only in this repo (`~/AndroidStudioProjects/OnMyWay`, it is the Gradle root). Never delete/move files you did not create,
  never run `git init`, never edit `local.properties`, `Secrets.xcconfig`, `google-services.json`, or anything in `supabase/`.
- One commit per phase: `trust: phase N — <summary>` (no code fences). Before each commit `git status --short` must show no `D`
  lines for files you didn't create. After each phase run
  `./gradlew :androidApp:assembleDebug :shared:compileKotlinIosArm64 :shared:testAndroidHostTest`.
  A phase is done only when its commit is in `git log`. If a phase can't pass after 3 honest attempts, note it in
  `docs/decisions/trust_ui_notes.md` under "Not finished", revert only that part, and continue.
- Architecture as in `AGENTS.md` §0 (presentation → domain ← data, MVI, Route/Screen split, previews in `presentation/preview`,
  no colour literals in `feature/`). Product words: car owner, ride offer, ride request. Never show a registration number or CNIC
  number to other members.

## Server contract (already deployed — read `supabase/README.md` §3)
- `vehicles` (own rows): insert `{make_model (2–60), color (2–30), registration_number (2–20), seats_total (1–8), ac_available}`;
  update those columns + `deleted_at`. `is_verified` is set by review only.
- `user_verifications` (own rows): `kind` ∈ `phone | cnic | licence | vehicle` (`vehicle_id` required only for `vehicle`),
  `status` ∈ `not_submitted | draft | submitted | under_review | approved | rejected | expired`, `document_paths text[]`,
  `rejection_reason`, `submitted_at`, `reviewed_at`. Members may insert with status `draft`/`submitted`, and update
  `document_paths` + `status` only while the row is `draft` or `rejected` (to `draft` or `submitted`). Unique per (user, kind, vehicle).
- Storage bucket `verification-docs` (private): upload to `<user id>/<kind>/<uuid>.jpg`; JPEG/PNG/PDF, **max 5 MB**; only the owner
  (and reviewers) can read. Approval sets `profiles.cnic_verified / licence_verified / has_verified_vehicle` (+ `vehicles.is_verified`).

## Phase 1 — Data layer
- Domain (`domain/model/Verification.kt`): `enum VerificationKind { PHONE, CNIC, LICENCE, VEHICLE }`, reuse/extend
  `VerificationStatus` for the 7 server values, `data class Verification(id, kind, vehicleId?, status, documentCount, rejectionReason?, submittedAt?, reviewedAt?)`,
  `data class Vehicle(id, makeModel, color, registrationNumber, seatsTotal, acAvailable, isVerified)`.
- `domain/repository/VerificationRepository`:
  ```kotlin
  val verifications: StateFlow<List<Verification>>     // in-memory cache, filled by refresh()
  val vehicles: StateFlow<List<Vehicle>>
  suspend fun refresh(): AppResult<Unit>
  suspend fun uploadDocument(kind: VerificationKind, image: ByteArray): AppResult<String>   // returns storage path
  suspend fun submit(kind: VerificationKind, documentPaths: List<String>, vehicleId: String? = null): AppResult<Unit>
  suspend fun saveVehicle(vehicle: VehicleDraft): AppResult<String>                        // insert or update, returns id
  ```
  Online-only (return `AppError.Offline` when offline). `submit` = insert a new row with status `submitted`, or if a row for that kind
  exists in `draft`/`rejected`, update its `document_paths` + `status = 'submitted'`; then `refresh()`.
  After `refresh()`, also call `ProfileRepository.refreshProfile(me)` so profile flags update.
- Data: DTOs in `data/remote` (`@SerialName` snake_case), `SupabaseVerificationRemoteDataSource` using `from("user_verifications")`,
  `from("vehicles")`, `storage.from("verification-docs").upload(path, bytes) { upsert = false }`. Koin bindings.
- Image picking + compression: add **FileKit** (`io.github.vinceglb`, KMP file/image picker for Compose — use the latest stable
  `filekit-dialogs-compose` from Maven Central, via the version catalog). Wrap it behind `core/media/ImagePicker.kt`:
  `@Composable fun rememberImagePicker(onPicked: (ByteArray?) -> Unit): () -> Unit`. Compress before upload to **max 1600 px on
  the long side, JPEG quality 80** via `expect fun compressForUpload(bytes: ByteArray): ByteArray` (Android: `BitmapFactory` +
  `Bitmap.compress`; iOS: `UIImage(data:)` → scale → `UIImageJPEGRepresentation`). Reject results > 5 MB with a clear message.
  **Fallback**: if FileKit doesn't build, write the picker as an `expect @Composable` with Android `PickVisualMedia` and an iOS
  version that shows "Photo upload from iPhone is coming soon", and note it.
- Tests: DTO decoding (sample rows), `submit` choosing insert vs update, `compressForUpload` keeps aspect ratio (Android host test).

## Phase 2 — Verification centre (`feature/verification/presentation/`, replace the placeholder screen)
MVI files + previews. Dark header "Verification" with subtitle "Car owners need all four to offer rides. Riders: CNIC is optional."
Rows (use `VerificationRow`): **Phone**, **CNIC**, **Driving licence**, **Car** — each with status text and pill:
Not started / Draft / Under review (submitted or under_review) / Verified / Rejected — "<reason>" / Expired.
- **CNIC** → step screen: "Front of CNIC", "Back of CNIC", "Selfie holding your CNIC" — three image slots (tap → picker, shows thumbnail,
  retake). Submit enabled when all three are set → upload each (progress), then `submit(CNIC, paths)`. Privacy note:
  "Only our review team sees these photos. They're deleted 30 days after review."
- **Driving licence** → one slot "Front of licence" (+ optional back) → `submit(LICENCE, paths)`.
- **Car** → form: make & model, colour, number plate (registration), seats (Stepper 1–8, default 4), AC toggle; then one slot
  "Photo of your car showing the number plate" → `saveVehicle` → upload → `submit(VEHICLE, paths, vehicleId)`. If a vehicle exists,
  prefill and allow editing (editing a verified car resets nothing on the client — the server handles it later).
- **Phone** row opens the phone screen from Phase 5.
- Rejected items show the reason and a "Submit again" button. Approved items are read-only.
- Errors via snackbar using `AppError.toUserMessage()`; offline → "You're offline…".

## Phase 3 — Profile wiring
`ProfileViewModel` reads profile flags + `VerificationRepository.verifications` so each step shows the real state
(Done / In review / Todo + rejected reason). "Add" on any step opens the verification centre. Refresh on resume.

## Phase 4 — Create post: "Need a ride" first + offer gating
- `CreatePostUiState.kind` default **Request** ("Need a ride") instead of Offer (editing keeps the post's type).
- `canOffer = cnicVerified && licenceVerified && hasVerifiedVehicle` (phone is added later by Claude when phone verification is live —
  read it from `AppConfig.requirePhoneForOffers`, default `false`).
- Tapping **"I'm driving / Offer a ride"** when `!canOffer` opens a `ModalBottomSheet`:
  title "Before you offer rides", text "For riders' safety we verify every car owner.", checklist rows
  ✓/✗ CNIC · Driving licence · Car (show "Under review" for submitted items), buttons **"Go to verification"** (navigate to the
  centre; on return re-check) and **"Not now"** (stay on "Need a ride"). If everything is submitted but not approved, the sheet says
  "Under review — usually within a day. You can post ride requests meanwhile." with only "OK".
- If `canOffer`, switch to the offer form as today.

## Phase 5 — Phone number screen (UI only; goes live when Claude finishes the server part)
- New route `PhoneVerify` (from the Phone row). Step 1: number field with fixed `+92` prefix, accepts `3XXXXXXXXX` (10 digits,
  starting 3) → `supabase.auth.updateUser { phone = "+92…" }` via a new `PhoneRepository.requestCode(e164)`. Step 2: 6-digit code
  field + "Resend in 0:30" countdown → `verifyPhoneOtp(type = OtpType.Phone.PHONE_CHANGE, phone, token)` via `PhoneRepository.verify(...)`.
  Success → refresh profile, show "Phone verified", back.
- Map errors: rate limit → "Too many attempts, try again in a minute"; invalid/expired code → "That code didn't work";
  provider not configured / other → "Phone verification isn't available yet."
- Onboarding gate (mandatory phone after first sign-in) is built but **off**: `AppConfig.requirePhoneAtSignIn = false`. When true,
  `AppNavHost` sends signed-in members without `phoneVerified` to `PhoneVerify` (no back button) before Home.

## Phase 6 — Tests and notes
ViewModel tests with fake repositories: verification centre states (each status), CNIC submit flow (3 uploads then submit), car form
validation, offer gating (sheet shown / not shown / under-review text), phone number validation (+92 3XXXXXXXXX), countdown.
Write `docs/decisions/trust_ui_notes.md`: what was built, fallbacks used, "Not finished", and a manual check list.
