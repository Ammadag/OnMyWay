package org.onmyway.project.feature.post_detail.presentation

sealed interface PostDetailUiEffect {
    data object Back : PostDetailUiEffect
    data class OpenChat(val roomId: String) : PostDetailUiEffect
}
