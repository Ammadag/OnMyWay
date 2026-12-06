package org.onmyway.project.feature.profile.presentation

import org.onmyway.project.core.designsystem.components.VerificationRowStatus

data class ProfileUiState(
    val initials: String = "",
    val name: String = "",
    val subtitle: String = "",
    val stats: List<Pair<String, String>> = emptyList(),
    val steps: List<VerificationStepUi> = emptyList(),
    val errorMessage: String? = null,
    /** Shows the Review queue entry. Only true for reviewers (checked on the server). */
    val isReviewer: Boolean = false,
)

data class VerificationStepUi(
    val kind: StepKind,
    val title: String,
    val subtitle: String?,
    val status: VerificationRowStatus,
)

enum class StepKind { Phone, Cnic, Licence, Car }
