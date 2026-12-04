package org.onmyway.project.feature.auth.presentation

data class WelcomeUiState(
    val isSigningIn: Boolean = false,
    val errorMessage: String? = null,
    val showApple: Boolean = false,
)
