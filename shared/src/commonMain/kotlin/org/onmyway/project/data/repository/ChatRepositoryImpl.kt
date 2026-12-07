package org.onmyway.project.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.time.Clock
import org.onmyway.project.core.common.AppError
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.common.IdGenerator
import org.onmyway.project.core.network.NetworkMonitor
import org.onmyway.project.core.network.toAppError
import org.onmyway.project.data.local.dao.ChatDao
import org.onmyway.project.data.local.dao.SyncOutboxDao
import org.onmyway.project.data.local.entity.ChatMessageEntity
import org.onmyway.project.data.mapper.toDomain
import org.onmyway.project.data.mapper.toEntity
import org.onmyway.project.data.remote.ChatRemoteDataSource
import org.onmyway.project.data.sync.OutboxOperation
import org.onmyway.project.data.sync.OutboxWriter
import org.onmyway.project.data.sync.SyncEntityType
import org.onmyway.project.data.sync.SyncScheduler
import org.onmyway.project.domain.model.ChatMessage
import org.onmyway.project.domain.model.ChatRoom
import org.onmyway.project.domain.model.SyncStatus
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.ChatRepository

class ChatRepositoryImpl(
    private val chatDao: ChatDao,
    private val syncOutboxDao: SyncOutboxDao,
    private val remote: ChatRemoteDataSource,
    private val authRepository: AuthRepository,
    private val networkMonitor: NetworkMonitor,
    private val outboxWriter: OutboxWriter,
    private val syncScheduler: SyncScheduler,
    private val idGenerator: IdGenerator,
    private val clock: Clock = Clock.System,
) : ChatRepository {

    override fun observeRooms(): Flow<List<ChatRoom>> {
        val userId = authRepository.currentUserId()
        return chatDao.observeRooms().map { list -> list.map { it.toDomain(userId) } }
    }

    override fun observeRoom(roomId: String): Flow<ChatRoom?> {
        val userId = authRepository.currentUserId()
        return chatDao.observeRoom(roomId).map { it?.toDomain(userId) }
    }

    override fun observeMessages(roomId: String): Flow<List<ChatMessage>> =
        chatDao.observeMessages(roomId).map { list -> list.map { it.toDomain() } }

    override fun observeUnreadTotal(): Flow<Int> = chatDao.observeUnreadTotal()

    override suspend fun refreshRooms(): AppResult<Unit> = try {
        val dtos = remote.myRooms()
        val incomingEntities = dtos.map { it.toEntity() }
        if (incomingEntities.isNotEmpty()) {
            val localRooms = chatDao.getRooms().associateBy { it.id }
            val mergedEntities = incomingEntities.map { incoming ->
                val local = localRooms[incoming.id]
                val localRead = local?.myLastReadAt
                val incomingRead = incoming.myLastReadAt
                // If local read is newer, keep it and keep unreadCount = 0
                if (localRead != null && (incomingRead == null || localRead > incomingRead)) {
                    incoming.copy(myLastReadAt = localRead, unreadCount = 0)
                } else {
                    incoming
                }
            }
            chatDao.upsertRooms(mergedEntities)
            chatDao.deleteRoomsNotIn(mergedEntities.map { it.id })
        } else {
            chatDao.deleteAllRooms()
        }
        // Rooms deleted on the server (e.g. the other member deleted their account) take their messages along.
        chatDao.deleteMessagesWithoutRoom()
        AppResult.Success(Unit)
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    override suspend fun refreshMessages(roomId: String): AppResult<Unit> = try {
        val dtos = remote.latestMessages(roomId, limit = 50)
        val entities = dtos.map { it.toEntity() }
        if (entities.isNotEmpty()) {
            chatDao.upsertMessages(entities)
        }
        AppResult.Success(Unit)
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    override suspend fun loadOlder(roomId: String): AppResult<Boolean> = try {
        val oldestLocal = chatDao.getOldestMessage(roomId)
        if (oldestLocal == null) {
            AppResult.Success(false)
        } else {
            val dtos = remote.messagesBefore(roomId, before = oldestLocal.sentAt, limit = 50)
            val entities = dtos.map { it.toEntity() }
            if (entities.isNotEmpty()) {
                chatDao.upsertMessages(entities)
                AppResult.Success(true)
            } else {
                AppResult.Success(false)
            }
        }
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    override suspend fun sendMessage(roomId: String, body: String): AppResult<String> {
        val trimmed = body.trim()
        if (trimmed.isBlank() || trimmed.length > 2000) {
            return AppResult.Error(AppError.Validation(mapOf("body" to "Message is empty or too long")))
        }

        val me = authRepository.currentUserId() ?: return AppResult.Error(AppError.Auth("Not signed in"))
        val msgId = idGenerator.newId()
        val now = clock.now()

        val entity = ChatMessageEntity(
            id = msgId,
            roomId = roomId,
            senderId = me,
            body = trimmed,
            sentAt = now,
            syncStatus = SyncStatus.PENDING,
        )

        chatDao.upsertMessages(listOf(entity))
        chatDao.updateRoomPreview(roomId, trimmed, me, now)
        val payload = buildJsonObject { put("room_id", roomId) }.toString()
        outboxWriter.enqueue(OutboxOperation.SEND_CHAT_MESSAGE, SyncEntityType.CHAT_MESSAGE, msgId, payload)
        syncScheduler.requestImmediate()

        return AppResult.Success(msgId)
    }

    override suspend fun retryMessage(messageId: String): AppResult<Unit> {
        val now = clock.now()
        chatDao.updateMessageStatus(messageId, SyncStatus.PENDING)
        syncOutboxDao.retryFailed(messageId, now)
        syncScheduler.requestImmediate()
        return AppResult.Success(Unit)
    }

    override suspend fun markRead(roomId: String): AppResult<Unit> {
        val now = clock.now()
        chatDao.markRoomReadLocal(roomId, now)

        val payload = buildJsonObject {
            put("read_at", now.toString())
        }.toString()

        outboxWriter.enqueue(OutboxOperation.MARK_CHAT_READ, SyncEntityType.CHAT_MESSAGE, roomId, payload)
        syncScheduler.requestImmediate()
        return AppResult.Success(Unit)
    }

    override suspend fun openRoomForPost(postId: String): AppResult<String> = try {
        if (!networkMonitor.isOnline.first()) {
            AppResult.Error(AppError.Offline)
        } else {
            val roomId = remote.openRoomForPost(postId)
            refreshRooms()
            AppResult.Success(roomId)
        }
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    override suspend fun openRoomForRequest(requestId: String): AppResult<String> = try {
        if (!networkMonitor.isOnline.first()) {
            AppResult.Error(AppError.Offline)
        } else {
            val roomId = remote.openRoomForRequest(requestId)
            refreshRooms()
            AppResult.Success(roomId)
        }
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }
}
