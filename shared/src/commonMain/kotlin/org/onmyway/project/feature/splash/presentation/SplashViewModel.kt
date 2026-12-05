package org.onmyway.project.feature.splash.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.onmyway.project.core.presentation.MviViewModel
import org.onmyway.project.domain.model.SessionState
import org.onmyway.project.domain.repository.AuthRepository

class SplashViewModel(
    private val authRepository: AuthRepository,
) : MviViewModel<SplashUiState, SplashUiIntent, SplashUiEffect>(SplashUiState) {

    init {
        viewModelScope.launch {
            coroutineScope {
                val delayJob = launch { delay(600) }
                val session = withTimeoutOrNull(5000) {
                    authRepository.session.first { it !is SessionState.Unknown }
                } ?: SessionState.SignedOut
                delayJob.join()

                when (session) {
                    is SessionState.SignedIn -> sendEffect(SplashUiEffect.NavigateToToday)
                    else -> sendEffect(SplashUiEffect.NavigateToWelcome)
                }
            }
        }
    }

    override fun onIntent(intent: SplashUiIntent) {}
}
