package org.onmyway.project.feature.splash.presentation

sealed interface SplashUiEffect {
    data object NavigateNext : SplashUiEffect
}
