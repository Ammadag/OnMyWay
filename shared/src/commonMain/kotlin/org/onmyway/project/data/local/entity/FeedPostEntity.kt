package org.onmyway.project.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.time.Instant
import org.onmyway.project.domain.model.CommutePostStatus
import org.onmyway.project.domain.model.CommutePostType

@Entity(tableName = "feed_posts", primaryKeys = ["queryKey", "postId"], indices = [Index("postId")])
data class FeedPostEntity(
    val queryKey: String,
    val postId: String,
    val position: Int,
    val ownerId: String,
    val ownerDisplayName: String,
    val ownerAvatarUrl: String?,
    val ownerVerified: Boolean,
    val postType: CommutePostType,
    val approxPickupTitle: String,
    val approxPickupLat: Double,
    val approxPickupLng: Double,
    val approxDropOffTitle: String,
    val approxDropOffLat: Double,
    val approxDropOffLng: Double,
    val departureFrom: LocalTime,
    val departureTo: LocalTime,
    val commuteDays: Set<DayOfWeek>,
    val timeZoneId: String,
    val status: CommutePostStatus,
    val availableSeats: Int?,
    val fuelShareSuggestionPkr: Long?,
    val acAvailable: Boolean?,
    val smokingAllowed: Boolean?,
    val seatsNeeded: Int?,
    val budgetMinPkr: Long?,
    val budgetMaxPkr: Long?,
    val pickupDistanceMeters: Int?,
    val serverUpdatedAt: Instant,
    val note: String? = null,
    val totalSeats: Int? = null,
    val latestArrival: LocalTime? = null,
    val canWalkToPickup: Boolean? = null,
    val ownerRating: Double? = null,
    val ownerCompletedCommutes: Int? = null,
)
