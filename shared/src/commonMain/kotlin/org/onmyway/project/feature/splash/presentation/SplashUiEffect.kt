package org.onmyway.project.feature.splash.presentation

sealed interface SplashUiEffect {
    data object NavigateToToday : SplashUiEffect
    data object NavigateToWelcome : SplashUiEffect
}
