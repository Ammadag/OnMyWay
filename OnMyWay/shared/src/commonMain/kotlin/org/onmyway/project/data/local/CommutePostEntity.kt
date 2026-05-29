package org.onmyway.project.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.datetime.Instant
import org.onmyway.project.core.database.PendingAction
import org.onmyway.project.core.database.SyncStatus

@Entity(tableName = "commute_posts")
data class CommutePostEntity(
    @PrimaryKey val localId: String,
    val remoteId: String?,
    val userId: String,
    val postType: String, // RIDE_REQUEST, RIDE_OFFER
    val pickupTitle: String,
    val pickupLat: Double,
    val pickupLng: Double,
    val dropOffTitle: String,
    val dropOffLat: Double,
    val dropOffLng: Double,
    val departureTimeFrom: Instant,
    val departureTimeTo: Instant,
    val commuteDays: String, // comma separated or bitmask
    val visibility: String,
    val status: String,
    
    // Sync Metadata
    val syncStatus: SyncStatus,
    val pendingAction: PendingAction?,
    val version: Long,
    val createdAt: Instant,
    val updatedAt: Instant,
    val lastSyncedAt: Instant?,
    val deletedAt: Instant?
)
