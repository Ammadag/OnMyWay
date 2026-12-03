package org.onmyway.project.feature.chat.presentation.preview

import org.onmyway.project.core.designsystem.components.AvatarTone
import org.onmyway.project.feature.chat.presentation.ChatListUiState
import org.onmyway.project.feature.chat.presentation.ChatRoomRowUi

object ChatListPreviewData {
    val filled = ChatListUiState(
        rooms = listOf(
            ChatRoomRowUi(
                roomId = "room-hamza",
                initials = "HR",
                tone = AvatarTone.Lime,
                name = "Hamza R.",
                contextLine = "Weekdays · Jinnah Garden to Blue Area",
                lastMessage = "Fatima also rides with us from Phase 1. See you tomorrow.",
                time = "9:47 PM",
                unread = 1,
            ),
        ),
    )

    val empty = ChatListUiState()
}
