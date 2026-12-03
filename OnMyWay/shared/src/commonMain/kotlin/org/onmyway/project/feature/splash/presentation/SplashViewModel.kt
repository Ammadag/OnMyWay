package org.onmyway.project.feature.splash.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.onmyway.project.core.presentation.MviViewModel

class SplashViewModel : MviViewModel<SplashUiState, SplashUiIntent, SplashUiEffect>(SplashUiState) {

    init {
        viewModelScope.launch {
            delay(600)
            sendEffect(SplashUiEffect.NavigateNext)
        }
    }

    override fun onIntent(intent: SplashUiIntent) {}
}
