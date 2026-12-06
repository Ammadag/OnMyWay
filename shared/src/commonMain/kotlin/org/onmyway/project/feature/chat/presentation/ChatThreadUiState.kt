package org.onmyway.project.feature.chat.presentation

data class ChatThreadUiState(
    val header: ChatHeaderUi? = null,
    val items: List<ChatItemUi> = emptyList(),
    val draft: String = "",
    val isLoading: Boolean = true,
    val quickReplies: List<String> = listOf("Running 5 min late", "At the pickup"),
    val message: String? = null,
)

data class ChatHeaderUi(
    val initials: String,
    val name: String,
    val roleLine: String,
    val rideTitle: String,
    val rideStatus: String,
    val postId: String?,
)

sealed interface ChatItemUi {
    data class System(val text: String) : ChatItemUi
    data class Message(val id: String, val text: String, val mine: Boolean, val meta: String) : ChatItemUi
}
