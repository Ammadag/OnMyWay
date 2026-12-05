package org.onmyway.project.domain.model

import kotlin.time.Instant

enum class BookingStatus {
    RESERVED,
    CONFIRMED,
    STARTED,
    COMPLETED,
    CANCELLED_BY_PASSENGER,
    CANCELLED_BY_HOST,
    NO_SHOW,
    DISPUTED,
}

data class Booking(
    val id: String,
    val seatRequestId: String,
    val postId: String,
    val seats: Int,
    val status: BookingStatus,
    val isHost: Boolean,
    val otherMember: OwnerSummary,
    val route: RouteSummary,
    val vehicleMakeModel: String?,
    val vehicleColor: String?,
    val roomId: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)
