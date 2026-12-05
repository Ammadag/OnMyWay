package org.onmyway.project.domain.model

import kotlin.time.Instant

enum class SeatRequestStatus { PENDING, APPROVED, REJECTED, CANCELLED, EXPIRED }

data class SeatRequest(
    val id: String,
    val postId: String,
    val seats: Int,
    val message: String?,
    val status: SeatRequestStatus,
    val isIncoming: Boolean,          // true = someone asked for a seat on MY post
    val otherMember: OwnerSummary,    // requester (incoming) or car owner (outgoing)
    val route: RouteSummary,
    val bookingId: String?,
    val roomId: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)
