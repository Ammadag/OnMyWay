package org.onmyway.project.data.local.entity

import androidx.room.ColumnInfo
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
    @ColumnInfo(defaultValue = "0") val phoneVerified: Boolean,
    val verificationStatus: VerificationStatus,
    @ColumnInfo(defaultValue = "0") val licenceVerified: Boolean,
    val homeAreaTitle: String?,
    val hasVerifiedVehicle: Boolean,
    val syncStatus: SyncStatus,
    val version: Long,
    val createdAt: Instant,
    val updatedAt: Instant,
    val lastSyncedAt: Instant?,
    val deletedAt: Instant?,
)
