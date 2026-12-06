package org.onmyway.project.feature.verification.presentation.phone

data class PhoneVerifyUiState(
    val phoneInput: String = "",
    val step: PhoneVerifyStep = PhoneVerifyStep.EnterPhone,
    val otpInput: String = "",
    val countdownSeconds: Int = 0,
    val isSendingCode: Boolean = false,
    val isVerifyingCode: Boolean = false,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false,
)

enum class PhoneVerifyStep {
    EnterPhone, EnterOtp
}
