package org.onmyway.project.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.datetime.Instant
import org.onmyway.project.core.database.PendingAction

@Entity(tableName = "sync_outbox")
data class SyncOutboxEntity(
    @PrimaryKey val id: String,
    val operationType: String,
    val entityType: String,
    val entityLocalId: String,
    val entityRemoteId: String?,
    val payloadJson: String?,
    val idempotencyKey: String,
    val retryCount: Int = 0,
    val lastError: String? = null,
    val status: String,
    val createdAt: Instant,
    val updatedAt: Instant,
    val nextRetryAt: Instant? = null
)
