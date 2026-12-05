package org.onmyway.project.domain.repository

import kotlinx.coroutines.flow.Flow
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.domain.model.ChatMessage
import org.onmyway.project.domain.model.ChatRoom

interface ChatRepository {
    fun observeRooms(): Flow<List<ChatRoom>>
    fun observeMessages(roomId: String): Flow<List<ChatMessage>>
    suspend fun refreshRooms(): AppResult<Unit>
    suspend fun refreshMessages(roomId: String): AppResult<Unit>
    suspend fun sendMessage(roomId: String, body: String): AppResult<String>
    suspend fun markRead(roomId: String): AppResult<Unit>
}
