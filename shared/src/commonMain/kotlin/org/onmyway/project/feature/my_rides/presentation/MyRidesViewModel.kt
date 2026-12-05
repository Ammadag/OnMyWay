package org.onmyway.project.feature.my_rides.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import org.onmyway.project.core.presentation.MviViewModel
import org.onmyway.project.domain.model.CommutePost
import org.onmyway.project.domain.model.CommutePostDetails
import org.onmyway.project.domain.model.CommutePostStatus
import org.onmyway.project.domain.model.CommutePostType
import org.onmyway.project.domain.model.SyncStatus
import org.onmyway.project.domain.repository.CommutePostRepository
import org.onmyway.project.domain.repository.SyncRepository
import org.onmyway.project.feature.create_post.presentation.formatAmPm

class MyRidesViewModel(
    private val commutePostRepository: CommutePostRepository,
    private val syncRepository: SyncRepository,
) : MviViewModel<MyRidesUiState, MyRidesUiIntent, MyRidesUiEffect>(MyRidesUiState()) {

    init {
        viewModelScope.launch {
            commutePostRepository.observeMyPosts().distinctUntilChanged().collectLatest { posts ->
                updatePostsState(posts)
            }
        }
        viewModelScope.launch {
            commutePostRepository.refreshMyPosts()
        }
    }

    private fun updatePostsState(posts: List<CommutePost>) {
        val activeOfferPost = posts.firstOrNull { it.type == CommutePostType.RIDE_OFFER && it.status == CommutePostStatus.ACTIVE }
        val activeOfferUi = activeOfferPost?.let { post ->
            val offer = post.details as? CommutePostDetails.Offer
            if (offer != null) {
                val taken = offer.totalSeats - offer.availableSeats
                ActiveOfferUi(
                    overline = "Active offer",
                    title = "${post.pickup.title} → ${post.dropOff.title}",
                    totalSeats = offer.totalSeats,
                    takenSeats = taken,
                    seatsLine = "$taken riders · ${offer.availableSeats} seat(s) open",
                )
            } else null
        }

        val myPostUis = posts.map { post ->
            val isOffer = post.type == CommutePostType.RIDE_OFFER
            val title = "${post.pickup.title} → ${post.dropOff.title}"
            val scheduleLine = "${formatDaysLine(post.schedule.days)} · ${post.schedule.departureFrom.formatAmPm()}–${post.schedule.departureTo.formatAmPm()}"
            val detailLine = when (val d = post.details) {
                is CommutePostDetails.Offer -> "${d.availableSeats} of ${d.totalSeats} seats open"
                is CommutePostDetails.Request -> "Needs ${d.seatsNeeded} seat${if (d.seatsNeeded > 1) "s" else ""}"
            }
            val syncUi = when (post.syncStatus) {
                SyncStatus.SYNCED -> PostSyncUi.Synced
                SyncStatus.PENDING -> PostSyncUi.Pending
                SyncStatus.FAILED -> PostSyncUi.Failed
                SyncStatus.CONFLICT -> PostSyncUi.Conflict
            }

            MyPostUi(
                id = post.id,
                isOffer = isOffer,
                title = title,
                scheduleLine = scheduleLine,
                detailLine = detailLine,
                isPaused = post.status == CommutePostStatus.PAUSED,
                sync = syncUi,
            )
        }

        setState {
            copy(
                activeOffer = activeOfferUi,
                myPosts = myPostUis,
            )
        }
    }

    override fun onIntent(intent: MyRidesUiIntent) {
        when (intent) {
            is MyRidesUiIntent.ApproveClicked -> {
                // TODO(feature-seat-request): server-authoritative approve
            }
            is MyRidesUiIntent.DeclineClicked -> {
                // TODO(feature-seat-request): server-authoritative decline
            }
            is MyRidesUiIntent.MessageClicked -> {
                sendEffect(MyRidesUiEffect.OpenChat(intent.id))
            }
            MyRidesUiIntent.PostRouteClicked -> {
                sendEffect(MyRidesUiEffect.OpenCreatePost)
            }
            is MyRidesUiIntent.PauseClicked -> {
                viewModelScope.launch { commutePostRepository.setStatus(intent.id, CommutePostStatus.PAUSED) }
            }
            is MyRidesUiIntent.ResumeClicked -> {
                viewModelScope.launch { commutePostRepository.setStatus(intent.id, CommutePostStatus.ACTIVE) }
            }
            is MyRidesUiIntent.DeleteClicked -> {
                setState { copy(confirmDeleteId = intent.id) }
            }
            MyRidesUiIntent.DeleteConfirmed -> {
                val deleteId = currentState.confirmDeleteId
                if (deleteId != null) {
                    setState { copy(confirmDeleteId = null) }
                    viewModelScope.launch { commutePostRepository.deletePost(deleteId) }
                }
            }
            MyRidesUiIntent.DeleteDismissed -> {
                setState { copy(confirmDeleteId = null) }
            }
            is MyRidesUiIntent.RetrySync -> {
                viewModelScope.launch { syncRepository.retryFailed(intent.id) }
            }
        }
    }
}

fun formatDaysLine(days: Set<DayOfWeek>): String {
    if (days.isEmpty()) return ""
    if (days.size == 7) return "Every day"
    val weekdays = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    )
    if (days == weekdays) return "Mon–Fri"
    val weekend = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
    if (days == weekend) return "Weekends"

    val sorted = days.sortedBy { it.ordinal }
    val names = sorted.map { d ->
        d.name.lowercase().take(3).replaceFirstChar { it.uppercase() }
    }
    return names.joinToString(", ")
}
