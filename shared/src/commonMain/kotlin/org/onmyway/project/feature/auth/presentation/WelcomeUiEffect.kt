package org.onmyway.project.feature.auth.presentation

sealed interface WelcomeUiEffect {
    data object StartGoogleSignIn : WelcomeUiEffect
}
