package org.onmyway.project.feature.review.presentation

sealed interface ReviewQueueUiEffect {
    data object Back : ReviewQueueUiEffect
}
