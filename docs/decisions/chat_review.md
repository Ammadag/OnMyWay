# Chat review (6 Dec 2026) — findings and plan

Status: Realtime works (Logcat tag `Realtime`: SUBSCRIBED, then `event: chat_messages Insert` / `chat_room_members Update`).
Earlier "nothing updates" was caused by DTO field-name mismatches (fixed: `ChatRoomDto` room_id, `SeatRequestDto`/`BookingDto` id + pickup/dropoff titles;
guarded by `ServerListDecodingTest`) and the thread not rendering without a cached room (fixed).
Polling backup added: open thread every 4 s, chat list every 10 s while visible — can be relaxed once Batch 1 is done.

## Batch 1 — reliability (Claude does directly)
1. Realtime chat debounce keeps only the last event's room: collect all room_ids seen in the debounce window and refresh each.
2. Stuck "Sending…": RetryPolicy waits 30 s → 1 h and reconnect does not retry. On network back online, make retryable outbox items due now
   (at least chat messages); use a short backoff for chat (e.g. 2 s, 5 s, 15 s, then 60 s).
3. Ordering: chat messages retried independently can overtake each other. In OutboxProcessor, after a chat send fails in a room,
   skip later chat messages of the same room in that run (key by room, not message id).
4. Unread badge flicker: refreshRooms overwrites local unreadCount=0 before mark_chat_read reaches the server. Keep local 0
   (and local myLastReadAt) when local myLastReadAt is newer than the server's, or while a MARK_CHAT_READ for that room is pending.
5. Blocked chat: 403 `blocked` → message FAILED forever with "tap to retry". Map to a clear state ("You can't message this member"),
   don't offer retry; Report/Block button is a TODO in AppNavHost (`onOpenReport = { /* TODO */ }`) — at least hide it until Batch 2.
6. False empty states: add `isLoading` to ChatList and ChatThread states; show a spinner until the first local emission + first refresh.
7. Notifications: don't show a chat push when that room is open in the foreground (track the open room id in a shared holder that
   OmwMessagingService checks); cancel the room's notification (tag = room_id) when the thread opens.
8. Scrolling: on open jump to the bottom without animation; on new items auto-scroll only if the user is already near the bottom.
11. Time format: follow the phone's 12/24-hour setting ("2:05 PM") in chat bubbles and the chat list.
Server prep for ticks: migration 13 — add `other_last_read_at` to `my_chat_rooms` (and test in supabase/tests/scenario_13.sql).

## Batch 2 — WhatsApp-style UX (Gemini brief, Claude reviews)
9 ✓ sent / ✓✓ read ticks (uses other_last_read_at) · 10 date separators (Today/Yesterday/3 Dec), bubbles show time only ·
12 "N unread messages" divider + "↓ new messages" button · 13 composer grows to ~5 lines, send disabled when blank ·
14 long-press copy · 15 load older messages (pagination before created_at) · 16 unread badge on Chats tab ·
17 bold unread rows, pull-to-refresh in chat list · 18 stacked chat notifications (InboxStyle / MessagingStyle) ·
19 typing indicator (optional, Realtime broadcast) · 20 quick replies only for confirmed rides · 21 header avatar tone + tap opens ride/profile ·
22 only failed bubbles clickable (no full-width ripple) · 23 keep offline-sent messages in position after sync · Report/Block sheet.
