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
