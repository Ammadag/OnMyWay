package org.onmyway.project.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.time.Instant
import org.onmyway.project.domain.model.CommutePostStatus
import org.onmyway.project.domain.model.CommutePostType
import org.onmyway.project.domain.model.PostVisibility
import org.onmyway.project.domain.model.SyncStatus

@Entity(tableName = "my_commute_posts", indices = [Index("status"), Index("syncStatus")])
data class MyCommutePostEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val postType: CommutePostType,
    val pickupTitle: String,
    val pickupLat: Double,
    val pickupLng: Double,
    val dropOffTitle: String,
    val dropOffLat: Double,
    val dropOffLng: Double,
    val departureFrom: LocalTime,
    val departureTo: LocalTime,
    val commuteDays: Set<DayOfWeek>,
    val timeZoneId: String,
    val note: String?,
    val visibility: PostVisibility,
    val status: CommutePostStatus,
    // sync
    val syncStatus: SyncStatus,
    val version: Long,
    val createdAt: Instant,
    val updatedAt: Instant,
    val lastSyncedAt: Instant?,
    val deletedAt: Instant?,
)
