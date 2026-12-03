# UI Redesign Implementation Notes

This document records the UI redesign implementation details, fallbacks, TODO tags, and known gaps for OnMyWay.

## Summary of What Was Built

1. **Design Tokens & Theme Foundation (Phase 1)**
   - Configured custom `OmwColors` (Ink #10131C, Lime #C6F432, Violet #2E2A6B, Surface, Background, etc.).
   - Implemented `OmwTypography` supporting Sora (bold/semibold) and Inter (bold/semibold/medium/regular) font families.
   - Configured `OmwShapes` (pill, cardL, card, cardS, button, small, darkHeader, sheetTop, speech bubbles).
   - Set up `Spacing` tokens (`xs`, `sm`, `md`, `lg`, `xl`, `screen`, `bottomBarClearance`).

2. **Presentation Base & Architecture (Phase 2)**
   - Created `MviViewModel<S, I, E>` base class for unidirectional MVI state flow.
   - Enforced architectural Konsist rules (preview package isolation and zero `Color(0x)` hex in feature components).

3. **Design System Components (Phase 3)**
   - Custom Vector Icons (`OmwIcons`): Home, Car, Chats, Person, Bell, Back, Close, Plus, Send, Shield, Check, Clock, IdCard, Lock, SignOut, Info, Chevron, Logo.
   - `OmwButton` (Primary, Accent, Secondary, OnDarkOutline, Soft styles, with 48dp/56dp heights).
   - `OmwPill` (`OfferPill`, `RequestPill`, Neutral/Lime/Violet/Ink/VioletSoft tones).
   - `OmwAvatar` & `AvatarStack`.
   - `DarkHeader` with status bar window insets.
   - `OmwCard` & `DarkCard`.
   - `RouteMapArt` (Canvas-based decorative route maps in Compact and Full modes).
   - `FloatingBottomBar` (4 top-level tabs: Today, Rides, Chats, You).
   - Component suite: `SectionHeader`, `PrivacyNote`, `InfoRow`, `StatTile`, `FieldCard`, `DayToggleRow`, `WeekStrip`, `Stepper`, `SeatMeter`, `VerificationProgress`, `VerificationRow`, `MessageBubble`, `MessageMeta`, `SystemPill`, `QuickReplyChip`, `ChatComposer`, `IconCircleButton`.

4. **Navigation Shell (Phase 4)**
   - Configured type-safe routes in `AppNavigation.kt`.
   - `AppNavHost` with persistent `FloatingBottomBar` on top-level tabs (Today, Rides, Chats, You).
   - Configured edge-to-edge transparent system bars on Android (`MainActivity.kt`).

5. **Screen Implementations & Previews (Phase 5)**
   - **Splash**: dark page with logo & wordmark, auto-navigating to Auth.
   - **Welcome / Auth**: Dark hero map with avatar chips, headline with electric-lime accent, Google/Apple sign-in buttons, privacy note.
   - **Today (Home)**: Dark header with greeting and notification badge; Today's Ride Hero card with Compact Route Map Art, driver details, avatar stack, and action buttons; "This week" strip; "More on your route" feed.
   - **Post Detail**: Full-width map art with pickup area circle; bottom sheet with trip info, 3 stat tiles, owner trust badges & features, info rows, and pinned bottom seat request action bar.
   - **Create Post**: Switchable Offer/Request hero tabs; route inputs with custom markers; "Leave between" / "Arrive by" fields; 7-day `DayToggleRow`; seat stepper; fuel share / budget field; inline validation state machine.
   - **My Rides**: Active offer summary with `SeatMeter` and rider count; incoming seat request cards with avatar, message quote, capacity warning, Decline/Approve actions.
   - **Chats List**: Header with privacy disclaimer; conversation rows with avatars, context line, message snippet, and unread pill.
   - **Chat Thread**: Dark header with shield report button & ride context strip; message list with `SystemPill`, `MessageBubble`, `MessageMeta`; quick reply chips; `ChatComposer`.
   - **Profile**: Profile avatar & trust stats; "Trust & verification" card with `VerificationProgress` and interactive `VerificationRow` items; Privacy & Sign-Out actions.
   - **Verification Center**: Re-styled screen with dark header and "Document upload is coming soon" privacy note.

---

## Fallbacks Taken

None. All font resources, Compose resource accessors, and design components compiled cleanly without needing fallbacks.

---

## TODO Tags

The following feature integration points are tagged in the codebase:
- `WelcomeViewModel.kt`:
  - `// TODO(feature-auth): invoke google sign in`
  - `// TODO(feature-auth): invoke apple sign in`
- `TodayViewModel.kt`:
  - `// TODO(feature-home): open notifications`
  - `// TODO(feature-home): notify driver via chat use case`
  - `// TODO(feature-home): find ride`
- `PostDetailViewModel.kt`:
  - `// TODO(feature-post-detail): load from MatchingRepository.getFeedPost(postId)`
  - `// TODO(feature-post-detail): open or create chat room for post owner`
  - `// TODO(feature-seat-request): server-authoritative seat request`
  - `// TODO(feature-seat-request): cancel seat request`
- `CreatePostScreen.kt`:
  - `// TODO(ui): per-screen status bar style`
- `CreatePostViewModel.kt`:
  - `// TODO(feature-create-post): map to CommutePostDraft and call CommutePostRepository.createPost`
- `MyRidesViewModel.kt`:
  - `// TODO(feature-seat-request): server-authoritative approve`
  - `// TODO(feature-seat-request): server-authoritative decline`
- `ChatThreadViewModel.kt`:
  - `// TODO(feature-chat): enqueue via ChatRepository.sendMessage`
- `ProfileViewModel.kt`:
  - `// TODO(feature-profile): privacy policy`
  - `// TODO(feature-auth): sign out via AuthRepository`

---

## Known Gaps

1. **Status Bar Icon Styling on Light Pages**: Status bar icons on `CreatePostScreen` remain white on light pages until per-screen status bar insets controller is added.
2. **Decorative Route Maps**: Map displays currently use `RouteMapArt` (Canvas vector drawing). Google Maps / MapKit interactive map overlays will replace this when location/maps integration is built.
3. **Light Mode Only**: Theme is light mode only for this release as specified in the redesign scope.
