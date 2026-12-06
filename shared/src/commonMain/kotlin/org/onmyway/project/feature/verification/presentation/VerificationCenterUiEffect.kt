package org.onmyway.project.feature.verification.presentation

sealed interface VerificationCenterUiEffect {
    data object Back : VerificationCenterUiEffect
    data object OpenPhoneVerify : VerificationCenterUiEffect
}
