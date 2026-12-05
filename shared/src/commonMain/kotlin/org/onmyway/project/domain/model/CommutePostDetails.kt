package org.onmyway.project.domain.model

import kotlinx.datetime.LocalTime

sealed interface CommutePostDetails {
    data class Offer(
        val vehicleId: String?,
        val totalSeats: Int,
        val availableSeats: Int,
        val fuelShareSuggestionPkr: Long?,
        val pickupRadiusMeters: Int,
        val dropOffRadiusMeters: Int,
        val acAvailable: Boolean,
        val smokingAllowed: Boolean,
    ) : CommutePostDetails

    data class Request(
        val seatsNeeded: Int,
        val budgetMinPkr: Long?,
        val budgetMaxPkr: Long?,
        val latestArrival: LocalTime?,
        val canWalkToPickup: Boolean,
    ) : CommutePostDetails
}
