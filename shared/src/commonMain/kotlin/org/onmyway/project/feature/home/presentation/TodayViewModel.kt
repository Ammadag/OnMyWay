package org.onmyway.project.feature.home.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import org.onmyway.project.core.presentation.MviViewModel
import org.onmyway.project.core.presentation.toPostRowUi
import org.onmyway.project.domain.model.CommutePostStatus
import org.onmyway.project.domain.model.SessionState
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.CommutePostRepository
import org.onmyway.project.domain.repository.MatchingRepository
import org.onmyway.project.domain.repository.ProfileRepository
import org.onmyway.project.domain.usecase.myRouteFilter

class TodayViewModel(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
    private val commutePostRepository: CommutePostRepository,
    private val matchingRepository: MatchingRepository,
    private val clock: Clock = Clock.System,
) : MviViewModel<TodayUiState, TodayUiIntent, TodayUiEffect>(
    initialState = TodayUiState(
        dateLabel = formatDateLabel(),
    )
) {
    init {
        viewModelScope.launch {
            authRepository.session.collectLatest { session ->
                if (session is SessionState.SignedIn) {
                    val userId = session.userId
                    viewModelScope.launch { profileRepository.refreshProfile(userId) }
                    profileRepository.observeProfile(userId).distinctUntilChanged().collect { profile ->
                        val firstName = profile?.displayName?.trim()?.split(" ")?.firstOrNull()
                        if (!firstName.isNullOrBlank()) {
                            setState { copy(greetingName = firstName) }
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            commutePostRepository.observeMyPosts().collectLatest { myPosts ->
                val activePost = myPosts.filter { it.status == CommutePostStatus.ACTIVE }
                    .maxByOrNull { it.updatedAt }

                if (activePost == null) {
                    setState { copy(nearby = emptyList()) }
                } else {
                    val filter = myRouteFilter(activePost)
                    viewModelScope.launch { matchingRepository.refreshFeed(filter) }
                    matchingRepository.observeFeed(filter).collect { snapshot ->
                        val rowUis = snapshot.posts.take(5).map { it.toPostRowUi() }
                        setState { copy(nearby = rowUis) }
                    }
                }
            }
        }
    }

    override fun onIntent(intent: TodayUiIntent) {
        when (intent) {
            TodayUiIntent.NotificationsClicked -> {
                // TODO(notifications)
            }
            TodayUiIntent.MessageDriverClicked -> {
                currentState.todayRide?.roomId?.let { sendEffect(TodayUiEffect.OpenChat(it)) }
                    ?: sendEffect(TodayUiEffect.OpenChats)
            }
            TodayUiIntent.ArrivedClicked -> {
                setState { copy(arrivedSent = !arrivedSent) }
            }
            TodayUiIntent.PostRouteClicked -> {
                sendEffect(TodayUiEffect.OpenCreatePost)
            }
            is TodayUiIntent.NearbyPostClicked -> {
                sendEffect(TodayUiEffect.OpenPost(intent.postId))
            }
            TodayUiIntent.FindRideClicked -> {
                sendEffect(TodayUiEffect.OpenFindRide)
            }
        }
    }
}

private fun formatDateLabel(): String {
    val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
    val dayName = now.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }
    val monthName = now.month.name.lowercase().replaceFirstChar { it.uppercase() }
    return "$dayName, ${now.day} $monthName"
}
