package org.onmyway.project.feature.auth.presentation

import org.onmyway.project.core.presentation.MviViewModel

class WelcomeViewModel : MviViewModel<WelcomeUiState, WelcomeUiIntent, WelcomeUiEffect>(WelcomeUiState()) {

    override fun onIntent(intent: WelcomeUiIntent) {
        when (intent) {
            WelcomeUiIntent.GoogleClicked -> {
                // TODO(feature-auth): invoke google sign in
            }
            WelcomeUiIntent.AppleClicked -> {
                // TODO(feature-auth): invoke apple sign in
            }
            WelcomeUiIntent.ErrorDismissed -> {
                setState { copy(errorMessage = null) }
            }
        }
    }
}
