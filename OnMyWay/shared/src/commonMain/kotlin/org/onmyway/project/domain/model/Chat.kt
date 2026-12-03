package org.onmyway.project.domain.model

import kotlin.time.Instant

data class ChatRoom(
    val id: String,
    val otherUser: OwnerSummary,
    val lastMessagePreview: String?,
    val lastMessageAt: Instant?,
    val unreadCount: Int,
)

data class ChatMessage(
    val id: String,
    val roomId: String,
    val senderId: String,
    val body: String,
    val sentAt: Instant,
    val syncStatus: SyncStatus,
)
