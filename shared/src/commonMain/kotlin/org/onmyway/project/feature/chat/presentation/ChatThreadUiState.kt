package org.onmyway.project.feature.chat.presentation

data class ChatThreadUiState(
    val header: ChatHeaderUi? = null,
    val items: List<ChatItemUi> = emptyList(),
    val draft: String = "",
    val isLoading: Boolean = true,
    val isLoadingOlder: Boolean = false,
    val hasMoreOlder: Boolean = true,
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
    val key: String
    data class DateSeparator(val label: String) : ChatItemUi {
        override val key = "sep-$label"
    }
    data class UnreadDivider(val count: Int) : ChatItemUi {
        override val key = "unread-$count"
    }
    data class System(val text: String) : ChatItemUi {
        override val key = "sys-$text"
    }
    data class Message(
        val id: String, 
        val text: String, 
        val mine: Boolean, 
        val time: String, 
        val tick: MessageTick,
        val clickable: Boolean
    ) : ChatItemUi {
        override val key = id
    }
}

enum class MessageTick {
    NONE, PENDING, FAILED, BLOCKED, SENT, READ
}
