package org.onmyway.project.domain.model

import kotlin.time.Instant

data class ChatRoom(
    val id: String,
    val postId: String?,
    val otherUser: OwnerSummary,
    val routeTitle: String?,          // "Jinnah Garden → Blue Area" or null
    val lastMessagePreview: String?,
    val lastMessageFromMe: Boolean,
    val lastMessageAt: Instant?,
    val myLastReadAt: Instant?,
    val otherLastReadAt: Instant?,
    val unreadCount: Int,
    val createdAt: Instant,
)

data class ChatMessage(
    val id: String,
    val roomId: String,
    val senderId: String,
    val body: String,
    val sentAt: Instant,
    val syncStatus: SyncStatus,
)
