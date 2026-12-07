package org.onmyway.project.feature.account.presentation

sealed interface DeleteAccountUiIntent {
    data class ConfirmTextChanged(val text: String) : DeleteAccountUiIntent
    data object DeleteClicked : DeleteAccountUiIntent
    data object DoneAcknowledged : DeleteAccountUiIntent
    data object ErrorDismissed : DeleteAccountUiIntent
    data object BackClicked : DeleteAccountUiIntent
}
