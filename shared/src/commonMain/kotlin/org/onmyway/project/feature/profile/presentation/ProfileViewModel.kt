package org.onmyway.project.feature.profile.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.designsystem.components.VerificationRowStatus
import org.onmyway.project.core.presentation.MviViewModel
import org.onmyway.project.domain.model.Profile
import org.onmyway.project.domain.model.SessionState
import org.onmyway.project.domain.model.Verification
import org.onmyway.project.domain.model.VerificationKind
import org.onmyway.project.domain.model.VerificationStatus
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.ProfileRepository
import org.onmyway.project.domain.repository.ReviewRepository
import org.onmyway.project.domain.repository.VerificationRepository

class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
    private val verificationRepository: VerificationRepository,
    private val reviewRepository: ReviewRepository,
) : MviViewModel<ProfileUiState, ProfileUiIntent, ProfileUiEffect>(
    initialState = ProfileUiState(
        steps = buildDefaultSteps(null, emptyList()),
    )
) {
    private var resumedOnce = false

    init {
        viewModelScope.launch {
            authRepository.session.collectLatest { session ->
                if (session is SessionState.SignedIn) {
                    val userId = session.userId
                    viewModelScope.launch {
                        profileRepository.refreshProfile(userId)
                        verificationRepository.refresh()
                    }
                    viewModelScope.launch {
                        val reviewer = reviewRepository.isReviewer()
                        setState { copy(isReviewer = reviewer) }
                    }
                    combine(
                        profileRepository.observeProfile(userId),
                        verificationRepository.verifications
                    ) { profile, verifications ->
                        profile to verifications
                    }.distinctUntilChanged().collect { (profile, verifications) ->
                        if (profile != null) {
                            updateProfileState(profile, verifications)
                        }
                    }
                }
            }
        }
    }

    private fun updateProfileState(profile: Profile, verifications: List<Verification>) {
        val initials = computeInitials(profile.displayName)
        val name = profile.displayName
        val subtitle = profile.homeAreaTitle ?: "OnMyWay member"
        val steps = buildDefaultSteps(profile, verifications)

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
            ProfileUiIntent.ReviewQueueClicked -> sendEffect(ProfileUiEffect.OpenReviewQueue)
            ProfileUiIntent.DeleteAccountClicked -> sendEffect(ProfileUiEffect.OpenDeleteAccount)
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
            ProfileUiIntent.ScreenResumed -> {
                // The first resume is the screen opening; init already loads then.
                if (!resumedOnce) {
                    resumedOnce = true
                } else {
                    val userId = authRepository.currentUserId()
                    if (userId != null) {
                        viewModelScope.launch {
                            profileRepository.refreshProfile(userId)
                            verificationRepository.refresh()
                        }
                    }
                }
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

private fun buildDefaultSteps(profile: Profile?, verifications: List<Verification>): List<VerificationStepUi> {
    val phoneV = verifications.firstOrNull { it.kind == VerificationKind.PHONE }
    val cnicV = verifications.firstOrNull { it.kind == VerificationKind.CNIC }
    val licenceV = verifications.firstOrNull { it.kind == VerificationKind.LICENCE }
    val carV = verifications.firstOrNull { it.kind == VerificationKind.VEHICLE }

    val phoneStatus = if (profile?.phoneVerified == true || phoneV?.status == VerificationStatus.APPROVED) VerificationRowStatus.Done else VerificationRowStatus.Todo
    val phoneSub = if (phoneStatus == VerificationRowStatus.Done) null else mapReason(phoneV)

    val cnicStatus = mapStatus(profile?.cnicStatus ?: cnicV?.status)
    val cnicSub = mapReason(cnicV)

    val licenceStatus = if (profile?.licenceVerified == true || licenceV?.status == VerificationStatus.APPROVED) VerificationRowStatus.Done else mapStatus(licenceV?.status)
    val licenceSub = mapReason(licenceV) ?: "Needed to offer rides"

    val carStatus = if (profile?.canOfferRides == true || carV?.status == VerificationStatus.APPROVED) VerificationRowStatus.Done else mapStatus(carV?.status)
    val carSub = mapReason(carV) ?: "Model, colour, registration"

    return listOf(
        VerificationStepUi(StepKind.Phone, "Phone number", phoneSub, phoneStatus),
        VerificationStepUi(StepKind.Cnic, "CNIC", cnicSub, cnicStatus),
        VerificationStepUi(StepKind.Licence, "Driving licence", licenceSub, licenceStatus),
        VerificationStepUi(StepKind.Car, "Your car", carSub, carStatus),
    )
}

private fun mapStatus(status: VerificationStatus?): VerificationRowStatus = when (status) {
    VerificationStatus.APPROVED -> VerificationRowStatus.Done
    VerificationStatus.SUBMITTED, VerificationStatus.UNDER_REVIEW -> VerificationRowStatus.InReview
    else -> VerificationRowStatus.Todo
}

private fun mapReason(v: Verification?): String? = when (v?.status) {
    VerificationStatus.REJECTED -> "Rejected: ${v.rejectionReason ?: "Check details & retry"}"
    VerificationStatus.UNDER_REVIEW, VerificationStatus.SUBMITTED -> "In review"
    else -> null
}
