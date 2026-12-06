package org.onmyway.project.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.time.Instant

@Entity(tableName = "chat_rooms")
data class ChatRoomEntity(
    @PrimaryKey val id: String,
    val postId: String?,
    val otherUserId: String,
    val otherDisplayName: String,
    val otherAvatarUrl: String?,
    val otherVerified: Boolean,
    val pickupTitle: String?,
    val dropOffTitle: String?,
    val lastMessageBody: String?,
    val lastMessageSenderId: String?,
    val lastMessageAt: Instant?,
    val myLastReadAt: Instant?,
    val otherLastReadAt: Instant?,
    val unreadCount: Int,
    val createdAt: Instant,
)
