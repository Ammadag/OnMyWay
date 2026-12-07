package org.onmyway.project.feature.profile.presentation

sealed interface ProfileUiIntent {
    data class AddStepClicked(val kind: StepKind) : ProfileUiIntent
    data object PrivacyClicked : ProfileUiIntent
    data object ReviewQueueClicked : ProfileUiIntent
    data object SignOutClicked : ProfileUiIntent
    data object DeleteAccountClicked : ProfileUiIntent
    data object ErrorDismissed : ProfileUiIntent
    /** Profile became visible again (e.g. back from the Verification Centre or Review queue). */
    data object ScreenResumed : ProfileUiIntent
}
