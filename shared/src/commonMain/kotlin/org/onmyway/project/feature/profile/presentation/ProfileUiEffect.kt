package org.onmyway.project.feature.profile.presentation

sealed interface ProfileUiEffect {
    data object OpenVerificationCenter : ProfileUiEffect
    data object SignOut : ProfileUiEffect
    data object OpenReviewQueue : ProfileUiEffect
    data object OpenDeleteAccount : ProfileUiEffect
}
