package org.onmyway.project.feature.verification.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.designsystem.components.VerificationRowStatus
import org.onmyway.project.core.presentation.MviViewModel
import org.onmyway.project.core.presentation.errorDialog
import org.onmyway.project.core.presentation.successDialog
import org.onmyway.project.core.presentation.toUserMessage
import org.onmyway.project.domain.model.Verification
import org.onmyway.project.domain.model.VerificationKind
import org.onmyway.project.domain.model.VerificationStatus
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.ProfileRepository
import org.onmyway.project.domain.repository.VerificationRepository

class VerificationCenterViewModel(
    private val verificationRepository: VerificationRepository,
    private val profileRepository: ProfileRepository,
    private val authRepository: AuthRepository,
) : MviViewModel<VerificationCenterUiState, VerificationCenterUiIntent, VerificationCenterUiEffect>(
    VerificationCenterUiState()
) {

    private var resumedOnce = false

    init {
        viewModelScope.launch {
            verificationRepository.verifications.collectLatest { verifications ->
                updateStateFromVerifications(verifications)
            }
        }

        viewModelScope.launch {
            verificationRepository.vehicles.collectLatest { vehicles ->
                val v = vehicles.firstOrNull()
                setState { copy(vehicle = v) }
            }
        }

        refresh()
    }

    private fun refresh() {
        viewModelScope.launch {
            verificationRepository.refresh()
            setState { copy(isLoading = false) }
        }
    }

    private fun updateStateFromVerifications(verifications: List<Verification>) {
        val phoneV = verifications.firstOrNull { it.kind == VerificationKind.PHONE }
        val cnicV = verifications.firstOrNull { it.kind == VerificationKind.CNIC }
        val licenceV = verifications.firstOrNull { it.kind == VerificationKind.LICENCE }
        val carV = verifications.firstOrNull { it.kind == VerificationKind.VEHICLE }

        setState {
            copy(
                phoneStatus = mapRowStatus(phoneV?.status),
                phoneSubtitle = mapSubtitle(phoneV),
                cnicStatus = mapRowStatus(cnicV?.status),
                cnicSubtitle = mapSubtitle(cnicV),
                licenceStatus = mapRowStatus(licenceV?.status),
                licenceSubtitle = mapSubtitle(licenceV),
                carStatus = mapRowStatus(carV?.status),
                carSubtitle = mapSubtitle(carV),
            )
        }
    }

    private fun mapRowStatus(status: VerificationStatus?): VerificationRowStatus = when (status) {
        VerificationStatus.APPROVED -> VerificationRowStatus.Done
        VerificationStatus.SUBMITTED, VerificationStatus.UNDER_REVIEW -> VerificationRowStatus.InReview
        else -> VerificationRowStatus.Todo
    }

    private fun mapSubtitle(v: Verification?): String? = when (v?.status) {
        VerificationStatus.APPROVED -> v.expiresOn?.let { "Verified · expires ${it.day} ${it.month.name.lowercase().replaceFirstChar { c -> c.uppercase() }.take(3)} ${it.year}" } ?: "Verified"
        VerificationStatus.SUBMITTED, VerificationStatus.UNDER_REVIEW -> "Under review"
        VerificationStatus.REJECTED -> "Rejected: ${v.rejectionReason ?: "Check requirements and resubmit"}"
        VerificationStatus.EXPIRED -> "Expired. Upload the renewed one"
        VerificationStatus.DRAFT -> "Draft saved"
        else -> null
    }

    override fun onIntent(intent: VerificationCenterUiIntent) {
        when (intent) {
            VerificationCenterUiIntent.BackClicked -> sendEffect(VerificationCenterUiEffect.Back)
            VerificationCenterUiIntent.PhoneClicked -> sendEffect(VerificationCenterUiEffect.OpenPhoneVerify)
            is VerificationCenterUiIntent.OpenStep -> setState { copy(activeStep = intent.step) }
            VerificationCenterUiIntent.CloseStep -> setState { copy(activeStep = VerificationStep.None) }
            VerificationCenterUiIntent.MessageShown -> setState { copy(message = null) }
            VerificationCenterUiIntent.DialogDismissed -> setState { copy(dialog = null) }
            VerificationCenterUiIntent.ScreenResumed -> {
                // The first resume is the screen opening; init already loads then.
                if (!resumedOnce) resumedOnce = true else refresh()
            }

            is VerificationCenterUiIntent.SubmitCnic -> {
                viewModelScope.launch {
                    setState { copy(isUploading = true) }
                    val p1 = verificationRepository.uploadDocument(VerificationKind.CNIC, intent.frontImage)
                    val p2 = verificationRepository.uploadDocument(VerificationKind.CNIC, intent.backImage)
                    val p3 = verificationRepository.uploadDocument(VerificationKind.CNIC, intent.selfieImage)

                    if (p1 is AppResult.Success && p2 is AppResult.Success && p3 is AppResult.Success) {
                        val paths = listOf(p1.data, p2.data, p3.data)
                        when (val sub = verificationRepository.submit(VerificationKind.CNIC, paths)) {
                            is AppResult.Success -> setState {
                                copy(isUploading = false, activeStep = VerificationStep.None, dialog = successDialog("CNIC submitted", "We'll check it and send you a notification when it's reviewed, usually within a day."))
                            }
                            is AppResult.Error -> setState {
                                copy(isUploading = false, dialog = errorDialog(sub.error.toUserMessage(), title = "Couldn't submit"))
                            }
                        }
                    } else {
                        val err = (p1 as? AppResult.Error) ?: (p2 as? AppResult.Error) ?: (p3 as AppResult.Error)
                        setState { copy(isUploading = false, dialog = errorDialog(err.error.toUserMessage(), title = "Couldn't submit")) }
                    }
                }
            }

            is VerificationCenterUiIntent.SubmitLicence -> {
                viewModelScope.launch {
                    setState { copy(isUploading = true) }
                    val p1 = verificationRepository.uploadDocument(VerificationKind.LICENCE, intent.frontImage)
                    var p2Path: String? = null
                    if (intent.backImage != null) {
                        val res = verificationRepository.uploadDocument(VerificationKind.LICENCE, intent.backImage)
                        if (res is AppResult.Success) p2Path = res.data
                    }

                    if (p1 is AppResult.Success) {
                        val paths = listOfNotNull(p1.data, p2Path)
                        when (val sub = verificationRepository.submit(VerificationKind.LICENCE, paths)) {
                            is AppResult.Success -> setState {
                                copy(isUploading = false, activeStep = VerificationStep.None, dialog = successDialog("Driving licence submitted", "We'll check it and send you a notification when it's reviewed, usually within a day."))
                            }
                            is AppResult.Error -> setState {
                                copy(isUploading = false, dialog = errorDialog(sub.error.toUserMessage(), title = "Couldn't submit"))
                            }
                        }
                    } else {
                        setState { copy(isUploading = false, dialog = errorDialog((p1 as AppResult.Error).error.toUserMessage(), title = "Couldn't submit")) }
                    }
                }
            }

            is VerificationCenterUiIntent.SubmitCar -> {
                viewModelScope.launch {
                    setState { copy(isSubmitting = true) }
                    when (val vRes = verificationRepository.saveVehicle(intent.draft)) {
                        is AppResult.Success -> {
                            val vehicleId = vRes.data
                            val photoRes = verificationRepository.uploadDocument(VerificationKind.VEHICLE, intent.photoImage)
                            if (photoRes is AppResult.Success) {
                                when (val sub = verificationRepository.submit(VerificationKind.VEHICLE, listOf(photoRes.data), vehicleId)) {
                                    is AppResult.Success -> setState {
                                        copy(isSubmitting = false, activeStep = VerificationStep.None, dialog = successDialog("Car details submitted", "We'll check it and send you a notification when it's reviewed, usually within a day."))
                                    }
                                    is AppResult.Error -> setState {
                                        copy(isSubmitting = false, dialog = errorDialog(sub.error.toUserMessage(), title = "Couldn't submit"))
                                    }
                                }
                            } else {
                                setState { copy(isSubmitting = false, dialog = errorDialog((photoRes as AppResult.Error).error.toUserMessage(), title = "Couldn't submit")) }
                            }
                        }
                        is AppResult.Error -> setState {
                            copy(isSubmitting = false, dialog = errorDialog(vRes.error.toUserMessage(), title = "Couldn't submit"))
                        }
                    }
                }
            }
        }
    }
}
