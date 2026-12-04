package org.onmyway.project.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlin.time.Instant
import org.onmyway.project.data.local.entity.SyncOutboxEntity
import org.onmyway.project.data.sync.SyncEntityType

@Dao
interface SyncOutboxDao {
    @Insert
    suspend fun insert(item: SyncOutboxEntity)

    @Update
    suspend fun update(item: SyncOutboxEntity)

    @Query("DELETE FROM sync_outbox WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM sync_outbox WHERE entityType = :type AND entityId = :entityId AND status = 'PENDING' ORDER BY createdAt")
    suspend fun pendingFor(type: SyncEntityType, entityId: String): List<SyncOutboxEntity>

    @Query("SELECT * FROM sync_outbox WHERE status IN ('PENDING','FAILED_RETRYABLE') AND nextAttemptAt <= :now ORDER BY createdAt LIMIT :limit")
    suspend fun due(now: Instant, limit: Int): List<SyncOutboxEntity>

    @Query("UPDATE sync_outbox SET status = 'PENDING' WHERE status = 'IN_FLIGHT'")
    suspend fun resetInFlight()

    @Query("SELECT COUNT(*) FROM sync_outbox WHERE entityType = :type AND entityId = :entityId AND status != 'FAILED_PERMANENT'")
    suspend fun openCountFor(type: SyncEntityType, entityId: String): Int

    @Query("DELETE FROM sync_outbox")
    suspend fun deleteAll()
}
