package org.onmyway.project.feature.auth.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.onmyway.project.core.auth.SignInOutcome
import org.onmyway.project.core.presentation.MviViewModel

class WelcomeViewModel(
    showApple: Boolean = false,
) : MviViewModel<WelcomeUiState, WelcomeUiIntent, WelcomeUiEffect>(
    WelcomeUiState(showApple = showApple)
) {

    /** Clears a spinner that no result will ever end (browser sign-in closed without a result). */
    private var staleSpinnerJob: Job? = null

    override fun onIntent(intent: WelcomeUiIntent) {
        when (intent) {
            WelcomeUiIntent.GoogleClicked -> {
                setState { copy(isSigningIn = true, errorMessage = null) }
                sendEffect(WelcomeUiEffect.StartGoogleSignIn)
            }
            WelcomeUiIntent.AppleClicked -> {
                // Apple sign-in is not configured yet
            }
            is WelcomeUiIntent.SignInFinished -> {
                staleSpinnerJob?.cancel()
                when (intent.outcome) {
                    SignInOutcome.Success -> {
                        // Keep isSigningIn = true; session observer handles navigation
                    }
                    SignInOutcome.Cancelled -> {
                        setState { copy(isSigningIn = false) }
                    }
                    SignInOutcome.Offline -> {
                        setState {
                            copy(
                                isSigningIn = false,
                                errorMessage = "You're offline. Check your connection and try again."
                            )
                        }
                    }
                    is SignInOutcome.Failed -> {
                        setState {
                            copy(
                                isSigningIn = false,
                                errorMessage = "Couldn't sign in with Google. Please try again."
                            )
                        }
                    }
                }
            }
            WelcomeUiIntent.ScreenResumed -> {
                // The Google account sheet pauses and resumes the screen while the sign-in is still
                // finishing, so keep the spinner; only clear it if no result arrives at all.
                if (currentState.isSigningIn) {
                    staleSpinnerJob?.cancel()
                    staleSpinnerJob = viewModelScope.launch {
                        delay(STALE_SPINNER_MS)
                        setState { copy(isSigningIn = false) }
                    }
                }
            }
            WelcomeUiIntent.ErrorDismissed -> {
                setState { copy(errorMessage = null) }
            }
        }
    }

    companion object {
        const val STALE_SPINNER_MS = 15_000L
    }
}
