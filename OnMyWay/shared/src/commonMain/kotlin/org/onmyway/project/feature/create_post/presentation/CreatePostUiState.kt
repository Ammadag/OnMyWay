package org.onmyway.project.feature.create_post.presentation

import kotlinx.datetime.DayOfWeek

enum class PostKind { Offer, Request }

data class CreatePostUiState(
    val kind: PostKind = PostKind.Offer,
    val pickup: String = "",
    val dropOff: String = "",
    val leaveWindow: String = "",
    val arriveBy: String = "",
    val days: Set<DayOfWeek> = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    ),
    val seatsOffered: Int = 3,
    val fuelShare: String = "",
    val seatsNeeded: Int = 1,
    val budget: String = "",
    val isPublishing: Boolean = false,
    val errors: Map<String, String> = emptyMap(),
) {
    val publishLabel get() = if (kind == PostKind.Offer) "Publish ride offer" else "Publish ride request"
}
