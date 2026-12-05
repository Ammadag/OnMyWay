package org.onmyway.project.feature.profile.presentation

sealed interface ProfileUiIntent {
    data class AddStepClicked(val kind: StepKind) : ProfileUiIntent
    data object PrivacyClicked : ProfileUiIntent
    data object SignOutClicked : ProfileUiIntent
    data object ErrorDismissed : ProfileUiIntent
}
