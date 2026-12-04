package org.onmyway.project.data.sync

import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import kotlinx.coroutines.CancellationException
import kotlin.time.Clock
import org.onmyway.project.data.local.dao.MyCommutePostDao
import org.onmyway.project.data.local.entity.SyncOutboxEntity
import org.onmyway.project.data.remote.CommutePostRemoteDataSource
import org.onmyway.project.data.remote.UpsertResult
import org.onmyway.project.data.remote.toPayloadJsonObject
import org.onmyway.project.domain.model.SyncStatus

class CommutePostExecutor(
    private val dao: MyCommutePostDao,
    private val remote: CommutePostRemoteDataSource,
    private val clock: Clock = Clock.System,
) : RemoteOperationExecutor {

    override val entityType: SyncEntityType = SyncEntityType.COMMUTE_POST

    private val lastUpsertResults = mutableMapOf<String, UpsertResult>()

    override suspend fun execute(item: SyncOutboxEntity): ExecutionResult {
        return try {
            when (item.operation) {
                OutboxOperation.CREATE -> {
                    val row = dao.getById(item.entityId)
                        ?: return ExecutionResult.Success(0L)
                    val payload = row.toPayloadJsonObject()
                    val res = remote.upsert(payload, expectedVersion = null)
                    lastUpsertResults[item.id] = res
                    ExecutionResult.Success(res.version)
                }
                OutboxOperation.UPDATE -> {
                    val row = dao.getById(item.entityId)
                        ?: return ExecutionResult.Success(0L)
                    val payload = row.toPayloadJsonObject()
                    val expectedVersion = row.post.version.takeIf { it > 0 }
                    val res = remote.upsert(payload, expectedVersion = expectedVersion)
                    lastUpsertResults[item.id] = res
                    ExecutionResult.Success(res.version)
                }
                OutboxOperation.DELETE -> {
                    remote.delete(item.entityId)
                    ExecutionResult.Success(0L)
                }
                else -> ExecutionResult.PermanentFailure("Unsupported operation: ${item.operation}")
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            mapException(e)
        }
    }

    override suspend fun onResult(
        item: SyncOutboxEntity,
        result: ExecutionResult,
        stillHasPendingWork: Boolean,
    ) {
        val now = clock.now()
        val postId = item.entityId

        when (result) {
            is ExecutionResult.Success -> {
                if (item.operation == OutboxOperation.DELETE) {
                    dao.hardDelete(postId)
                } else {
                    val upsertRes = lastUpsertResults.remove(item.id)
                    val version = upsertRes?.version ?: result.serverVersion
                    dao.updateVersion(postId, version)
                    upsertRes?.availableSeats?.let { seats ->
                        dao.updateAvailableSeats(postId, seats)
                    }
                    if (!stillHasPendingWork) {
                        dao.markSynced(postId, SyncStatus.SYNCED, now, version)
                    }
                }
            }
            ExecutionResult.Conflict -> {
                dao.updateSyncStatus(postId, SyncStatus.CONFLICT)
            }
            is ExecutionResult.PermanentFailure -> {
                dao.updateSyncStatus(postId, SyncStatus.FAILED)
            }
            is ExecutionResult.RetryableFailure -> {
                // Keep PENDING in local DB
            }
        }
    }

    private fun mapException(e: Throwable): ExecutionResult = when (e) {
        is HttpRequestException -> ExecutionResult.RetryableFailure(e.message ?: "Network error")
        is RestException -> {
            val msg = e.message.orEmpty()
            when {
                e.statusCode == 409 || msg.contains("version_conflict") -> ExecutionResult.Conflict
                // Expired session, timeout or rate limit: try again later instead of giving up.
                e.statusCode == 401 || e.statusCode == 408 || e.statusCode == 429 ->
                    ExecutionResult.RetryableFailure(msg.ifBlank { "HTTP ${e.statusCode}" })
                e.statusCode in 400..499 -> ExecutionResult.PermanentFailure(msg.ifBlank { "HTTP ${e.statusCode}" })
                else -> ExecutionResult.RetryableFailure(msg.ifBlank { "HTTP ${e.statusCode}" })
            }
        }
        else -> ExecutionResult.RetryableFailure(e.message ?: e::class.simpleName.orEmpty())
    }
}
