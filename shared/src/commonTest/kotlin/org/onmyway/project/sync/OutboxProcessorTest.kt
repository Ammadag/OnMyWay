package org.onmyway.project.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.onmyway.project.core.network.NetworkMonitor
import org.onmyway.project.data.local.dao.SyncOutboxDao
import org.onmyway.project.data.local.entity.SyncOutboxEntity
import org.onmyway.project.data.sync.ExecutionResult
import org.onmyway.project.data.sync.OutboxOperation
import org.onmyway.project.data.sync.OutboxProcessor
import org.onmyway.project.data.sync.OutboxStatus
import org.onmyway.project.data.sync.RemoteOperationExecutor
import org.onmyway.project.data.sync.RetryPolicy
import org.onmyway.project.data.sync.SyncEntityType

private class FakeNetworkMonitor(var online: Boolean) : NetworkMonitor {
    override val isOnline: Flow<Boolean> get() = flowOf(online)
}

private class FakeClock(var nowTime: Instant) : Clock {
    override fun now(): Instant = nowTime
}

private class FakeSyncOutboxDao : SyncOutboxDao {
    val items = mutableListOf<SyncOutboxEntity>()

    override suspend fun insert(item: SyncOutboxEntity) { items.add(item) }
    override suspend fun update(item: SyncOutboxEntity) {
        val idx = items.indexOfFirst { it.id == item.id }
        if (idx >= 0) items[idx] = item
    }
    override suspend fun delete(id: String) { items.removeAll { it.id == id } }
    override suspend fun pendingFor(type: SyncEntityType, entityId: String): List<SyncOutboxEntity> {
        return items.filter { it.entityType == type && it.entityId == entityId && it.status == OutboxStatus.PENDING }
    }
    override suspend fun due(now: Instant, limit: Int): List<SyncOutboxEntity> {
        return items.filter { (it.status == OutboxStatus.PENDING || it.status == OutboxStatus.FAILED_RETRYABLE) && it.nextAttemptAt <= now }
            .take(limit)
    }
    override suspend fun resetInFlight() {
        items.forEachIndexed { i, item ->
            if (item.status == OutboxStatus.IN_FLIGHT) items[i] = item.copy(status = OutboxStatus.PENDING)
        }
    }
    override suspend fun openCountFor(type: SyncEntityType, entityId: String): Int {
        return items.count { it.entityType == type && it.entityId == entityId && it.status != OutboxStatus.FAILED_PERMANENT }
    }
    override fun observeOpenCount(): Flow<Int> = flowOf(items.count { it.status != OutboxStatus.FAILED_PERMANENT })
    override suspend fun retryFailed(entityId: String, now: Instant) {
        items.forEachIndexed { i, item ->
            if (item.entityId == entityId && item.status == OutboxStatus.FAILED_PERMANENT) {
                items[i] = item.copy(status = OutboxStatus.PENDING, attemptCount = 0, nextAttemptAt = now)
            }
        }
    }
    override suspend fun retryAllRetryableNow(type: SyncEntityType, now: Instant) {
        items.forEachIndexed { i, item ->
            if (item.entityType == type && item.status == OutboxStatus.FAILED_RETRYABLE) {
                items[i] = item.copy(nextAttemptAt = now)
            }
        }
    }
    override suspend fun deleteFailedFor(entityId: String) {
        items.removeAll { it.entityId == entityId && it.status == OutboxStatus.FAILED_PERMANENT }
    }
    override suspend fun deleteAll() { items.clear() }
}

private class FakeExecutor(
    override val entityType: SyncEntityType,
    val resultToReturn: ExecutionResult,
) : RemoteOperationExecutor {
    var executedCount = 0
    override suspend fun execute(item: SyncOutboxEntity): ExecutionResult {
        executedCount++
        return resultToReturn
    }
    override suspend fun onResult(item: SyncOutboxEntity, result: ExecutionResult, stillHasPendingWork: Boolean) {}
}

class OutboxProcessorTest {
    private val now = Instant.fromEpochMilliseconds(1000L)
    private val clock = FakeClock(now)

    @Test
    fun offlineDoesNothing() = runBlocking {
        val dao = FakeSyncOutboxDao()
        val net = FakeNetworkMonitor(online = false)
        val processor = OutboxProcessor(dao, emptyList(), RetryPolicy(), net, clock)

        val count = processor.processDue()
        assertEquals(0, count)
    }

    @Test
    fun successDeletesItem() = runBlocking {
        val dao = FakeSyncOutboxDao()
        val item = SyncOutboxEntity(
            id = "o1",
            operation = OutboxOperation.CREATE,
            entityType = SyncEntityType.COMMUTE_POST,
            entityId = "p1",
            payloadJson = "{}",
            status = OutboxStatus.PENDING,
            attemptCount = 0,
            lastError = null,
            createdAt = now,
            updatedAt = now,
            nextAttemptAt = now,
        )
        dao.insert(item)

        val executor = FakeExecutor(SyncEntityType.COMMUTE_POST, ExecutionResult.Success(1L))
        val net = FakeNetworkMonitor(online = true)
        val processor = OutboxProcessor(dao, listOf(executor), RetryPolicy(), net, clock)

        val count = processor.processDue()
        assertEquals(1, count)
        assertEquals(0, dao.items.size)
    }

    @Test
    fun retryableFailureSchedulesNextAttempt() = runBlocking {
        val dao = FakeSyncOutboxDao()
        val item = SyncOutboxEntity(
            id = "o1",
            operation = OutboxOperation.CREATE,
            entityType = SyncEntityType.COMMUTE_POST,
            entityId = "p1",
            payloadJson = "{}",
            status = OutboxStatus.PENDING,
            attemptCount = 0,
            lastError = null,
            createdAt = now,
            updatedAt = now,
            nextAttemptAt = now,
        )
        dao.insert(item)

        val executor = FakeExecutor(SyncEntityType.COMMUTE_POST, ExecutionResult.RetryableFailure("Network error"))
        val net = FakeNetworkMonitor(online = true)
        val processor = OutboxProcessor(dao, listOf(executor), RetryPolicy(), net, clock)

        val count = processor.processDue()
        assertEquals(1, count)
        assertEquals(1, dao.items.size)
        assertEquals(OutboxStatus.FAILED_RETRYABLE, dao.items[0].status)
        assertEquals(1, dao.items[0].attemptCount)
    }
}
