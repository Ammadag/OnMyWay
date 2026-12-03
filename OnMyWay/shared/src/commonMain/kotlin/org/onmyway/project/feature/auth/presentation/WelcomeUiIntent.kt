package org.onmyway.project.feature.auth.presentation

sealed interface WelcomeUiIntent {
    data object GoogleClicked : WelcomeUiIntent
    data object AppleClicked : WelcomeUiIntent
    data object ErrorDismissed : WelcomeUiIntent
}
