package org.onmyway.project.feature.profile.presentation.preview

import org.onmyway.project.core.designsystem.components.VerificationRowStatus
import org.onmyway.project.feature.profile.presentation.ProfileUiState
import org.onmyway.project.feature.profile.presentation.StepKind
import org.onmyway.project.feature.profile.presentation.VerificationStepUi

object ProfilePreviewData {
    val filled = ProfileUiState(
        initials = "MA",
        name = "Muhammad Ammad",
        subtitle = "Jinnah Garden · member since Dec 2026",
        stats = listOf(
            "3" to "Commutes",
            "5.0" to "Rating",
            "1" to "Ride group",
        ),
        steps = listOf(
            VerificationStepUi(StepKind.Phone, "Phone number", null, VerificationRowStatus.Done),
            VerificationStepUi(StepKind.Cnic, "CNIC", null, VerificationRowStatus.InReview),
            VerificationStepUi(StepKind.Licence, "Driving licence", "Needed to offer rides", VerificationRowStatus.Todo),
            VerificationStepUi(StepKind.Car, "Your car", "Model, colour, registration", VerificationRowStatus.Todo),
        ),
    )

    val newMember = ProfileUiState()
}
