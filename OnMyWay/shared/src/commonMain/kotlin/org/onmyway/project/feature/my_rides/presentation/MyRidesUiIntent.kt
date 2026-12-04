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
}
