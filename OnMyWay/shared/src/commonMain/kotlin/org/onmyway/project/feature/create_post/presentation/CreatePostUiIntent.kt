package org.onmyway.project.feature.create_post.presentation

import kotlinx.datetime.DayOfWeek

sealed interface CreatePostUiIntent {
    data class KindSelected(val kind: PostKind) : CreatePostUiIntent
    data class PickupChanged(val value: String) : CreatePostUiIntent
    data class DropOffChanged(val value: String) : CreatePostUiIntent
    data class LeaveWindowChanged(val value: String) : CreatePostUiIntent
    data class ArriveByChanged(val value: String) : CreatePostUiIntent
    data class DayToggled(val day: DayOfWeek) : CreatePostUiIntent
    data object SeatsOfferedDecrement : CreatePostUiIntent
    data object SeatsOfferedIncrement : CreatePostUiIntent
    data class FuelShareChanged(val value: String) : CreatePostUiIntent
    data object SeatsNeededDecrement : CreatePostUiIntent
    data object SeatsNeededIncrement : CreatePostUiIntent
    data class BudgetChanged(val value: String) : CreatePostUiIntent
    data object PublishClicked : CreatePostUiIntent
    data object CloseClicked : CreatePostUiIntent
}
