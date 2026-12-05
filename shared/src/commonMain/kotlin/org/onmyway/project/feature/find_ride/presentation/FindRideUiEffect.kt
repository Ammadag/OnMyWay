package org.onmyway.project.feature.find_ride.presentation

sealed interface FindRideUiEffect {
    data object Back : FindRideUiEffect
    data class OpenPost(val postId: String) : FindRideUiEffect
}
