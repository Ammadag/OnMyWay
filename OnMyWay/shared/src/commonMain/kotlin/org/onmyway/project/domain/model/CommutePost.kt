package org.onmyway.project.domain.model

import kotlinx.datetime.Instant
import org.onmyway.project.core.common.GeoPoint

data class CommutePost(
    val id: String,
    val userId: String,
    val postType: CommutePostType,
    val pickupTitle: String,
    val pickupLocation: GeoPoint,
    val dropOffTitle: String,
    val dropOffLocation: GeoPoint,
    val departureTimeFrom: Instant,
    val departureTimeTo: Instant,
    val commuteDays: List<Int>, // 1 for Monday, etc.
    val status: CommutePostStatus,
    val createdAt: Instant,
    val updatedAt: Instant,
    val details: CommutePostDetails
)

sealed interface CommutePostDetails {
    data class RideOffer(
        val vehicleId: String?,
        val totalSeats: Int,
        val availableSeats: Int,
        val fareSuggestion: Double?,
        val pickupRadiusMeters: Int,
        val dropOffRadiusMeters: Int,
        val acAvailable: Boolean,
        val smokingAllowed: Boolean
    ) : CommutePostDetails

    data class RideRequest(
        val seatsNeeded: Int,
        val budgetMin: Double?,
        val budgetMax: Double?,
        val latestArrivalTime: Instant,
        val canWalkToPickup: Boolean
    ) : CommutePostDetails
}
