# Architecture Revision Decisions (Dec 2026)

This document records key architecture decisions and their rationale for OnMyWay.

1. **Dependency direction is `presentation → domain ← data`**
   *Why:* Keeps domain completely pure and independent of data implementations, allowing data layer to implement domain repository interfaces.

2. **Cross-feature domain lives in top-level `domain/`**
   *Why:* Shared domain models and repository interfaces are easily reusable across multiple features without cyclic feature dependencies.

3. **One client-generated UUID per record is used both locally and on the server**
   *Why:* Simplifies sync identity, eliminating complex mapping between local and remote IDs.

4. **The UI watches local data with plain `Flow<T>`, and network refresh is separate**
   *Why:* Decouples local UI state observation from network loading lifecycle, making UI state management cleaner.

5. **Own posts (`my_commute_posts`) and other people's posts (`feed_posts`) are separate tables**
   *Why:* Own posts require full sync metadata and local edit tracking, whereas feed posts are read-only cached search results.

6. **A post and its offer/request details are one sync unit using foreign keys with CASCADE delete**
   *Why:* Post details lifecycle is bound to the parent post and carries no separate sync columns.

7. **Commute times are `LocalTime` + `Set<DayOfWeek>` + time-zone id, never `Instant`**
   *Why:* Commute schedules repeat weekly at specific local times regardless of daylight saving time or time zone changes.

8. **Money amounts are `Long` whole PKR, never `Double`**
   *Why:* Avoids floating point precision errors in currency calculations.

9. **Only offline-safe writes may be queued (posts, profile updates, chat messages)**
   *Why:* Critical server-authoritative state transitions (seat requests, bookings) must fail fast when offline to prevent state corruption.

10. **Platform services are plain interfaces in common code, bound in Koin platform modules**
    *Why:* Injectable interfaces are cleaner, more testable, and avoid rigid `expect class` bindings.

11. **"Car owner" is a capability, not a fixed user role**
    *Why:* Users can both request rides and offer rides depending on vehicle verification and daily context.

12. **Other people's posts expose approximate pickup/drop-off only**
    *Why:* Protects user privacy until a booking is confirmed by both host and passenger.

13. **Secrets come from `local.properties` (Android) and `Secrets.xcconfig` (iOS)**
    *Why:* Prevents committing sensitive API keys and credentials into version control.

14. **Google Routes calls go through a Supabase Edge Function**
    *Why:* Protects API keys and keeps server-side rate-limiting and route caching authoritative.

15. **Layer rules are enforced by Konsist architecture tests**
    *Why:* Automated build-time tests prevent accidental architectural regressions.
