package org.onmyway.project.data.sync

import kotlin.time.Clock
import kotlinx.serialization.json.Json
import org.onmyway.project.core.common.IdGenerator
import org.onmyway.project.data.local.dao.SyncOutboxDao
import org.onmyway.project.data.local.entity.SyncOutboxEntity

class OutboxWriter(
    private val dao: SyncOutboxDao,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val json: Json,
) {
    suspend fun enqueue(
        operation: OutboxOperation,
        entityType: SyncEntityType,
        entityId: String,
        payloadJson: String,
    ): CoalesceResult {
        val now = clock.now()
        val incoming = SyncOutboxEntity(
            id = ids.newId(),
            operation = operation,
            entityType = entityType,
            entityId = entityId,
            payloadJson = payloadJson,
            status = OutboxStatus.PENDING,
            attemptCount = 0,
            lastError = null,
            createdAt = now,
            updatedAt = now,
            nextAttemptAt = now,
        )

        val pendingList = dao.pendingFor(entityType, entityId)
        val existing = pendingList.lastOrNull()
        val result = OutboxCoalescer.coalesce(existing, incoming)

        when (result) {
            is CoalesceResult.Insert -> dao.insert(result.item)
            is CoalesceResult.Replace -> {
                dao.delete(result.existingId)
                dao.insert(result.item)
            }
            is CoalesceResult.DropBoth -> dao.delete(result.existingId)
        }

        return result
    }
}
