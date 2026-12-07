package org.onmyway.project.feature.account.presentation

sealed interface DeleteAccountUiEffect {
    data object Back : DeleteAccountUiEffect
}
