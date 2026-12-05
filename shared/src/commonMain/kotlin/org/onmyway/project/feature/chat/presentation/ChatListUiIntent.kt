package org.onmyway.project.feature.chat.presentation

sealed interface ChatListUiIntent {
    data class RoomClicked(val roomId: String) : ChatListUiIntent
    data object MessageShown : ChatListUiIntent
}
