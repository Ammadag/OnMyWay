package org.onmyway.project.feature.chat.presentation

import org.onmyway.project.core.designsystem.components.AvatarTone

data class ChatListUiState(
    val rooms: List<ChatRoomRowUi> = emptyList(),
    val isLoading: Boolean = true,
    val message: String? = null,
)

data class ChatRoomRowUi(
    val roomId: String,
    val initials: String,
    val tone: AvatarTone,
    val name: String,
    val contextLine: String,
    val lastMessage: String,
    val time: String,
    val unread: Int,
)
