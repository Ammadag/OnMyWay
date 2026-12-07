package org.onmyway.project.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.time.Instant
import org.onmyway.project.domain.model.BookingStatus

@Entity(tableName = "bookings", indices = [Index("postId")])
data class BookingEntity(
    @PrimaryKey val id: String,
    val seatRequestId: String,
    val postId: String,
    val seats: Int,
    val status: BookingStatus,
    val isHost: Boolean,
    val otherUserId: String,
    val otherDisplayName: String,
    val otherAvatarUrl: String?,
    val otherVerified: Boolean,
    @ColumnInfo(defaultValue = "0") val otherDeleted: Boolean = false,
    val pickupTitle: String,
    val dropOffTitle: String,
    val departureFrom: LocalTime,
    val departureTo: LocalTime,
    val commuteDays: Set<DayOfWeek>,
    val timeZoneId: String,
    val vehicleMakeModel: String?,
    val vehicleColor: String?,
    val roomId: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)
