package org.onmyway.project.feature.verification.presentation

import org.onmyway.project.core.designsystem.components.VerificationRowStatus
import org.onmyway.project.domain.model.Vehicle

data class VerificationCenterUiState(
    val phoneStatus: VerificationRowStatus = VerificationRowStatus.Todo,
    val phoneSubtitle: String? = null,

    val cnicStatus: VerificationRowStatus = VerificationRowStatus.Todo,
    val cnicSubtitle: String? = null,

    val licenceStatus: VerificationRowStatus = VerificationRowStatus.Todo,
    val licenceSubtitle: String? = null,

    val carStatus: VerificationRowStatus = VerificationRowStatus.Todo,
    val carSubtitle: String? = null,

    val activeStep: VerificationStep = VerificationStep.None,

    val vehicle: Vehicle? = null,
    val isUploading: Boolean = false,
    val isSubmitting: Boolean = false,
    val isLoading: Boolean = true,
    val message: String? = null,
    val dialog: org.onmyway.project.core.presentation.DialogUi? = null,
)

enum class VerificationStep {
    None, CNIC, Licence, Car
}
