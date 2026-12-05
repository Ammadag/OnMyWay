package org.onmyway.project.feature.post_detail.presentation

sealed interface PostDetailUiIntent {
    data object BackClicked : PostDetailUiIntent
    data object MessageClicked : PostDetailUiIntent
    data object RequestSeatClicked : PostDetailUiIntent
    data object SeatDialogDismissed : PostDetailUiIntent
    data class SeatCountChanged(val seats: Int) : PostDetailUiIntent
    data class SeatNoteChanged(val note: String) : PostDetailUiIntent
    data object ConfirmSeatRequestClicked : PostDetailUiIntent
    data object CancelRequestClicked : PostDetailUiIntent
    data object RetryClicked : PostDetailUiIntent
    data object MessageShown : PostDetailUiIntent
}
