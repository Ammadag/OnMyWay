package org.onmyway.project.feature.post_detail.presentation

sealed interface PostDetailUiIntent {
    data object BackClicked : PostDetailUiIntent
    data object MessageClicked : PostDetailUiIntent
    data object RequestSeatClicked : PostDetailUiIntent
    data object CancelRequestClicked : PostDetailUiIntent
}
