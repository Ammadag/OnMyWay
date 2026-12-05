package org.onmyway.project.feature.chat.presentation

import org.onmyway.project.core.presentation.MviViewModel

class ChatThreadViewModel(val roomId: String) : MviViewModel<ChatThreadUiState, ChatThreadUiIntent, ChatThreadUiEffect>(ChatThreadUiState()) {

    override fun onIntent(intent: ChatThreadUiIntent) {
        when (intent) {
            ChatThreadUiIntent.BackClicked -> sendEffect(ChatThreadUiEffect.Back)
            ChatThreadUiIntent.ReportClicked -> sendEffect(ChatThreadUiEffect.OpenReport)
            ChatThreadUiIntent.RideContextClicked -> {
                currentState.header?.postId?.let { sendEffect(ChatThreadUiEffect.OpenPost(it)) }
            }
            is ChatThreadUiIntent.DraftChanged -> setState { copy(draft = intent.text) }
            is ChatThreadUiIntent.QuickReplyClicked -> setState { copy(draft = intent.text) }
            ChatThreadUiIntent.SendClicked -> {
                // TODO(feature-chat): enqueue via ChatRepository.sendMessage
                setState { copy(draft = "") }
            }
        }
    }
}
