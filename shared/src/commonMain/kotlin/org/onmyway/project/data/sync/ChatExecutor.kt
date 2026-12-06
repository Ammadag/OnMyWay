package org.onmyway.project.data.sync

import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Instant
import org.onmyway.project.data.local.dao.ChatDao
import org.onmyway.project.data.local.entity.SyncOutboxEntity
import org.onmyway.project.data.remote.ChatMessageDto
import org.onmyway.project.data.remote.ChatRemoteDataSource
import org.onmyway.project.domain.model.SyncStatus

class ChatExecutor(
    private val chatDao: ChatDao,
    private val remote: ChatRemoteDataSource,
) : RemoteOperationExecutor {

    override val entityType: SyncEntityType = SyncEntityType.CHAT_MESSAGE

    private val lastSentMessages = mutableMapOf<String, ChatMessageDto>()

    override fun extractGroupId(item: SyncOutboxEntity): String? {
        if (item.operation == OutboxOperation.SEND_CHAT_MESSAGE) {
            return runCatching { Json.parseToJsonElement(item.payloadJson).jsonObject["room_id"]?.jsonPrimitive?.content }.getOrNull()
        }
        return null
    }

    override suspend fun execute(item: SyncOutboxEntity): ExecutionResult {
        return try {
            when (item.operation) {
                OutboxOperation.SEND_CHAT_MESSAGE -> {
                    val msg = chatDao.getMessage(item.entityId)
                        ?: return ExecutionResult.Success(0L)
                    val sentDto = remote.send(msg.id, msg.roomId, msg.body)
                    lastSentMessages[item.id] = sentDto
                    ExecutionResult.Success(0L)
                }
                OutboxOperation.MARK_CHAT_READ -> {
                    val json = Json.parseToJsonElement(item.payloadJson).jsonObject
                    val readAtStr = json["read_at"]?.jsonPrimitive?.content
                    val readAt = readAtStr?.let { Instant.parse(it) } ?: Instant.fromEpochMilliseconds(0)
                    remote.markRead(item.entityId, readAt)
                    ExecutionResult.Success(0L)
                }
                else -> ExecutionResult.PermanentFailure("Unsupported chat operation: ${item.operation}")
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            mapException(e)
        }
    }

    override suspend fun onResult(
        item: SyncOutboxEntity,
        result: ExecutionResult,
        stillHasPendingWork: Boolean
    ) {
        val msgId = item.entityId
        if (item.operation == OutboxOperation.SEND_CHAT_MESSAGE) {
            when (result) {
                is ExecutionResult.Success -> {
                    val dto = lastSentMessages.remove(item.id)
                    val localMsg = chatDao.getMessage(msgId)
                    val serverTime = dto?.createdAt ?: Instant.fromEpochMilliseconds(0)
                    val localTime = localMsg?.sentAt

                    val finalTime = if (localTime != null && dto != null) {
                        val diffMs = (serverTime.toEpochMilliseconds() - localTime.toEpochMilliseconds()).let { if (it < 0) -it else it }
                        if (diffMs <= 120_000L) {
                            localTime
                        } else {
                            serverTime
                        }
                    } else {
                        serverTime
                    }

                    chatDao.markMessageSynced(msgId, finalTime)
                    if (dto != null) {
                        chatDao.updateRoomPreview(dto.roomId, dto.body, dto.senderId, finalTime)
                    }
                }
                is ExecutionResult.PermanentFailure -> {
                    if (result.message == BLOCKED_MARKER) {
                        chatDao.updateMessageStatus(msgId, SyncStatus.BLOCKED)
                    } else {
                        chatDao.updateMessageStatus(msgId, SyncStatus.FAILED)
                    }
                }
                ExecutionResult.Conflict -> {
                    chatDao.updateMessageStatus(msgId, SyncStatus.FAILED)
                }
                is ExecutionResult.RetryableFailure -> {
                    // Keep PENDING
                }
            }
        }
    }

    private fun mapException(e: Throwable): ExecutionResult = when (e) {
        is HttpRequestException -> ExecutionResult.RetryableFailure(e.message ?: "Network error")
        is RestException -> {
            val msg = e.message.orEmpty()
            when {
                e.statusCode == 409 -> ExecutionResult.Conflict
                // Server says the members blocked each other (or not a room member): sending again cannot help.
                e.statusCode == 403 -> ExecutionResult.PermanentFailure(BLOCKED_MARKER)
                e.statusCode == 401 || e.statusCode == 408 || e.statusCode == 429 ->
                    ExecutionResult.RetryableFailure(msg.ifBlank { "HTTP ${e.statusCode}" })
                e.statusCode in 400..499 -> ExecutionResult.PermanentFailure(msg.ifBlank { "HTTP ${e.statusCode}" })
                else -> ExecutionResult.RetryableFailure(msg.ifBlank { "HTTP ${e.statusCode}" })
            }
        }
        else -> ExecutionResult.RetryableFailure(e.message ?: e::class.simpleName.orEmpty())
    }
}

private const val BLOCKED_MARKER = "blocked"
