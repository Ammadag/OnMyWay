package org.onmyway.project.feature.my_rides.presentation

sealed interface MyRidesUiIntent {
    data class ApproveClicked(val id: String) : MyRidesUiIntent
    data class DeclineClicked(val id: String) : MyRidesUiIntent
    data class MessageClicked(val id: String) : MyRidesUiIntent
    data object PostRouteClicked : MyRidesUiIntent
}
