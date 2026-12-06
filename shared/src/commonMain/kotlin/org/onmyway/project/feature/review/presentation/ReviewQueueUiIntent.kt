package org.onmyway.project.feature.review.presentation

sealed interface ReviewQueueUiIntent {
    data object BackClicked : ReviewQueueUiIntent
    data object Refresh : ReviewQueueUiIntent
    data class ItemClicked(val id: String) : ReviewQueueUiIntent
    data object CloseDetail : ReviewQueueUiIntent
    data object ApproveClicked : ReviewQueueUiIntent
    data object ConfirmApprove : ReviewQueueUiIntent
    data object CancelApprove : ReviewQueueUiIntent
    data object DialogDismissed : ReviewQueueUiIntent
    data object RejectClicked : ReviewQueueUiIntent
    data object CancelReject : ReviewQueueUiIntent
    data class ReasonChanged(val text: String) : ReviewQueueUiIntent
    data class ExpiryChanged(val text: String) : ReviewQueueUiIntent
    data object ConfirmReject : ReviewQueueUiIntent
    data object MessageShown : ReviewQueueUiIntent
}
