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
    val postId: String,
    val passengerId: String,
    val hostId: String,
    val seats: Int,
    val status: BookingStatus,
    val createdAt: Instant,
)
