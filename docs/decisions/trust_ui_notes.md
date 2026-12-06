# Trust UI Milestone Notes

## What Was Built
1. **Verification Data Layer & Repository**:
   - Models: `VerificationKind`, `VerificationStatus`, `Verification`, `Vehicle`, `VehicleDraft`.
   - Data sources: `SupabaseVerificationRemoteDataSource` mapping `user_verifications` and `vehicles` tables and `verification-docs` storage bucket.
   - `VerificationRepositoryImpl` for uploading compressed images and submitting verification drafts or new entries.
   - Cross-platform image compression module: `compressForUpload` (downscaling to max 1600px, 80% JPEG) and native image picker bridge.

2. **Verification Centre (`VerificationCenterScreen`)**:
   - Full MVI presentation flow with status cards for Phone, CNIC, Driving Licence, and Car.
   - Bottom sheets for uploading multi-part documents: CNIC (3 slots: front, back, selfie), Driving Licence (front + optional back), and Car details + photo form.
   - Live status observation for Draft, Under review, Verified, Rejected (with rejection reasons), and Resubmit options.

3. **Profile Integration**:
   - `ProfileViewModel` updated to observe real verification statuses and reflect progress counts and status labels.

4. **Create Post - Default Request & Offer Gating**:
   - `CreatePostUiState` defaults to Request ("Need a ride").
   - Gating check: `canOffer = cnicVerified && licenceVerified && carVerified`.
   - `OfferGatingSheet`: Shows gating requirements checklist or "Under review" state when rider attempts to offer without approved vehicle & verifications.

5. **Phone Verification UI & Flow**:
   - Phone verification screen for Pakistani numbers (`+92 3XXXXXXXXX`).
   - OTP request & verification with 30s countdown timer and rate-limit error mapping.

## Fallbacks Used
- `ImagePicker` native bridge uses `ActivityResultContracts.PickVisualMedia` on Android and standard picker interface on iOS.


## Manual Checklist for Owner
1. **Verification Centre**: Open Profile → tap **Trust & verification** → verify rows for Phone, CNIC, Licence, Car show real status.
2. **CNIC Upload**: Tap CNIC → pick 3 photos → submit → status changes to "In review".
3. **Car Form**: Tap Car → fill details and upload car photo → submit → vehicle created and status set to "In review".
4. **Offer Gating**: Open Create Post → notice default is "Need a ride". Tap "I'm driving" → gating sheet appears if unverified.
5. **Phone Verification**: Tap Phone row in Verification Centre → enter number starting with 3 → receive/enter OTP code.

## Not finished (review, 6 Dec)
- **iOS:** `rememberImagePicker` is a stub (returns null) and `compressForUpload` passes bytes through, so iOS can't upload documents yet. Needs a PHPicker/FileKit picker and UIImage JPEG compression.
- **Android:** EXIF rotation is ignored when compressing; some camera photos will arrive sideways. The reviewer can rotate them; fix later.
- **Phone screen** is reachable from the Verification Centre, but the code can't be sent until the server-side phone provider is set up. The `AppConfig.requirePhone*` flags from the brief were not added.
- **Server (Claude):** editing a verified vehicle's registration must reset `is_verified` and reopen review; reviewer tools; document clean-up; phone linking.

## Review fixes (Claude, 6 Dec)
- Vehicle save sent `id` (null on insert = not-null error; on update = no column grant). The id is now only used as a filter.
- Resubmitting while already submitted/approved hit the unique constraint; it now returns a clear error. Vehicle verifications are matched by vehicle.
- Create post refreshes verifications so the gating sheet can show "under review".

## Review queue (Claude, 6 Dec)
- Migration 14: `reviewers` table (SQL editor only), `review_queue()`, `review_decide()`, reviewer read access to `verification-docs`, push on approve/reject (`type: verification` → opens Verification Centre).
- App: Profile shows **Review queue** only when `is_reviewer()` is true. Photos load via 10-minute signed links. Reject needs a reason; reviewers can't decide their own items.
- Tests: `supabase/tests/scenario_14.sql`, `ReviewQueueViewModelTest`.
