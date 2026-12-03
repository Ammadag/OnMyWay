package org.onmyway.project.feature.home.presentation

sealed interface TodayUiIntent {
    data object NotificationsClicked : TodayUiIntent
    data object MessageDriverClicked : TodayUiIntent
    data object ArrivedClicked : TodayUiIntent
    data object PostRouteClicked : TodayUiIntent
    data class NearbyPostClicked(val postId: String) : TodayUiIntent
    data object FindRideClicked : TodayUiIntent
}
