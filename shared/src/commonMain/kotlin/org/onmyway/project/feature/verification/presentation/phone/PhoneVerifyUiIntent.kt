package org.onmyway.project.feature.verification.presentation.phone

sealed interface PhoneVerifyUiIntent {
    data class PhoneInputChanged(val text: String) : PhoneVerifyUiIntent
    data class OtpInputChanged(val text: String) : PhoneVerifyUiIntent
    data object RequestCodeClicked : PhoneVerifyUiIntent
    data object VerifyCodeClicked : PhoneVerifyUiIntent
    data object ResendCodeClicked : PhoneVerifyUiIntent
    data object BackClicked : PhoneVerifyUiIntent
    data object ErrorDismissed : PhoneVerifyUiIntent
}
