package org.onmyway.project.feature.find_ride.presentation

import kotlinx.datetime.DayOfWeek

sealed interface FindRideUiIntent {
    data object BackClicked : FindRideUiIntent
    data class KindSelected(val kind: FindKind) : FindRideUiIntent
    data class PickerOpened(val target: FindTarget) : FindRideUiIntent
    data object PickerClosed : FindRideUiIntent
    data class QueryChanged(val text: String) : FindRideUiIntent
    data class AreaPicked(val id: String) : FindRideUiIntent
    data object UseMyLocationClicked : FindRideUiIntent
    data class DayToggled(val day: DayOfWeek) : FindRideUiIntent
    data object SwapClicked : FindRideUiIntent
    data class ResultClicked(val postId: String) : FindRideUiIntent
    data object RetryClicked : FindRideUiIntent
    /** Screen became visible again: re-fetch if the saved results are older than a minute. */
    data object ScreenResumed : FindRideUiIntent
    data object MessageShown : FindRideUiIntent
}
