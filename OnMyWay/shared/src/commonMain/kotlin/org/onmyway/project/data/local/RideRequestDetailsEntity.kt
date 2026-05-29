package org.onmyway.project.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.datetime.Instant
import org.onmyway.project.core.database.PendingAction
import org.onmyway.project.core.database.SyncStatus

@Entity(tableName = "ride_request_details")
data class RideRequestDetailsEntity(
    @PrimaryKey val localId: String,
    val postLocalId: String,
    val seatsNeeded: Int,
    val budgetMin: Double?,
    val budgetMax: Double?,
    val latestArrivalTime: Instant,
    val canWalkToPickup: Boolean,
    
    // Sync Metadata
    val syncStatus: SyncStatus,
    val pendingAction: PendingAction?,
    val version: Long,
    val createdAt: Instant,
    val updatedAt: Instant,
    val lastSyncedAt: Instant?,
    val deletedAt: Instant?
)
