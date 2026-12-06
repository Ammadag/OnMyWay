package org.onmyway.project.feature.verification.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.designsystem.components.VerificationRowStatus
import org.onmyway.project.core.presentation.MviViewModel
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
        VerificationStatus.APPROVED -> "Verified"
        VerificationStatus.SUBMITTED, VerificationStatus.UNDER_REVIEW -> "Under review"
        VerificationStatus.REJECTED -> "Rejected: ${v.rejectionReason ?: "Check requirements and resubmit"}"
        VerificationStatus.EXPIRED -> "Expired"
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
                                copy(isUploading = false, activeStep = VerificationStep.None, message = "CNIC submitted for review.")
                            }
                            is AppResult.Error -> setState {
                                copy(isUploading = false, message = sub.error.toUserMessage())
                            }
                        }
                    } else {
                        val err = (p1 as? AppResult.Error) ?: (p2 as? AppResult.Error) ?: (p3 as AppResult.Error)
                        setState { copy(isUploading = false, message = err.error.toUserMessage()) }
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
                                copy(isUploading = false, activeStep = VerificationStep.None, message = "Driving licence submitted for review.")
                            }
                            is AppResult.Error -> setState {
                                copy(isUploading = false, message = sub.error.toUserMessage())
                            }
                        }
                    } else {
                        setState { copy(isUploading = false, message = (p1 as AppResult.Error).error.toUserMessage()) }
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
                                        copy(isSubmitting = false, activeStep = VerificationStep.None, message = "Car submitted for review.")
                                    }
                                    is AppResult.Error -> setState {
                                        copy(isSubmitting = false, message = sub.error.toUserMessage())
                                    }
                                }
                            } else {
                                setState { copy(isSubmitting = false, message = (photoRes as AppResult.Error).error.toUserMessage()) }
                            }
                        }
                        is AppResult.Error -> setState {
                            copy(isSubmitting = false, message = vRes.error.toUserMessage())
                        }
                    }
                }
            }
        }
    }
}
