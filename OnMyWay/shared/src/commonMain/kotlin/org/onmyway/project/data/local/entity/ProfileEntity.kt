package org.onmyway.project.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.time.Instant
import org.onmyway.project.domain.model.SyncStatus
import org.onmyway.project.domain.model.VerificationStatus

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val bio: String?,
    val avatarUrl: String?,
    val verificationStatus: VerificationStatus,
    val hasVerifiedVehicle: Boolean,
    val syncStatus: SyncStatus,
    val version: Long,
    val createdAt: Instant,
    val updatedAt: Instant,
    val lastSyncedAt: Instant?,
    val deletedAt: Instant?,
)
