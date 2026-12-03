package org.onmyway.project.domain.model

import kotlin.time.Instant

enum class SeatRequestStatus { PENDING, APPROVED, REJECTED, CANCELLED, EXPIRED }

data class SeatRequest(
    val id: String,
    val postId: String,
    val requesterId: String,
    val seats: Int,
    val message: String?,
    val status: SeatRequestStatus,
    val createdAt: Instant,
)
