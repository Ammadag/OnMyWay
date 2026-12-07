package org.onmyway.project.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant
import org.onmyway.project.data.local.entity.ChatMessageEntity
import org.onmyway.project.data.local.entity.ChatRoomEntity
import org.onmyway.project.domain.model.SyncStatus

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_rooms ORDER BY COALESCE(lastMessageAt, createdAt) DESC")
    fun observeRooms(): Flow<List<ChatRoomEntity>>

    @Query("SELECT * FROM chat_rooms WHERE id = :id")
    fun observeRoom(id: String): Flow<ChatRoomEntity?>

    @Query("SELECT * FROM chat_rooms")
    suspend fun getRooms(): List<ChatRoomEntity>

    @Query("SELECT COALESCE(SUM(unreadCount), 0) FROM chat_rooms")
    fun observeUnreadTotal(): Flow<Int>

    @Upsert
    suspend fun upsertRooms(rooms: List<ChatRoomEntity>)

    @Query("DELETE FROM chat_rooms WHERE id NOT IN (:ids)")
    suspend fun deleteRoomsNotIn(ids: List<String>)

    @Query("DELETE FROM chat_rooms")
    suspend fun deleteAllRooms()

    @Query("DELETE FROM chat_messages WHERE roomId NOT IN (SELECT id FROM chat_rooms)")
    suspend fun deleteMessagesWithoutRoom()

    @Query("UPDATE chat_rooms SET lastMessageBody = :body, lastMessageSenderId = :senderId, lastMessageAt = :at WHERE id = :roomId")
    suspend fun updateRoomPreview(roomId: String, body: String, senderId: String, at: Instant)

    @Query("UPDATE chat_rooms SET unreadCount = 0, myLastReadAt = :at WHERE id = :roomId")
    suspend fun markRoomReadLocal(roomId: String, at: Instant)

    @Query("SELECT * FROM chat_messages WHERE roomId = :roomId ORDER BY sentAt ASC")
    fun observeMessages(roomId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE roomId = :roomId ORDER BY sentAt ASC LIMIT 1")
    suspend fun getOldestMessage(roomId: String): ChatMessageEntity?

    @Query("SELECT * FROM chat_messages WHERE id = :id")
    suspend fun getMessage(id: String): ChatMessageEntity?

    @Upsert
    suspend fun upsertMessages(list: List<ChatMessageEntity>)

    @Query("UPDATE chat_messages SET syncStatus = :status WHERE id = :id")
    suspend fun updateMessageStatus(id: String, status: SyncStatus)

    @Query("UPDATE chat_messages SET syncStatus = 'SYNCED', sentAt = :sentAt WHERE id = :id")
    suspend fun markMessageSynced(id: String, sentAt: Instant)

    @Query("DELETE FROM chat_messages")
    suspend fun deleteAllMessages()
}
