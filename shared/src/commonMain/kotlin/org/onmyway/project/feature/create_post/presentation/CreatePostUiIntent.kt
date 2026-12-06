package org.onmyway.project.feature.create_post.presentation

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

sealed interface CreatePostUiIntent {
    data class KindSelected(val kind: PostKind) : CreatePostUiIntent
    data class AreaPickerOpened(val target: AreaPickerTarget) : CreatePostUiIntent
    data object AreaPickerClosed : CreatePostUiIntent
    data class AreaQueryChanged(val query: String) : CreatePostUiIntent
    data class AreaPicked(val areaId: String) : CreatePostUiIntent
    data object UseMyLocationClicked : CreatePostUiIntent
    data class TimeChipClicked(val target: TimeTarget) : CreatePostUiIntent
    data object TimePickerClosed : CreatePostUiIntent
    data class TimePicked(val time: LocalTime) : CreatePostUiIntent
    data class DayToggled(val day: DayOfWeek) : CreatePostUiIntent
    data object SeatsOfferedDecrement : CreatePostUiIntent
    data object SeatsOfferedIncrement : CreatePostUiIntent
    data class FuelShareChanged(val value: String) : CreatePostUiIntent
    data object SeatsNeededDecrement : CreatePostUiIntent
    data object SeatsNeededIncrement : CreatePostUiIntent
    data class BudgetMinChanged(val value: String) : CreatePostUiIntent
    data class BudgetMaxChanged(val value: String) : CreatePostUiIntent
    data object PublishClicked : CreatePostUiIntent
    data object CloseClicked : CreatePostUiIntent
    data object ErrorDismissed : CreatePostUiIntent
    data object DismissOfferGating : CreatePostUiIntent
    data object OpenVerificationClicked : CreatePostUiIntent
}
