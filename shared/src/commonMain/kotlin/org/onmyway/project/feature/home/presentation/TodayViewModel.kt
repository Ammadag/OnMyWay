package org.onmyway.project.feature.home.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import org.onmyway.project.core.designsystem.components.AvatarTone
import org.onmyway.project.core.presentation.MviViewModel
import org.onmyway.project.core.presentation.formatClock
import org.onmyway.project.core.presentation.formatMinutesUntil
import org.onmyway.project.core.presentation.initialsOf
import org.onmyway.project.core.presentation.toPostRowUi
import org.onmyway.project.domain.model.Booking
import org.onmyway.project.domain.model.CommutePostStatus
import org.onmyway.project.domain.model.FeedFilter
import org.onmyway.project.domain.model.SessionState
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.BookingRepository
import org.onmyway.project.domain.repository.CommutePostRepository
import org.onmyway.project.domain.repository.MatchingRepository
import org.onmyway.project.domain.repository.ProfileRepository
import org.onmyway.project.domain.usecase.myRouteFilter

class TodayViewModel(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
    private val commutePostRepository: CommutePostRepository,
    private val matchingRepository: MatchingRepository,
    private val bookingRepository: BookingRepository,
    private val clock: Clock = Clock.System,
) : MviViewModel<TodayUiState, TodayUiIntent, TodayUiEffect>(
    initialState = TodayUiState(
        dateLabel = formatDateLabel(),
    )
) {
    private var myDisplayName: String = ""
    private var currentFeedFilter: FeedFilter? = null

    init {
        viewModelScope.launch {
            authRepository.session.collectLatest { session ->
                if (session is SessionState.SignedIn) {
                    val userId = session.userId
                    viewModelScope.launch { profileRepository.refreshProfile(userId) }
                    profileRepository.observeProfile(userId).distinctUntilChanged().collect { profile ->
                        if (profile != null) {
                            myDisplayName = profile.displayName
                            val firstName = profile.displayName.trim().split(" ").firstOrNull()
                            if (!firstName.isNullOrBlank()) {
                                setState { copy(greetingName = firstName) }
                            }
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
                    currentFeedFilter = null
                    setState { copy(nearby = emptyList()) }
                } else {
                    val filter = myRouteFilter(activePost)
                    currentFeedFilter = filter
                    viewModelScope.launch { matchingRepository.refreshFeed(filter) }
                    matchingRepository.observeFeed(filter).collect { snapshot ->
                        val rowUis = snapshot.posts.take(5).map { it.toPostRowUi() }
                        setState { copy(nearby = rowUis) }
                    }
                }
            }
        }

        viewModelScope.launch {
            bookingRepository.observeMyBookings().distinctUntilChanged().collectLatest { bookings ->
                updateBookingsUi(bookings)
            }
        }

        viewModelScope.launch {
            bookingRepository.refresh()
        }
    }

    private fun updateBookingsUi(bookings: List<Booking>) {
        val now = clock.now()
        val tz = TimeZone.currentSystemDefault()
        val weekUi = buildWeek(bookings, now, tz)
        val pick = selectTodayRide(bookings, now)

        val rideUi = if (pick != null && pick.bookings.isNotEmpty()) {
            val first = pick.bookings.first()
            val localNow = now.toLocalDateTime(tz)
            val nowMinutes = localNow.hour * 60 + localNow.minute
            val departFromMinutes = first.route.schedule.departureFrom.hour * 60 + first.route.schedule.departureFrom.minute
            val minutesUntil = (departFromMinutes - nowMinutes).toLong()

            if (!first.isHost) {
                // Passenger
                val driverVerified = first.otherMember.verified
                val driverLineStr = if (driverVerified) "${first.otherMember.displayName} · CNIC verified" else first.otherMember.displayName
                val carLineStr = if (first.vehicleMakeModel != null) {
                    "${first.vehicleMakeModel} · ${first.vehicleColor ?: ""}".trimEnd(' ', '·')
                } else {
                    "Car details in chat"
                }

                TodayRideUi(
                    leaveTime = first.route.schedule.departureFrom.formatClock(),
                    inLabel = formatMinutesUntil(minutesUntil),
                    pickupLabel = first.route.pickupTitle,
                    dropOffLabel = first.route.dropOffTitle,
                    arriveTime = "",
                    driverInitials = initialsOf(first.otherMember.displayName),
                    driverLine = driverLineStr,
                    carLine = carLineStr,
                    riders = emptyList(),
                    roomId = first.roomId ?: "",
                )
            } else {
                // Host
                val ridersList = pick.bookings.map {
                    initialsOf(it.otherMember.displayName) to AvatarTone.Violet
                }
                TodayRideUi(
                    leaveTime = first.route.schedule.departureFrom.formatClock(),
                    inLabel = formatMinutesUntil(minutesUntil),
                    pickupLabel = first.route.pickupTitle,
                    dropOffLabel = first.route.dropOffTitle,
                    arriveTime = "",
                    driverInitials = initialsOf(myDisplayName),
                    driverLine = "You're driving",
                    carLine = "${pick.bookings.size} rider(s) confirmed",
                    riders = ridersList,
                    roomId = pick.bookings.firstOrNull()?.roomId ?: "",
                )
            }
        } else {
            null
        }

        setState {
            copy(
                todayRide = rideUi,
                week = weekUi,
            )
        }
    }

    /** Re-fetches the route feed, bookings and own posts. Non-forced calls skip a feed that is still fresh. */
    private fun refresh(force: Boolean) {
        if (currentState.isRefreshing) return
        viewModelScope.launch {
            if (force) setState { copy(isRefreshing = true) }
            coroutineScope {
                currentFeedFilter?.let { filter -> launch { matchingRepository.refreshFeed(filter, force) } }
                launch { bookingRepository.refresh() }
                launch { commutePostRepository.refreshMyPosts() }
            }
            setState { copy(isRefreshing = false) }
        }
    }

    override fun onIntent(intent: TodayUiIntent) {
        when (intent) {
            is TodayUiIntent.Refresh -> refresh(intent.force)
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
