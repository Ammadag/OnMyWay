package org.onmyway.project.feature.verification.presentation.phone

sealed interface PhoneVerifyUiEffect {
    data object Back : PhoneVerifyUiEffect
}
