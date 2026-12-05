package org.onmyway.project.feature.chat.presentation

import org.onmyway.project.core.presentation.MviViewModel

class ChatListViewModel : MviViewModel<ChatListUiState, ChatListUiIntent, ChatListUiEffect>(ChatListUiState()) {

    override fun onIntent(intent: ChatListUiIntent) {
        when (intent) {
            is ChatListUiIntent.RoomClicked -> sendEffect(ChatListUiEffect.OpenThread(intent.roomId))
        }
    }
}
