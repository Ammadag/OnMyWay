package org.onmyway.project.feature.my_rides.presentation

sealed interface MyRidesUiIntent {
    data class ApproveClicked(val id: String) : MyRidesUiIntent
    data class DeclineClicked(val id: String) : MyRidesUiIntent
    data class MessageClicked(val id: String) : MyRidesUiIntent
    data object PostRouteClicked : MyRidesUiIntent
    data class PauseClicked(val id: String) : MyRidesUiIntent
    data class ResumeClicked(val id: String) : MyRidesUiIntent
    data class DeleteClicked(val id: String) : MyRidesUiIntent
    data object DeleteConfirmed : MyRidesUiIntent
    data object DeleteDismissed : MyRidesUiIntent
    data class RetrySync(val id: String) : MyRidesUiIntent
    data class EditClicked(val id: String) : MyRidesUiIntent
    data class CancelOutgoingClicked(val id: String) : MyRidesUiIntent
    data class CancelBookingClicked(val id: String) : MyRidesUiIntent
    data object CancelBookingConfirmed : MyRidesUiIntent
    data object CancelBookingDismissed : MyRidesUiIntent
    data object MessageShown : MyRidesUiIntent
    data class LostItemClicked(val bookingId: String) : MyRidesUiIntent
    data class LostItemTextChanged(val text: String) : MyRidesUiIntent
    data object LostItemSubmitted : MyRidesUiIntent
    data object LostItemDismissed : MyRidesUiIntent
}
