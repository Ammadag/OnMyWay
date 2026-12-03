package org.onmyway.project.feature.chat.presentation

sealed interface ChatListUiEffect {
    data class OpenThread(val roomId: String) : ChatListUiEffect
}
