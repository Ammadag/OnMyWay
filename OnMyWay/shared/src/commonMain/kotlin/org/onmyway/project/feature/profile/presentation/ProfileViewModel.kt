package org.onmyway.project.feature.profile.presentation

import org.onmyway.project.core.designsystem.components.VerificationRowStatus
import org.onmyway.project.core.presentation.MviViewModel

class ProfileViewModel : MviViewModel<ProfileUiState, ProfileUiIntent, ProfileUiEffect>(
    initialState = ProfileUiState(
        steps = listOf(
            VerificationStepUi(StepKind.Phone, "Phone number", null, VerificationRowStatus.Todo),
            VerificationStepUi(StepKind.Cnic, "CNIC", null, VerificationRowStatus.Todo),
            VerificationStepUi(StepKind.Licence, "Driving licence", "Needed to offer rides", VerificationRowStatus.Todo),
            VerificationStepUi(StepKind.Car, "Your car", "Model, colour, registration", VerificationRowStatus.Todo),
        ),
    )
) {
    override fun onIntent(intent: ProfileUiIntent) {
        when (intent) {
            is ProfileUiIntent.AddStepClicked -> sendEffect(ProfileUiEffect.OpenVerificationCenter)
            ProfileUiIntent.PrivacyClicked -> {
                // TODO(feature-profile): privacy policy
            }
            ProfileUiIntent.SignOutClicked -> {
                // TODO(feature-auth): sign out via AuthRepository
                sendEffect(ProfileUiEffect.SignOut)
            }
        }
    }
}
