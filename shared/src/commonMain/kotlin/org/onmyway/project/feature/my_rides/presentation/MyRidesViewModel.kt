package org.onmyway.project.feature.my_rides.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.designsystem.components.AvatarTone
import org.onmyway.project.core.designsystem.components.PillTone
import org.onmyway.project.core.presentation.MviViewModel
import org.onmyway.project.core.presentation.daysLabel
import org.onmyway.project.core.presentation.formatWindow
import org.onmyway.project.core.presentation.initialsOf
import org.onmyway.project.core.presentation.routeTitle
import org.onmyway.project.core.presentation.toUserMessage
import org.onmyway.project.domain.model.Booking
import org.onmyway.project.domain.model.BookingStatus
import org.onmyway.project.domain.model.CommutePost
import org.onmyway.project.domain.model.CommutePostDetails
import org.onmyway.project.domain.model.CommutePostStatus
import org.onmyway.project.domain.model.CommutePostType
import org.onmyway.project.domain.model.SeatRequest
import org.onmyway.project.domain.model.SeatRequestStatus
import org.onmyway.project.domain.model.SyncStatus
import org.onmyway.project.domain.repository.BookingRepository
import org.onmyway.project.domain.repository.ChatRepository
import org.onmyway.project.domain.repository.CommutePostRepository
import org.onmyway.project.domain.repository.SafetyRepository
import org.onmyway.project.domain.repository.SeatRequestRepository
import org.onmyway.project.domain.repository.SyncRepository

class MyRidesViewModel(
    private val commutePostRepository: CommutePostRepository,
    private val syncRepository: SyncRepository,
    private val seatRequestRepository: SeatRequestRepository,
    private val bookingRepository: BookingRepository,
    private val chatRepository: ChatRepository,
    private val safetyRepository: SafetyRepository,
    private val clock: Clock = Clock.System,
) : MviViewModel<MyRidesUiState, MyRidesUiIntent, MyRidesUiEffect>(MyRidesUiState()) {

    private var currentMyPosts: List<CommutePost> = emptyList()

    init {
        viewModelScope.launch {
            commutePostRepository.observeMyPosts().distinctUntilChanged().collectLatest { posts ->
                currentMyPosts = posts
                updatePostsState(posts)
            }
        }

        viewModelScope.launch {
            seatRequestRepository.observeIncoming().distinctUntilChanged().collectLatest { incoming ->
                updateIncomingRequestsState(incoming)
            }
        }

        viewModelScope.launch {
            seatRequestRepository.observeOutgoing().distinctUntilChanged().collectLatest { outgoing ->
                updateOutgoingRequestsState(outgoing)
            }
        }

        viewModelScope.launch {
            bookingRepository.observeMyBookings().distinctUntilChanged().collectLatest { bookings ->
                updateBookingsState(bookings)
            }
        }

        viewModelScope.launch {
            commutePostRepository.refreshMyPosts()
            seatRequestRepository.refresh()
            bookingRepository.refresh()
        }
    }

    private fun updatePostsState(posts: List<CommutePost>) {
        val activeOfferPost = posts.firstOrNull { it.type == CommutePostType.RIDE_OFFER && it.status == CommutePostStatus.ACTIVE }
        val activeOfferUi = activeOfferPost?.let { post ->
            val offer = post.details as? CommutePostDetails.Offer
            if (offer != null) {
                val taken = offer.totalSeats - offer.availableSeats
                ActiveOfferUi(
                    overline = "YOUR OFFER · ${post.schedule.days.daysLabel()}",
                    title = routeTitle(post.pickup.title, post.dropOff.title),
                    totalSeats = offer.totalSeats,
                    takenSeats = taken,
                    seatsLine = "$taken riders · ${offer.availableSeats} seat(s) open",
                )
            } else null
        }

        val myPostUis = posts.map { post ->
            val isOffer = post.type == CommutePostType.RIDE_OFFER
            val title = routeTitle(post.pickup.title, post.dropOff.title)
            val scheduleLine = "${post.schedule.days.daysLabel()} · ${formatWindow(post.schedule.departureFrom, post.schedule.departureTo)}"
            val detailLine = when (val d = post.details) {
                is CommutePostDetails.Offer -> "${d.availableSeats} of ${d.totalSeats} seats open"
                is CommutePostDetails.Request -> "Needs ${d.seatsNeeded} seat${if (d.seatsNeeded > 1) "s" else ""}"
            }
            val syncUi = when (post.syncStatus) {
                SyncStatus.SYNCED -> PostSyncUi.Synced
                SyncStatus.PENDING -> PostSyncUi.Pending
                SyncStatus.FAILED -> PostSyncUi.Failed
                SyncStatus.CONFLICT -> PostSyncUi.Conflict
                SyncStatus.BLOCKED -> PostSyncUi.Failed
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

    private fun updateIncomingRequestsState(incoming: List<SeatRequest>) {
        val pendingIncoming = incoming.filter { it.status == SeatRequestStatus.PENDING }
        val requestUis = pendingIncoming.map { req ->
            val matchingPost = currentMyPosts.find { it.id == req.postId }
            val available = (matchingPost?.details as? CommutePostDetails.Offer)?.availableSeats ?: 0
            val warningMsg = if (req.seats > available) "Only $available seat(s) left" else null

            SeatRequestUi(
                id = req.id,
                initials = initialsOf(req.otherMember.displayName),
                tone = if (req.otherMember.id.hashCode() % 2 == 0) AvatarTone.Lime else AvatarTone.Violet,
                title = "${req.otherMember.displayName} · ${req.seats} seat(s)",
                subtitle = "${routeTitle(req.route.pickupTitle, req.route.dropOffTitle)} · ${formatWindow(req.route.schedule.departureFrom, req.route.schedule.departureTo)}",
                message = req.message,
                warning = warningMsg,
                canApprove = req.seats <= available,
            )
        }
        setState { copy(requests = requestUis) }
    }

    private fun updateOutgoingRequestsState(outgoing: List<SeatRequest>) {
        val now = clock.now()
        val recentOutgoing = outgoing.filter { now - it.createdAt <= 14.days }
        val outgoingUis = recentOutgoing.map { req ->
            val (statusStr, tone) = when (req.status) {
                SeatRequestStatus.PENDING -> "Waiting" to PillTone.VioletSoft
                SeatRequestStatus.APPROVED -> "Confirmed" to PillTone.Lime
                SeatRequestStatus.REJECTED -> "Declined" to PillTone.Neutral
                SeatRequestStatus.CANCELLED -> "Cancelled" to PillTone.Neutral
                SeatRequestStatus.EXPIRED -> "Expired" to PillTone.Neutral
            }
            val firstName = req.otherMember.displayName.trim().split(" ").firstOrNull() ?: req.otherMember.displayName
            val canCancel = !req.otherMember.deleted &&
                (req.status == SeatRequestStatus.PENDING || req.status == SeatRequestStatus.APPROVED)
            val owner = if (req.otherMember.deleted) "Deleted member" else firstName

            OutgoingRequestUi(
                id = req.id,
                title = "$owner's ride · ${req.seats} seat(s)",
                subtitle = "${routeTitle(req.route.pickupTitle, req.route.dropOffTitle)} · ${formatWindow(req.route.schedule.departureFrom, req.route.schedule.departureTo)}",
                statusText = statusStr,
                statusTone = tone,
                canCancel = canCancel,
                roomId = req.roomId.takeUnless { req.otherMember.deleted },
            )
        }
        setState { copy(outgoing = outgoingUis) }
    }

    private fun updateBookingsState(bookings: List<Booking>) {
        // Confirmed rides, plus rides whose other member deleted their account (kept 30 days on the
        // server so a lost item can still be reported).
        val shown = bookings.filter { it.status == BookingStatus.CONFIRMED || it.otherMember.deleted }
        val bookingUis = shown.map { b ->
            val deleted = b.otherMember.deleted
            val name = if (deleted) "a deleted member" else b.otherMember.displayName
            val titleStr = if (b.isHost) "Driving $name" else "Riding with $name"
            val windowStr = formatWindow(b.route.schedule.departureFrom, b.route.schedule.departureTo)
            val routeLine = "${routeTitle(b.route.pickupTitle, b.route.dropOffTitle)} · ${b.route.schedule.days.daysLabel()} · $windowStr"
            val subtitleStr = if (deleted) "$routeLine · They left OnMyWay" else routeLine

            BookingUi(
                id = b.id,
                title = titleStr,
                subtitle = subtitleStr,
                roomId = b.roomId.takeUnless { deleted },
                canCancel = !deleted && b.status == BookingStatus.CONFIRMED,
                otherDeleted = deleted,
            )
        }
        setState { copy(bookings = bookingUis) }
    }

    override fun onIntent(intent: MyRidesUiIntent) {
        when (intent) {
            is MyRidesUiIntent.ApproveClicked -> {
                viewModelScope.launch {
                    setState { copy(busyIds = busyIds + intent.id) }
                    when (val res = seatRequestRepository.approve(intent.id)) {
                        is AppResult.Success -> {
                            setState { copy(busyIds = busyIds - intent.id, message = "Seat confirmed.") }
                        }
                        is AppResult.Error -> {
                            setState { copy(busyIds = busyIds - intent.id, message = res.error.toUserMessage()) }
                        }
                    }
                }
            }
            is MyRidesUiIntent.DeclineClicked -> {
                viewModelScope.launch {
                    setState { copy(busyIds = busyIds + intent.id) }
                    when (val res = seatRequestRepository.reject(intent.id)) {
                        is AppResult.Success -> setState { copy(busyIds = busyIds - intent.id) }
                        is AppResult.Error -> setState { copy(busyIds = busyIds - intent.id, message = res.error.toUserMessage()) }
                    }
                }
            }
            is MyRidesUiIntent.CancelOutgoingClicked -> {
                viewModelScope.launch {
                    setState { copy(busyIds = busyIds + intent.id) }
                    when (val res = seatRequestRepository.cancel(intent.id)) {
                        is AppResult.Success -> setState { copy(busyIds = busyIds - intent.id) }
                        is AppResult.Error -> setState { copy(busyIds = busyIds - intent.id, message = res.error.toUserMessage()) }
                    }
                }
            }
            is MyRidesUiIntent.CancelBookingClicked -> {
                setState { copy(confirmCancelBookingId = intent.id) }
            }
            MyRidesUiIntent.CancelBookingConfirmed -> {
                val bId = currentState.confirmCancelBookingId
                if (bId != null) {
                    setState { copy(confirmCancelBookingId = null, busyIds = busyIds + bId) }
                    viewModelScope.launch {
                        when (val res = bookingRepository.cancel(bId)) {
                            is AppResult.Success -> setState { copy(busyIds = busyIds - bId) }
                            is AppResult.Error -> setState { copy(busyIds = busyIds - bId, message = res.error.toUserMessage()) }
                        }
                    }
                }
            }
            MyRidesUiIntent.CancelBookingDismissed -> setState { copy(confirmCancelBookingId = null) }
            is MyRidesUiIntent.MessageClicked -> {
                val req = currentState.requests.find { it.id == intent.id }
                if (req != null) {
                    viewModelScope.launch {
                        setState { copy(busyIds = busyIds + intent.id) }
                        when (val res = chatRepository.openRoomForRequest(intent.id)) {
                            is AppResult.Success -> {
                                setState { copy(busyIds = busyIds - intent.id) }
                                sendEffect(MyRidesUiEffect.OpenChat(res.data))
                            }
                            is AppResult.Error -> {
                                setState { copy(busyIds = busyIds - intent.id, message = res.error.toUserMessage()) }
                            }
                        }
                    }
                } else {
                    sendEffect(MyRidesUiEffect.OpenChat(intent.id))
                }
            }
            MyRidesUiIntent.PostRouteClicked -> sendEffect(MyRidesUiEffect.OpenCreatePost)
            is MyRidesUiIntent.EditClicked -> sendEffect(MyRidesUiEffect.OpenEditPost(intent.id))
            is MyRidesUiIntent.PauseClicked -> {
                viewModelScope.launch { commutePostRepository.setStatus(intent.id, CommutePostStatus.PAUSED) }
            }
            is MyRidesUiIntent.ResumeClicked -> {
                viewModelScope.launch { commutePostRepository.setStatus(intent.id, CommutePostStatus.ACTIVE) }
            }
            is MyRidesUiIntent.DeleteClicked -> setState { copy(confirmDeleteId = intent.id) }
            MyRidesUiIntent.DeleteConfirmed -> {
                val deleteId = currentState.confirmDeleteId
                if (deleteId != null) {
                    setState { copy(confirmDeleteId = null) }
                    viewModelScope.launch { commutePostRepository.deletePost(deleteId) }
                }
            }
            MyRidesUiIntent.DeleteDismissed -> setState { copy(confirmDeleteId = null) }
            is MyRidesUiIntent.RetrySync -> {
                viewModelScope.launch { syncRepository.retryFailed(intent.id) }
            }
            MyRidesUiIntent.MessageShown -> setState { copy(message = null) }
            is MyRidesUiIntent.LostItemClicked -> setState { copy(lostItem = LostItemUi(bookingId = intent.bookingId)) }
            is MyRidesUiIntent.LostItemTextChanged -> setState {
                copy(lostItem = lostItem?.copy(text = intent.text.take(LostItemUi.LOST_ITEM_MAX)))
            }
            MyRidesUiIntent.LostItemDismissed -> setState { if (lostItem?.sending == true) this else copy(lostItem = null) }
            MyRidesUiIntent.LostItemSubmitted -> {
                val form = currentState.lostItem
                if (form != null && form.canSend) {
                    setState { copy(lostItem = form.copy(sending = true)) }
                    viewModelScope.launch {
                        when (val res = safetyRepository.reportLostItem(form.bookingId, form.text)) {
                            is AppResult.Success -> setState {
                                copy(lostItem = null, message = "Sent. Our support team will contact you by email.")
                            }
                            is AppResult.Error -> setState {
                                copy(lostItem = lostItem?.copy(sending = false), message = res.error.toUserMessage())
                            }
                        }
                    }
                }
            }
        }
    }
}
