package org.onmyway.project.feature.post_detail.presentation

import org.onmyway.project.domain.model.SeatRequestStatus

data class SeatDialogUi(
    val seats: Int = 1,
    val maxSeats: Int = 4,
    val note: String = "",
)

data class PostDetailUiState(
    val isLoading: Boolean = true,
    val post: PostDetailUi? = null,
    val requestStatus: SeatRequestStatus? = null,
    val isOwnPost: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null,
    val seatDialog: SeatDialogUi? = null,
    val notFound: Boolean = false,
)

data class PostDetailUi(
    val isOffer: Boolean,
    val badgeText: String,
    val title: String,
    val leaveTime: String,
    val arriveTime: String,
    val arriveLabel: String = "Arrives",
    val seatsText: String,
    val ownerInitials: String,
    val ownerName: String,
    val ownerLine: String,
    val badges: List<String>,
    val features: List<String>,
    val rows: List<Pair<String, String>>,
    val privacyText: String,
    val ownerFirstName: String,
)
