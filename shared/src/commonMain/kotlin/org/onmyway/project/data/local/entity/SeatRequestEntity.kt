package org.onmyway.project.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.time.Instant
import org.onmyway.project.domain.model.CommutePostType
import org.onmyway.project.domain.model.SeatRequestStatus

@Entity(tableName = "seat_requests", indices = [Index("postId"), Index("isIncoming")])
data class SeatRequestEntity(
    @PrimaryKey val id: String,
    val postId: String,
    val seats: Int,
    val message: String?,
    val status: SeatRequestStatus,
    val isIncoming: Boolean,
    val otherUserId: String,
    val otherDisplayName: String,
    val otherAvatarUrl: String?,
    val otherVerified: Boolean,
    @ColumnInfo(defaultValue = "0") val otherDeleted: Boolean = false,
    val postType: CommutePostType,
    val pickupTitle: String,
    val dropOffTitle: String,
    val departureFrom: LocalTime,
    val departureTo: LocalTime,
    val commuteDays: Set<DayOfWeek>,
    val bookingId: String?,
    val roomId: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)
