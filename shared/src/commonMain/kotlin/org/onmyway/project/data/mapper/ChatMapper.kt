package org.onmyway.project.data.mapper

import org.onmyway.project.data.local.entity.ChatMessageEntity
import org.onmyway.project.data.local.entity.ChatRoomEntity
import org.onmyway.project.data.remote.ChatMessageDto
import org.onmyway.project.data.remote.ChatRoomDto
import org.onmyway.project.domain.model.ChatMessage
import org.onmyway.project.domain.model.ChatRoom
import org.onmyway.project.domain.model.OwnerSummary
import org.onmyway.project.domain.model.SyncStatus

fun ChatRoomDto.toEntity(): ChatRoomEntity = ChatRoomEntity(
    id = id,
    postId = postId,
    otherUserId = otherUserId,
    otherDisplayName = otherDisplayName,
    otherAvatarUrl = otherAvatarUrl,
    otherVerified = otherVerified,
    pickupTitle = pickupTitle,
    dropOffTitle = dropOffTitle,
    lastMessageBody = lastMessageBody,
    lastMessageSenderId = lastMessageSenderId,
    lastMessageAt = lastMessageAt,
    myLastReadAt = myLastReadAt,
    otherLastReadAt = otherLastReadAt,
    unreadCount = unreadCount,
    createdAt = createdAt,
)

fun ChatRoomEntity.toDomain(currentUserId: String?): ChatRoom {
    val routeStr = if (pickupTitle != null && dropOffTitle != null) {
        "$pickupTitle → $dropOffTitle"
    } else null

    val lastFromMe = lastMessageSenderId != null && currentUserId != null && lastMessageSenderId == currentUserId

    return ChatRoom(
        id = id,
        postId = postId,
        otherUser = OwnerSummary(
            id = otherUserId,
            displayName = otherDisplayName,
            avatarUrl = otherAvatarUrl,
            verified = otherVerified,
        ),
        routeTitle = routeStr,
        lastMessagePreview = lastMessageBody,
        lastMessageFromMe = lastFromMe,
        lastMessageAt = lastMessageAt,
        myLastReadAt = myLastReadAt,
        otherLastReadAt = otherLastReadAt,
        unreadCount = unreadCount,
        createdAt = createdAt,
    )
}

fun ChatMessageDto.toEntity(): ChatMessageEntity = ChatMessageEntity(
    id = id,
    roomId = roomId,
    senderId = senderId,
    body = body,
    sentAt = createdAt,
    syncStatus = SyncStatus.SYNCED,
)

fun ChatMessageEntity.toDomain(): ChatMessage = ChatMessage(
    id = id,
    roomId = roomId,
    senderId = senderId,
    body = body,
    sentAt = sentAt,
    syncStatus = syncStatus,
)
