# Gemini Brief: Chat UX (Batch 2)

This brief contains instructions for completing Batch 2 of the Chat UX improvements. This is intended to create a WhatsApp-style UX for the in-app chat.

## Instructions
- Work in small phases as outlined below.
- Create **one commit per phase**.
- Follow all rules in `AGENTS.md`, specifically Section 0-16.
- Write tests where applicable.
- Ensure the UI is built using Compose Multiplatform.

## Phases

### Phase 1: Chat Bubbles & Date Separators (Items 9, 10, 14, 22)
- **Date separators**: Insert date separators (e.g., "Today", "Yesterday", "3 Dec") in the chat thread.
- **Time formatting**: Chat bubbles should show time only.
- **Sent/Read ticks**: Use `other_last_read_at` (from `my_chat_rooms`) to determine if a sent message was read. Add ✓ (sent) and ✓✓ (read) indicators to the user's own messages.
- **Long-press copy**: Allow users to long-press a chat bubble to copy the message text to the clipboard.
- **Clickable failures only**: Only failed message bubbles should be clickable (to retry). Remove full-width ripples on successful message rows.

### Phase 2: Composer & Quick Replies (Items 13, 20)
- **Composer scaling**: The message composer input field should grow up to ~5 lines as the user types.
- **Disable send**: Disable the send button when the input is blank or only whitespace.
- **Quick replies**: Show quick reply chips only for confirmed rides.

### Phase 3: Unread States & Navigation (Items 12, 16, 17, 21)
- **"N unread messages" divider**: Show a divider in the thread indicating where new unread messages begin.
- **"↓ new messages" button**: Show a floating button to jump to new messages if scrolled up.
- **Unread badge on Chats tab**: Show a badge with the total unread count on the Chats tab in the bottom navigation.
- **Bold unread rows**: In the chat list, make the text bold for rooms with unread messages.
- **Pull-to-refresh**: Add pull-to-refresh to the chat list.
- **Header tap action**: Tapping the header avatar should open the associated ride or user profile.

### Phase 4: Pagination & Sync (Items 15, 23)
- **Load older messages**: Implement pagination to load older messages when scrolling up (paginate before `created_at`).
- **Offline message ordering**: Keep offline-sent messages in their relative position after sync.

### Phase 5: Notifications, Typing Indicator, and Report/Block (Items 18, 19, Report/Block sheet)
- **Stacked notifications**: Use `InboxStyle` or `MessagingStyle` for stacked chat notifications on Android.
- **Typing indicator (Optional)**: Implement a typing indicator using Supabase Realtime broadcast.
- **Report/Block sheet**: Implement the Report/Block bottom sheet (currently a TODO).

## Contracts and Dependencies
- The `my_chat_rooms` table and DTOs already have `other_last_read_at` from migration 13.
- Ensure any UI updates observe the local Room database, avoiding direct dependence on Realtime events.

---

## Contracts (added by Claude — read before coding; these override anything vague above)

**Guard rules:** work only in this repo; never delete/move files you did not create; `git status --short` before each commit must show
no `D` lines for files you didn't create. Commit message format: `chat: batch 2 phase N — <summary>` (no code fences in messages).
After each phase run `./gradlew :androidApp:assembleDebug :shared:compileKotlinIosArm64 :shared:testAndroidHostTest`.
A phase is done only when its commit exists in `git log`.

**Read receipts data (Phase 1 needs this first)**
- `ChatRoomDto.otherLastReadAt` already exists. Add `otherLastReadAt: Instant?` to `ChatRoomEntity` (nullable) and to domain `ChatRoom`;
  map it in `ChatMapper`. Room: `version = 5`, `AutoMigration(from = 4, to = 5)`, commit `shared/schemas/.../5.json`.
  In `ChatRepositoryImpl.refreshRooms` keep the server's `otherLastReadAt` (the local-read merge only touches `myLastReadAt`/`unreadCount`).
- Tick rule for my message: PENDING → clock icon "Sending…"; FAILED → "Not sent – tap to retry"; BLOCKED → "You can't message this member";
  SYNCED and `sentAt <= otherLastReadAt` → ✓✓ in `colors.lime` ("Read"); otherwise SYNCED → single ✓ ("Sent"). No "delivered" state.
- Realtime already delivers `chat_room_members Update` when the other person reads → `refreshRooms()` updates ticks.

**Thread list model**: build `ChatItemUi` as: `DateSeparator(label)` before the first message of each local day (Today / Yesterday / weekday
within 6 days / "3 Dec" / "3 Dec 2025" if another year), `UnreadDivider(count)` before the first incoming message newer than the
`myLastReadAt` captured when the screen opened (computed once on open, cleared when the user sends), then messages. Bubble meta = time only
(`formatChatTime` → use a time-only helper that respects `is24HourFormat()`). Use stable `key`s in `LazyColumn` (message id / "sep-<date>").

**Long-press copy**: `combinedClickable(onLongClick = …)` on the bubble only → copy via `LocalClipboardManager` → snackbar "Copied".
Only FAILED/BLOCKED bubbles get `onClick` (retry for FAILED). No row-wide clickable.

**Composer**: `BasicTextField` with `maxLines = 5`, height wraps content (min 52.dp); send button disabled + dimmed when `draft.isBlank()`.
Quick replies only when the header's `rideStatus == "Confirmed"`.

**"↓ new messages" button**: visible when the last item is not visible and a new incoming message arrived after the user scrolled up;
shows the count; tap → animate to bottom.

**Chats tab badge**: `ChatRepository.observeUnreadTotal()` → pass the count into `FloatingBottomBar` (badge dot with number on the Chats item,
"9+" above 9). Wire it in `AppNavHost` (inject `ChatRepository` there is fine).

**Chat list**: unread rows → name + last message in `bodyStrong`/`text` colour; pull-to-refresh with `PullToRefreshBox` → `ChatListUiIntent.Refresh`.

**Header tap**: tap the name/avatar → `RideContextClicked` when `postId != null` (opens post); avatar tone = Lime if the room's post is a ride offer
by the other member, else Violet (fall back to the current hash rule when unknown).

**Load older (Phase 4)**: `ChatRemoteDataSource.messagesBefore(roomId, before: Instant, limit = 50)` (same select + `lt("created_at", before)`),
`ChatRepository.loadOlder(roomId): AppResult<Boolean>` (false = nothing more). Trigger when the first item becomes visible; show a small spinner row;
keep scroll position (`LazyListState` index + offset) after prepend.

**Offline ordering (Phase 4)**: when `ChatExecutor` marks a message SYNCED, keep `sentAt` = the local time if the server time is within 2 minutes;
otherwise use server time. (Prevents jumps on normal sends.)

**Stacked notifications (Phase 5, Android)**: in `OmwMessagingService` for `type == chat` use `NotificationCompat.MessagingStyle` with a
`Person` = sender short name (the push title); keep the last 5 lines per room in memory (`ConcurrentHashMap<roomId, ArrayDeque<String>>`),
same tag = room id; clear that room's lines when the thread opens (`clearNotification`).

**Report / Block sheet (Phase 5)**: re-enable the 🛡 button. Bottom sheet with: "Report" (reasons = `unsafe_driving`, `harassment`, `no_show`, `fake_profile`, `payment_pressure`, `other`, shown as friendly labels;
optional details ≤ 1000 chars) → insert into `reports {reported_user_id, post_id?, chat_message_id?, reason, details}`; "Block" → confirm dialog
→ insert into `blocks {blocked_id}`; after blocking: snackbar, go back, refresh rooms. Both online-only (`AppError.Offline` when offline).
Put calls in a new `SafetyRepository` (domain interface + `SafetyRepositoryImpl` + remote data source), not in the ViewModel.

**Skip**: typing indicator (item 19) — not in this batch.
