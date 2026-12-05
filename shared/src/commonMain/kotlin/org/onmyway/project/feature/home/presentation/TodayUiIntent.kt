package org.onmyway.project.feature.home.presentation

sealed interface TodayUiIntent {
    data object NotificationsClicked : TodayUiIntent
    data object MessageDriverClicked : TodayUiIntent
    data object ArrivedClicked : TodayUiIntent
    data object PostRouteClicked : TodayUiIntent
    data class NearbyPostClicked(val postId: String) : TodayUiIntent
    data object FindRideClicked : TodayUiIntent
    /** Screen became visible (force = false) or the member pulled to refresh (force = true). */
    data class Refresh(val force: Boolean) : TodayUiIntent
}
