package org.onmyway.project.feature.profile.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.designsystem.components.VerificationRowStatus
import org.onmyway.project.core.presentation.MviViewModel
import org.onmyway.project.domain.model.Profile
import org.onmyway.project.domain.model.SessionState
import org.onmyway.project.domain.model.VerificationStatus
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.ProfileRepository

class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
) : MviViewModel<ProfileUiState, ProfileUiIntent, ProfileUiEffect>(
    initialState = ProfileUiState(
        steps = buildDefaultSteps(null),
    )
) {
    init {
        viewModelScope.launch {
            authRepository.session.collectLatest { session ->
                if (session is SessionState.SignedIn) {
                    val userId = session.userId
                    viewModelScope.launch { profileRepository.refreshProfile(userId) }
                    profileRepository.observeProfile(userId).distinctUntilChanged().collect { profile ->
                        if (profile != null) {
                            updateProfileState(profile)
                        }
                    }
                }
            }
        }
    }

    private fun updateProfileState(profile: Profile) {
        val initials = computeInitials(profile.displayName)
        val name = profile.displayName
        val subtitle = profile.homeAreaTitle ?: "OnMyWay member"
        val steps = buildDefaultSteps(profile)

        setState {
            copy(
                initials = initials,
                name = name,
                subtitle = subtitle,
                stats = emptyList(),
                steps = steps,
            )
        }
    }

    override fun onIntent(intent: ProfileUiIntent) {
        when (intent) {
            is ProfileUiIntent.AddStepClicked -> sendEffect(ProfileUiEffect.OpenVerificationCenter)
            ProfileUiIntent.PrivacyClicked -> {
                // TODO(feature-profile): privacy policy
            }
            ProfileUiIntent.SignOutClicked -> {
                viewModelScope.launch {
                    val result = authRepository.signOut()
                    if (result is AppResult.Error) {
                        setState { copy(errorMessage = "Couldn't sign out. Please try again.") }
                    }
                }
            }
            ProfileUiIntent.ErrorDismissed -> {
                setState { copy(errorMessage = null) }
            }
        }
    }
}

private fun computeInitials(displayName: String): String {
    val words = displayName.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
    if (words.isEmpty()) return ""
    if (words.size == 1) return words.first().take(1).uppercase()
    val first = words.first().take(1)
    val last = words.last().take(1)
    return (first + last).uppercase()
}

private fun buildDefaultSteps(profile: Profile?): List<VerificationStepUi> {
    val phoneStatus = if (profile?.phoneVerified == true) VerificationRowStatus.Done else VerificationRowStatus.Todo

    val cnicRowStatus = when (profile?.cnicStatus) {
        VerificationStatus.APPROVED -> VerificationRowStatus.Done
        VerificationStatus.SUBMITTED, VerificationStatus.UNDER_REVIEW -> VerificationRowStatus.InReview
        else -> VerificationRowStatus.Todo
    }

    val licenceStatus = if (profile?.licenceVerified == true) VerificationRowStatus.Done else VerificationRowStatus.Todo
    val carStatus = if (profile?.canOfferRides == true) VerificationRowStatus.Done else VerificationRowStatus.Todo

    return listOf(
        VerificationStepUi(StepKind.Phone, "Phone number", null, phoneStatus),
        VerificationStepUi(StepKind.Cnic, "CNIC", null, cnicRowStatus),
        VerificationStepUi(StepKind.Licence, "Driving licence", "Needed to offer rides", licenceStatus),
        VerificationStepUi(StepKind.Car, "Your car", "Model, colour, registration", carStatus),
    )
}
