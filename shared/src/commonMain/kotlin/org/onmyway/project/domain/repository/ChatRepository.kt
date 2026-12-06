package org.onmyway.project.domain.repository

import kotlinx.coroutines.flow.Flow
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.domain.model.ChatMessage
import org.onmyway.project.domain.model.ChatRoom

interface ChatRepository {
    fun observeRooms(): Flow<List<ChatRoom>>                // newest activity first
    fun observeRoom(roomId: String): Flow<ChatRoom?>
    fun observeMessages(roomId: String): Flow<List<ChatMessage>>   // oldest first
    fun observeUnreadTotal(): Flow<Int>
    suspend fun refreshRooms(): AppResult<Unit>
    suspend fun refreshMessages(roomId: String): AppResult<Unit>
    suspend fun loadOlder(roomId: String): AppResult<Boolean>
    suspend fun sendMessage(roomId: String, body: String): AppResult<String>   // queued; returns message id
    suspend fun retryMessage(messageId: String): AppResult<Unit>
    suspend fun markRead(roomId: String): AppResult<Unit>   // queued
    suspend fun openRoomForPost(postId: String): AppResult<String>        // online-only
    suspend fun openRoomForRequest(requestId: String): AppResult<String>  // online-only
}
