package org.onmyway.project.data.sync

import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.onmyway.project.core.network.NetworkMonitor
import org.onmyway.project.data.local.dao.SyncOutboxDao
import org.onmyway.project.data.local.entity.SyncOutboxEntity

sealed interface ExecutionResult {
    data class Success(val serverVersion: Long) : ExecutionResult
    data class RetryableFailure(val message: String) : ExecutionResult
    data class PermanentFailure(val message: String) : ExecutionResult
    data object Conflict : ExecutionResult
}

interface RemoteOperationExecutor {
    val entityType: SyncEntityType
    fun extractGroupId(item: SyncOutboxEntity): String? = null
    suspend fun execute(item: SyncOutboxEntity): ExecutionResult
    suspend fun onResult(item: SyncOutboxEntity, result: ExecutionResult, stillHasPendingWork: Boolean)
}

class OutboxProcessor(
    private val dao: SyncOutboxDao,
    private val executors: List<RemoteOperationExecutor>,
    private val retryPolicy: RetryPolicy,
    private val networkMonitor: NetworkMonitor,
    private val clock: Clock,
) {
    /** One run at a time per process: the foreground coordinator and the background worker share this processor. */
    private val runLock = Mutex()

    suspend fun recoverAfterRestart() = runLock.withLock { dao.resetInFlight() }

    suspend fun retryAllRetryableNow(type: SyncEntityType) = runLock.withLock {
        dao.retryAllRetryableNow(type, clock.now())
    }

    suspend fun processDue(batchSize: Int = 20): Int = runLock.withLock { processDueLocked(batchSize) }

    private suspend fun processDueLocked(batchSize: Int): Int {
        if (!networkMonitor.isOnline.first()) return 0

        val now = clock.now()
        val dueItems = dao.due(now, batchSize)
        if (dueItems.isEmpty()) return 0

        var processedCount = 0
        val failedEntityIds = mutableSetOf<Pair<SyncEntityType, String>>()
        val failedGroupIds = mutableSetOf<Pair<SyncEntityType, String>>()

        for (item in dueItems) {
            val entityKey = Pair(item.entityType, item.entityId)
            val executor = executors.find { it.entityType == item.entityType }
            val groupId = executor?.extractGroupId(item)
            val groupKey = groupId?.let { Pair(item.entityType, it) }

            if (failedEntityIds.contains(entityKey) || (groupKey != null && failedGroupIds.contains(groupKey))) continue

            dao.update(item.copy(status = OutboxStatus.IN_FLIGHT, updatedAt = clock.now()))

            if (executor == null) {
                val failedItem = item.copy(
                    status = OutboxStatus.FAILED_PERMANENT,
                    lastError = "No executor for type ${item.entityType}",
                    updatedAt = clock.now(),
                )
                dao.update(failedItem)
                processedCount++
                continue
            }

            val result = executor.execute(item)
            val currentNow = clock.now()

            when (result) {
                is ExecutionResult.Success -> {
                    dao.delete(item.id)
                    val stillHasPending = dao.openCountFor(item.entityType, item.entityId) > 0
                    executor.onResult(item, result, stillHasPending)
                    processedCount++
                }
                is ExecutionResult.RetryableFailure -> {
                    val newAttempt = item.attemptCount + 1
                    if (newAttempt >= retryPolicy.maxAttempts) {
                        val permFailed = item.copy(
                            status = OutboxStatus.FAILED_PERMANENT,
                            attemptCount = newAttempt,
                            lastError = result.message,
                            updatedAt = currentNow,
                        )
                        dao.update(permFailed)
                        executor.onResult(item, ExecutionResult.PermanentFailure(result.message), true)
                    } else {
                        val delaySec = retryPolicy.nextDelaySeconds(newAttempt, item.entityType)
                        val retryable = item.copy(
                            status = OutboxStatus.FAILED_RETRYABLE,
                            attemptCount = newAttempt,
                            lastError = result.message,
                            updatedAt = currentNow,
                            nextAttemptAt = currentNow + delaySec.seconds,
                        )
                        dao.update(retryable)
                        executor.onResult(item, result, true)
                    }
                    failedEntityIds.add(entityKey)
                    groupKey?.let { failedGroupIds.add(it) }
                    processedCount++
                }
                is ExecutionResult.PermanentFailure -> {
                    val permFailed = item.copy(
                        status = OutboxStatus.FAILED_PERMANENT,
                        lastError = result.message,
                        updatedAt = currentNow,
                    )
                    dao.update(permFailed)
                    executor.onResult(item, result, true)
                    failedEntityIds.add(entityKey)
                    groupKey?.let { failedGroupIds.add(it) }
                    processedCount++
                }
                ExecutionResult.Conflict -> {
                    val conflictItem = item.copy(
                        status = OutboxStatus.FAILED_PERMANENT,
                        lastError = "Conflict",
                        updatedAt = currentNow,
                    )
                    dao.update(conflictItem)
                    executor.onResult(item, ExecutionResult.Conflict, true)
                    failedEntityIds.add(entityKey)
                    groupKey?.let { failedGroupIds.add(it) }
                    processedCount++
                }
            }
        }

        return processedCount
    }
}
