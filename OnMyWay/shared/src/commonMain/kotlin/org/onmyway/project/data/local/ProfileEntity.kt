package org.onmyway.project.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.datetime.Instant
import org.onmyway.project.core.database.PendingAction
import org.onmyway.project.core.database.SyncStatus

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val localId: String,
    val remoteId: String?,
    val fullName: String,
    val bio: String?,
    val avatarUrl: String?,
    val phoneNumber: String?,
    val email: String,
    
    // Sync Metadata
    val syncStatus: SyncStatus,
    val pendingAction: PendingAction?,
    val version: Long,
    val createdAt: Instant,
    val updatedAt: Instant,
    val lastSyncedAt: Instant?,
    val deletedAt: Instant?
)
