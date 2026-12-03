package org.onmyway.project.feature.my_rides.presentation

import org.onmyway.project.core.designsystem.components.AvatarTone

data class MyRidesUiState(
    val activeOffer: ActiveOfferUi? = null,
    val requests: List<SeatRequestUi> = emptyList(),
)

data class ActiveOfferUi(
    val overline: String,
    val title: String,
    val totalSeats: Int,
    val takenSeats: Int,
    val seatsLine: String,
)

data class SeatRequestUi(
    val id: String,
    val initials: String,
    val tone: AvatarTone,
    val title: String,
    val subtitle: String,
    val message: String?,
    val warning: String?,
    val canApprove: Boolean,
)
