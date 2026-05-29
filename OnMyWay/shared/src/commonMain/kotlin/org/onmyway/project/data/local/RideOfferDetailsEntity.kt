package org.onmyway.project.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.datetime.Instant
import org.onmyway.project.core.database.PendingAction
import org.onmyway.project.core.database.SyncStatus

@Entity(tableName = "ride_offer_details")
data class RideOfferDetailsEntity(
    @PrimaryKey val localId: String,
    val postLocalId: String,
    val vehicleId: String?,
    val totalSeats: Int,
    val availableSeats: Int,
    val fareSuggestion: Double?,
    val pickupRadiusMeters: Int,
    val dropOffRadiusMeters: Int,
    val acAvailable: Boolean,
    val smokingAllowed: Boolean,
    
    // Sync Metadata
    val syncStatus: SyncStatus,
    val pendingAction: PendingAction?,
    val version: Long,
    val createdAt: Instant,
    val updatedAt: Instant,
    val lastSyncedAt: Instant?,
    val deletedAt: Instant?
)
