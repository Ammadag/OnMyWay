package org.onmyway.project.feature.chat.presentation

sealed interface ChatListUiIntent {
    data class RoomClicked(val roomId: String) : ChatListUiIntent
    data object MessageShown : ChatListUiIntent
    /** Screen is visible: refresh rooms, last messages and unread counts (backup for Realtime). */
    data object Refresh : ChatListUiIntent
}
