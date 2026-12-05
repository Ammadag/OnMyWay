package org.onmyway.project.feature.auth.presentation

import org.onmyway.project.core.auth.SignInOutcome
import org.onmyway.project.core.presentation.MviViewModel

class WelcomeViewModel(
    showApple: Boolean = false,
) : MviViewModel<WelcomeUiState, WelcomeUiIntent, WelcomeUiEffect>(
    WelcomeUiState(showApple = showApple)
) {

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
                if (currentState.isSigningIn) {
                    setState { copy(isSigningIn = false) }
                }
            }
            WelcomeUiIntent.ErrorDismissed -> {
                setState { copy(errorMessage = null) }
            }
        }
    }
}
