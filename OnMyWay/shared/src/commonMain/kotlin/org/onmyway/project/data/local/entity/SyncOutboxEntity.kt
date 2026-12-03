package org.onmyway.project.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlin.time.Instant
import org.onmyway.project.data.sync.OutboxOperation
import org.onmyway.project.data.sync.OutboxStatus
import org.onmyway.project.data.sync.SyncEntityType

@Entity(
    tableName = "sync_outbox",
    indices = [Index(value = ["entityType", "entityId"]), Index(value = ["status", "nextAttemptAt"])],
)
data class SyncOutboxEntity(
    @PrimaryKey val id: String,
    val operation: OutboxOperation,
    val entityType: SyncEntityType,
    val entityId: String,
    val payloadJson: String,
    val status: OutboxStatus,
    val attemptCount: Int,
    val lastError: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
    val nextAttemptAt: Instant,
)
