package org.onmyway.project.feature.find_ride.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import org.onmyway.project.core.common.AppError
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.presentation.MviViewModel
import org.onmyway.project.core.presentation.toPostRowUi
import org.onmyway.project.core.presentation.toUserMessage
import org.onmyway.project.domain.model.Area
import org.onmyway.project.domain.model.CommutePostType
import org.onmyway.project.domain.model.FeedFilter
import org.onmyway.project.domain.repository.AreaRepository
import org.onmyway.project.domain.repository.CommutePostRepository
import org.onmyway.project.domain.repository.MatchingRepository
import org.onmyway.project.domain.service.LocationProvider

@OptIn(FlowPreview::class)
class FindRideViewModel(
    private val areaRepository: AreaRepository,
    private val matchingRepository: MatchingRepository,
    private val commutePostRepository: CommutePostRepository,
    private val locationProvider: LocationProvider,
) : MviViewModel<FindRideUiState, FindRideUiIntent, FindRideUiEffect>(
    initialState = FindRideUiState()
) {
    private var allAreas: List<Area> = emptyList()
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            areaRepository.observeAreas().collectLatest { areas ->
                allAreas = areas
                updateOptions()
            }
        }

        viewModelScope.launch {
            commutePostRepository.observeMyPosts().collectLatest { myPosts ->
                val newestPost = myPosts.maxByOrNull { it.updatedAt }
                if (newestPost != null && currentState.from == null && currentState.to == null) {
                    val fromArea = allAreas.find { it.name.equals(newestPost.pickup.title, ignoreCase = true) }
                    val toArea = allAreas.find { it.name.equals(newestPost.dropOff.title, ignoreCase = true) }
                    if (fromArea != null || toArea != null) {
                        setState {
                            copy(
                                from = fromArea?.toFindAreaUi(),
                                to = toArea?.toFindAreaUi(),
                            )
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            uiState.map { state ->
                SearchKey(state.kind, state.from, state.to, state.days)
            }.distinctUntilChanged()
                .debounce(300.milliseconds)
                .collectLatest { key ->
                    val from = key.from
                    if (from != null) {
                        runSearch(key.kind, from, key.to, key.days)
                    } else {
                        setState { copy(results = emptyList(), searched = false, isLoading = false) }
                    }
                }
        }
    }

    private data class SearchKey(
        val kind: FindKind,
        val from: FindAreaUi?,
        val to: FindAreaUi?,
        val days: Set<kotlinx.datetime.DayOfWeek>
    )

    private fun runSearch(
        kind: FindKind,
        from: FindAreaUi,
        to: FindAreaUi?,
        days: Set<kotlinx.datetime.DayOfWeek>,
        force: Boolean = false,
    ) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            setState { copy(isLoading = true, message = null) }
            val postType = if (kind == FindKind.Offers) CommutePostType.RIDE_OFFER else CommutePostType.RIDE_REQUEST
            val filter = FeedFilter(
                type = postType,
                pickupNear = from.point,
                pickupRadiusMeters = 2500,
                dropOffNear = to?.point,
                dropOffRadiusMeters = 3000,
                departureAround = null,
                days = days,
            )

            launch {
                val refreshResult = matchingRepository.refreshFeed(filter, force = force)
                if (refreshResult is AppResult.Error) {
                    val userMsg = refreshResult.error.toUserMessage()
                    setState { copy(message = userMsg, showingSaved = results.isNotEmpty()) }
                }
            }

            matchingRepository.observeFeed(filter).collect { snapshot ->
                val mapped = snapshot.posts.map { it.toPostRowUi() }
                setState {
                    copy(
                        results = mapped,
                        searched = true,
                        isLoading = false,
                        showingSaved = snapshot.isStale && mapped.isNotEmpty(),
                    )
                }
            }
        }
    }

    override fun onIntent(intent: FindRideUiIntent) {
        when (intent) {
            FindRideUiIntent.BackClicked -> sendEffect(FindRideUiEffect.Back)
            is FindRideUiIntent.KindSelected -> setState { copy(kind = intent.kind) }
            is FindRideUiIntent.PickerOpened -> {
                setState { copy(picker = intent.target, query = "") }
                updateOptions()
            }
            FindRideUiIntent.PickerClosed -> setState { copy(picker = null, query = "") }
            is FindRideUiIntent.QueryChanged -> {
                setState { copy(query = intent.text) }
                updateOptions()
            }
            is FindRideUiIntent.AreaPicked -> {
                val area = allAreas.find { it.id == intent.id }?.toFindAreaUi()
                if (area != null) {
                    when (currentState.picker) {
                        FindTarget.From -> setState { copy(from = area, picker = null, query = "") }
                        FindTarget.To -> setState { copy(to = area, picker = null, query = "") }
                        null -> {}
                    }
                }
            }
            FindRideUiIntent.UseMyLocationClicked -> {
                viewModelScope.launch {
                    when (val locRes = locationProvider.currentLocation()) {
                        is AppResult.Success -> {
                            val nearest = areaRepository.nearestArea(locRes.data, maxMeters = 3000)
                            if (nearest != null) {
                                val areaUi = FindAreaUi(nearest.id, nearest.name, nearest.city, nearest.point)
                                when (currentState.picker) {
                                    FindTarget.From -> setState { copy(from = areaUi, picker = null, query = "") }
                                    FindTarget.To -> setState { copy(to = areaUi, picker = null, query = "") }
                                    null -> {}
                                }
                            } else {
                                setState { copy(message = "No listed area near you. Please pick from the list.") }
                            }
                        }
                        is AppResult.Error -> {
                            val msg = if (locRes.error is AppError.AccessDenied) {
                                "Location is off. Pick your area from the list."
                            } else {
                                "Couldn't get location. Pick your area from the list."
                            }
                            setState { copy(message = msg) }
                        }
                    }
                }
            }
            is FindRideUiIntent.DayToggled -> {
                val currentDays = currentState.days.toMutableSet()
                if (currentDays.contains(intent.day)) {
                    if (currentDays.size > 1) currentDays.remove(intent.day)
                } else {
                    currentDays.add(intent.day)
                }
                setState { copy(days = currentDays) }
            }
            FindRideUiIntent.SwapClicked -> {
                setState { copy(from = to, to = from) }
            }
            is FindRideUiIntent.ResultClicked -> sendEffect(FindRideUiEffect.OpenPost(intent.postId))
            FindRideUiIntent.RetryClicked -> {
                val from = currentState.from
                if (from != null) {
                    runSearch(currentState.kind, from, currentState.to, currentState.days, force = true)
                }
            }
            FindRideUiIntent.ScreenResumed -> {
                val from = currentState.from
                if (from != null && currentState.searched) {
                    runSearch(currentState.kind, from, currentState.to, currentState.days)
                }
            }
            FindRideUiIntent.MessageShown -> setState { copy(message = null) }
        }
    }

    private fun updateOptions() {
        val q = currentState.query.trim().lowercase()
        val filtered = if (q.isEmpty()) {
            allAreas
        } else {
            allAreas.filter { it.name.lowercase().contains(q) || it.city.lowercase().contains(q) }
        }
        setState { copy(options = filtered.map { it.toFindAreaUi() }) }
    }
}

private fun Area.toFindAreaUi(): FindAreaUi = FindAreaUi(id = id, name = name, city = city, point = point)
