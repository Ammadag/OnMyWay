package org.onmyway.project.feature.post_detail.presentation.preview

import org.onmyway.project.domain.model.SeatRequestStatus
import org.onmyway.project.feature.post_detail.presentation.PostDetailUi
import org.onmyway.project.feature.post_detail.presentation.PostDetailUiState

object PostDetailPreviewData {
    val offer = PostDetailUiState(
        isLoading = false,
        post = PostDetailUi(
            isOffer = true,
            badgeText = "Ride offer · every weekday",
            title = "Naval Anchorage to Blue Area",
            leaveTime = "8:10",
            arriveTime = "8:55",
            seatsText = "1 of 3",
            ownerInitials = "UT",
            ownerName = "Usman T.",
            ownerLine = "4.7 rating · 12 commutes · Honda City",
            badges = listOf("CNIC verified", "Licence verified"),
            features = listOf("AC", "No smoking"),
            rows = listOf(
                "Days" to "Mon–Fri",
                "Return trip" to "Leaves Blue Area 5:45",
                "Suggested fuel share" to "~Rs 280 / day",
            ),
            privacyText = "Exact pickup point is shared after Usman approves your seat. Fuel share is settled between you, outside the app.",
            ownerFirstName = "Usman",
        ),
    )

    val requestSent = offer.copy(requestStatus = SeatRequestStatus.PENDING)

    val loading = PostDetailUiState(isLoading = true)

    val notFound = PostDetailUiState(isLoading = false, notFound = true)
}
