package org.onmyway.project.feature.auth.presentation

import org.onmyway.project.core.auth.SignInOutcome

sealed interface WelcomeUiIntent {
    data object GoogleClicked : WelcomeUiIntent
    data object AppleClicked : WelcomeUiIntent
    data class SignInFinished(val outcome: SignInOutcome) : WelcomeUiIntent
    data object ScreenResumed : WelcomeUiIntent
    data object ErrorDismissed : WelcomeUiIntent
}
