package org.onmyway.project.feature.my_rides.presentation.preview

import org.onmyway.project.core.designsystem.components.AvatarTone
import org.onmyway.project.feature.my_rides.presentation.ActiveOfferUi
import org.onmyway.project.feature.my_rides.presentation.MyRidesUiState
import org.onmyway.project.feature.my_rides.presentation.SeatRequestUi

object MyRidesPreviewData {
    val filled = MyRidesUiState(
        activeOffer = ActiveOfferUi(
            overline = "YOUR OFFER · MON–FRI",
            title = "Jinnah Garden Phase 1 to Blue Area · 8:05",
            totalSeats = 3,
            takenSeats = 2,
            seatsLine = "2 riders · 1 seat open",
        ),
        requests = listOf(
            SeatRequestUi(
                id = "req-1",
                initials = "SM",
                tone = AvatarTone.Violet,
                title = "Sana M. · 1 seat",
                subtitle = "CNIC verified · Mon–Thu · 12 min ago",
                message = "I work near Jinnah Avenue and can walk to the main gate by 8:00.",
                warning = null,
                canApprove = true,
            ),
            SeatRequestUi(
                id = "req-2",
                initials = "AK",
                tone = AvatarTone.Coral,
                title = "Ali K. · 2 seats",
                subtitle = "Not verified yet · Mon–Fri · 1 h ago",
                message = null,
                warning = "Asks for 2 seats, you have 1 open",
                canApprove = false,
            ),
        ),
    )

    val empty = MyRidesUiState()
}
