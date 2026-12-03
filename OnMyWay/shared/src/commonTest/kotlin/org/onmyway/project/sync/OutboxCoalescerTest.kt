package org.onmyway.project.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import org.onmyway.project.data.local.entity.SyncOutboxEntity
import org.onmyway.project.data.sync.CoalesceResult
import org.onmyway.project.data.sync.OutboxCoalescer
import org.onmyway.project.data.sync.OutboxOperation
import org.onmyway.project.data.sync.OutboxStatus
import org.onmyway.project.data.sync.SyncEntityType

class OutboxCoalescerTest {
    private val now = Instant.fromEpochMilliseconds(1000L)

    private fun createItem(id: String, op: OutboxOperation, payload: String = "{}") = SyncOutboxEntity(
        id = id,
        operation = op,
        entityType = SyncEntityType.COMMUTE_POST,
        entityId = "post1",
        payloadJson = payload,
        status = OutboxStatus.PENDING,
        attemptCount = 0,
        lastError = null,
        createdAt = now,
        updatedAt = now,
        nextAttemptAt = now,
    )

    @Test
    fun noExistingItemInsertsIncoming() {
        val incoming = createItem("i1", OutboxOperation.CREATE)
        val result = OutboxCoalescer.coalesce(null, incoming)
        assertTrue(result is CoalesceResult.Insert)
        assertEquals("i1", (result as CoalesceResult.Insert).item.id)
    }

    @Test
    fun createThenUpdateReplacesWithNewPayload() {
        val existing = createItem("i1", OutboxOperation.CREATE, "{\"v\":1}")
        val incoming = createItem("i2", OutboxOperation.UPDATE, "{\"v\":2}")
        val result = OutboxCoalescer.coalesce(existing, incoming)
        assertTrue(result is CoalesceResult.Replace)
        val replace = result as CoalesceResult.Replace
        assertEquals("i1", replace.existingId)
        assertEquals("{\"v\":2}", replace.item.payloadJson)
        assertEquals(OutboxOperation.CREATE, replace.item.operation)
    }

    @Test
    fun createThenDeleteDropsBoth() {
        val existing = createItem("i1", OutboxOperation.CREATE)
        val incoming = createItem("i2", OutboxOperation.DELETE)
        val result = OutboxCoalescer.coalesce(existing, incoming)
        assertTrue(result is CoalesceResult.DropBoth)
        assertEquals("i1", (result as CoalesceResult.DropBoth).existingId)
    }

    @Test
    fun updateThenUpdateReplaces() {
        val existing = createItem("i1", OutboxOperation.UPDATE, "{\"v\":1}")
        val incoming = createItem("i2", OutboxOperation.UPDATE, "{\"v\":2}")
        val result = OutboxCoalescer.coalesce(existing, incoming)
        assertTrue(result is CoalesceResult.Replace)
        assertEquals("i1", (result as CoalesceResult.Replace).existingId)
        assertEquals("i2", (result as CoalesceResult.Replace).item.id)
    }

    @Test
    fun updateThenDeleteReplacesWithDelete() {
        val existing = createItem("i1", OutboxOperation.UPDATE)
        val incoming = createItem("i2", OutboxOperation.DELETE)
        val result = OutboxCoalescer.coalesce(existing, incoming)
        assertTrue(result is CoalesceResult.Replace)
        assertEquals("i1", (result as CoalesceResult.Replace).existingId)
        assertEquals(OutboxOperation.DELETE, (result as CoalesceResult.Replace).item.operation)
    }

    @Test
    fun chatMessagesNeverCoalesce() {
        val existing = createItem("i1", OutboxOperation.SEND_CHAT_MESSAGE)
        val incoming = createItem("i2", OutboxOperation.SEND_CHAT_MESSAGE)
        val result = OutboxCoalescer.coalesce(existing, incoming)
        assertTrue(result is CoalesceResult.Insert)
    }
}
