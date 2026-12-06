package org.onmyway.project.feature.verification.presentation

import org.onmyway.project.domain.model.VehicleDraft

sealed interface VerificationCenterUiIntent {
    data object BackClicked : VerificationCenterUiIntent
    data class OpenStep(val step: VerificationStep) : VerificationCenterUiIntent
    data object CloseStep : VerificationCenterUiIntent
    data object PhoneClicked : VerificationCenterUiIntent

    data class SubmitCnic(val frontImage: ByteArray, val backImage: ByteArray, val selfieImage: ByteArray) : VerificationCenterUiIntent
    data class SubmitLicence(val frontImage: ByteArray, val backImage: ByteArray?) : VerificationCenterUiIntent
    data class SubmitCar(val draft: VehicleDraft, val photoImage: ByteArray) : VerificationCenterUiIntent

    data object MessageShown : VerificationCenterUiIntent
    data object DialogDismissed : VerificationCenterUiIntent
    data object ScreenResumed : VerificationCenterUiIntent
}
