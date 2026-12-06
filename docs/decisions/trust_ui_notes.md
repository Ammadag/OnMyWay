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

## Not Finished
- Server-side automated review / edge functions for instant approval (handled by backend team).

## Manual Checklist for Owner
1. **Verification Centre**: Open Profile → tap **Trust & verification** → verify rows for Phone, CNIC, Licence, Car show real status.
2. **CNIC Upload**: Tap CNIC → pick 3 photos → submit → status changes to "In review".
3. **Car Form**: Tap Car → fill details and upload car photo → submit → vehicle created and status set to "In review".
4. **Offer Gating**: Open Create Post → notice default is "Need a ride". Tap "I'm driving" → gating sheet appears if unverified.
5. **Phone Verification**: Tap Phone row in Verification Centre → enter number starting with 3 → receive/enter OTP code.
