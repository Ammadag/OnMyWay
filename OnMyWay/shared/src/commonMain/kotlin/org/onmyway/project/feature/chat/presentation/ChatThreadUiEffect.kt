package org.onmyway.project.feature.chat.presentation

sealed interface ChatThreadUiEffect {
    data object Back : ChatThreadUiEffect
    data class OpenPost(val postId: String) : ChatThreadUiEffect
    data object OpenReport : ChatThreadUiEffect
}
