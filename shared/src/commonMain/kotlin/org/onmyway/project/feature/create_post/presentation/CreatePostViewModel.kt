package org.onmyway.project.feature.create_post.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime
import org.onmyway.project.core.common.AppError
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.presentation.MviViewModel
import org.onmyway.project.domain.model.Area
import org.onmyway.project.domain.model.AreaKind
import org.onmyway.project.domain.model.CommutePostDetails
import org.onmyway.project.domain.model.CommutePostDraft
import org.onmyway.project.domain.model.CommutePostType
import org.onmyway.project.domain.model.CommuteSchedule
import org.onmyway.project.domain.model.Place
import org.onmyway.project.domain.model.PostVisibility
import org.onmyway.project.domain.model.VerificationKind
import org.onmyway.project.domain.model.VerificationStatus
import org.onmyway.project.domain.repository.AreaRepository
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.CommutePostRepository
import org.onmyway.project.domain.repository.ProfileRepository
import org.onmyway.project.domain.repository.VerificationRepository
import org.onmyway.project.domain.service.LocationProvider

class CreatePostViewModel(
    private val areaRepository: AreaRepository,
    private val commutePostRepository: CommutePostRepository,
    private val locationProvider: LocationProvider,
    private val authRepository: AuthRepository? = null,
    private val profileRepository: ProfileRepository? = null,
    private val verificationRepository: VerificationRepository? = null,
    val editPostId: String? = null,
) : MviViewModel<CreatePostUiState, CreatePostUiIntent, CreatePostUiEffect>(
    CreatePostUiState(isEditing = editPostId != null)
) {

    private var allAreas: List<Area> = emptyList()

    init {
        viewModelScope.launch {
            areaRepository.observeAreas().distinctUntilChanged().collectLatest { areas ->
                allAreas = areas
                updateFilteredAreas()
            }
        }
        viewModelScope.launch {
            areaRepository.refreshAreas()
        }

        if (verificationRepository != null && profileRepository != null && authRepository != null) {
            viewModelScope.launch { verificationRepository.refresh() }
            viewModelScope.launch {
                val me = authRepository.currentUserId()
                if (me != null) {
                    profileRepository.observeProfile(me).collectLatest { prof ->
                        val verifs = verificationRepository.verifications.value
                        val vehs = verificationRepository.vehicles.value
                        updateGatingState(prof, verifs, vehs)
                    }
                }
            }
            viewModelScope.launch {
                verificationRepository.verifications.collectLatest { verifs ->
                    val me = authRepository.currentUserId()
                    val prof = if (me != null) profileRepository.observeProfile(me).firstOrNull() else null
                    val vehs = verificationRepository.vehicles.value
                    updateGatingState(prof, verifs, vehs)
                }
            }
            viewModelScope.launch {
                verificationRepository.vehicles.collectLatest { vehs ->
                    val me = authRepository.currentUserId()
                    val prof = if (me != null) profileRepository.observeProfile(me).firstOrNull() else null
                    val verifs = verificationRepository.verifications.value
                    updateGatingState(prof, verifs, vehs)
                }
            }
        }

        if (editPostId != null) {
            viewModelScope.launch {
                val post = commutePostRepository.observeMyPost(editPostId).firstOrNull()
                if (post != null) {
                    val kindEnum = if (post.type == CommutePostType.RIDE_OFFER) PostKind.Offer else PostKind.Request
                    val pickupArea = allAreas.find { it.name.equals(post.pickup.title, ignoreCase = true) }
                        ?: Area("custom:${post.pickup.title}", post.pickup.title, "Custom", post.pickup.point, AreaKind.NEIGHBOURHOOD)
                    val dropOffArea = allAreas.find { it.name.equals(post.dropOff.title, ignoreCase = true) }
                        ?: Area("custom:${post.dropOff.title}", post.dropOff.title, "Custom", post.dropOff.point, AreaKind.OFFICE_HUB)

                    var seatsOff = 3
                    var fuelPkr = ""
                    var seatsNeed = 1
                    var minB = ""
                    var maxB = ""
                    var latestArr: LocalTime? = null

                    when (val d = post.details) {
                        is CommutePostDetails.Offer -> {
                            seatsOff = d.totalSeats
                            fuelPkr = d.fuelShareSuggestionPkr?.toString() ?: ""
                        }
                        is CommutePostDetails.Request -> {
                            seatsNeed = d.seatsNeeded
                            minB = d.budgetMinPkr?.toString() ?: ""
                            maxB = d.budgetMaxPkr?.toString() ?: ""
                            latestArr = d.latestArrival
                        }
                    }

                    setState {
                        copy(
                            kind = kindEnum,
                            pickup = pickupArea,
                            dropOff = dropOffArea,
                            departFrom = post.schedule.departureFrom,
                            departTo = post.schedule.departureTo,
                            arriveBy = latestArr,
                            days = post.schedule.days,
                            seatsOffered = seatsOff,
                            fuelSharePkr = fuelPkr,
                            seatsNeeded = seatsNeed,
                            budgetMinPkr = minB,
                            budgetMaxPkr = maxB,
                        )
                    }
                }
            }
        }
    }

    private fun updateGatingState(
        profile: org.onmyway.project.domain.model.Profile?,
        verifications: List<org.onmyway.project.domain.model.Verification>,
        vehicles: List<org.onmyway.project.domain.model.Vehicle>
    ) {
        val cnicV = profile?.cnicStatus == VerificationStatus.APPROVED || verifications.any { it.kind == VerificationKind.CNIC && it.status == VerificationStatus.APPROVED }
        val licenceV = profile?.licenceVerified == true || verifications.any { it.kind == VerificationKind.LICENCE && it.status == VerificationStatus.APPROVED }
        val carV = profile?.canOfferRides == true || vehicles.any { it.isVerified } || verifications.any { it.kind == VerificationKind.VEHICLE && it.status == VerificationStatus.APPROVED }

        val cnicRev = verifications.any { it.kind == VerificationKind.CNIC && (it.status == VerificationStatus.SUBMITTED || it.status == VerificationStatus.UNDER_REVIEW) }
        val licenceRev = verifications.any { it.kind == VerificationKind.LICENCE && (it.status == VerificationStatus.SUBMITTED || it.status == VerificationStatus.UNDER_REVIEW) }
        val carRev = verifications.any { it.kind == VerificationKind.VEHICLE && (it.status == VerificationStatus.SUBMITTED || it.status == VerificationStatus.UNDER_REVIEW) }

        val canOff = cnicV && licenceV && carV

        setState {
            copy(
                canOffer = canOff,
                cnicVerified = cnicV,
                licenceVerified = licenceV,
                carVerified = carV,
                cnicInReview = cnicRev,
                licenceInReview = licenceRev,
                carInReview = carRev,
            )
        }
    }

    private fun updateFilteredAreas() {
        val query = currentState.areaQuery.trim()
        val filtered = if (query.isBlank()) {
            allAreas
        } else {
            allAreas.filter {
                it.name.contains(query, ignoreCase = true) || it.city.contains(query, ignoreCase = true)
            }
        }
        val uis = filtered.map { AreaUi(it.id, it.name, it.city, it.point) }
        setState { copy(areas = uis) }
    }

    override fun onIntent(intent: CreatePostUiIntent) {
        when (intent) {
            is CreatePostUiIntent.KindSelected -> {
                if (!currentState.isEditing) {
                    if (intent.kind == PostKind.Offer && !currentState.canOffer) {
                        setState { copy(showOfferGatingSheet = true) }
                    } else {
                        setState { copy(kind = intent.kind, errors = emptyMap()) }
                    }
                }
            }
            CreatePostUiIntent.DismissOfferGating -> setState { copy(showOfferGatingSheet = false) }
            CreatePostUiIntent.OpenVerificationClicked -> {
                setState { copy(showOfferGatingSheet = false) }
                sendEffect(CreatePostUiEffect.OpenVerification)
            }
            is CreatePostUiIntent.AreaPickerOpened -> {
                setState { copy(areaPicker = intent.target, areaQuery = "") }
                updateFilteredAreas()
            }
            CreatePostUiIntent.AreaPickerClosed -> setState { copy(areaPicker = null) }
            is CreatePostUiIntent.AreaQueryChanged -> {
                setState { copy(areaQuery = intent.query) }
                updateFilteredAreas()
            }
            is CreatePostUiIntent.AreaPicked -> {
                val targetArea = allAreas.firstOrNull { it.id == intent.areaId }
                if (targetArea != null) {
                    when (currentState.areaPicker) {
                        AreaPickerTarget.Pickup -> setState {
                            copy(
                                pickup = targetArea,
                                areaPicker = null,
                                errors = errors - "pickup" - "sameArea",
                            )
                        }
                        AreaPickerTarget.DropOff -> setState {
                            copy(
                                dropOff = targetArea,
                                areaPicker = null,
                                errors = errors - "dropOff" - "sameArea",
                            )
                        }
                        null -> {}
                    }
                }
            }
            CreatePostUiIntent.UseMyLocationClicked -> {
                viewModelScope.launch {
                    when (val locRes = locationProvider.currentLocation()) {
                        is AppResult.Success -> {
                            val nearest = areaRepository.nearestArea(locRes.data, maxMeters = 3000)
                            if (nearest != null) {
                                when (currentState.areaPicker) {
                                    AreaPickerTarget.Pickup -> setState { copy(pickup = nearest, areaPicker = null, errors = errors - "pickup" - "sameArea") }
                                    AreaPickerTarget.DropOff -> setState { copy(dropOff = nearest, areaPicker = null, errors = errors - "dropOff" - "sameArea") }
                                    null -> {}
                                }
                            } else {
                                setState { copy(errorMessage = "No listed area near you. Please pick from the list.") }
                            }
                        }
                        is AppResult.Error -> {
                            val msg = if (locRes.error is AppError.AccessDenied) {
                                "Location is off. Pick your area from the list."
                            } else {
                                "Couldn't get location. Pick your area from the list."
                            }
                            setState { copy(errorMessage = msg) }
                        }
                    }
                }
            }
            is CreatePostUiIntent.TimeChipClicked -> setState { copy(timePicker = intent.target) }
            CreatePostUiIntent.TimePickerClosed -> setState { copy(timePicker = null) }
            is CreatePostUiIntent.TimePicked -> {
                when (currentState.timePicker) {
                    TimeTarget.From -> setState {
                        copy(
                            departFrom = intent.time,
                            timePicker = null,
                            errors = errors - "departFrom" - "window",
                        )
                    }
                    TimeTarget.To -> setState {
                        copy(
                            departTo = intent.time,
                            timePicker = null,
                            errors = errors - "departTo" - "window",
                        )
                    }
                    TimeTarget.ArriveBy -> setState {
                        copy(arriveBy = intent.time, timePicker = null)
                    }
                    null -> {}
                }
            }
            is CreatePostUiIntent.DayToggled -> setState {
                val newDays = if (days.contains(intent.day)) days - intent.day else days + intent.day
                copy(days = newDays, errors = errors - "days")
            }
            CreatePostUiIntent.SeatsOfferedDecrement -> setState {
                copy(seatsOffered = (seatsOffered - 1).coerceAtLeast(1))
            }
            CreatePostUiIntent.SeatsOfferedIncrement -> setState {
                copy(seatsOffered = (seatsOffered + 1).coerceAtMost(6))
            }
            is CreatePostUiIntent.FuelShareChanged -> setState {
                copy(fuelSharePkr = intent.value.filter { it.isDigit() }.take(6))
            }
            CreatePostUiIntent.SeatsNeededDecrement -> setState {
                copy(seatsNeeded = (seatsNeeded - 1).coerceAtLeast(1))
            }
            CreatePostUiIntent.SeatsNeededIncrement -> setState {
                copy(seatsNeeded = (seatsNeeded + 1).coerceAtMost(4))
            }
            is CreatePostUiIntent.BudgetMinChanged -> setState {
                copy(
                    budgetMinPkr = intent.value.filter { it.isDigit() }.take(6),
                    errors = errors - "budget",
                )
            }
            is CreatePostUiIntent.BudgetMaxChanged -> setState {
                copy(
                    budgetMaxPkr = intent.value.filter { it.isDigit() }.take(6),
                    errors = errors - "budget",
                )
            }
            CreatePostUiIntent.CloseClicked -> sendEffect(CreatePostUiEffect.Close)
            CreatePostUiIntent.PublishClicked -> publish()
            CreatePostUiIntent.ErrorDismissed -> setState { copy(errorMessage = null) }
        }
    }

    private fun publish() {
        val state = currentState
        val newErrors = mutableMapOf<String, String>()

        if (state.pickup == null) newErrors["pickup"] = "Choose a pickup area"
        if (state.dropOff == null) newErrors["dropOff"] = "Choose a drop-off area"
        if (state.pickup != null && state.dropOff != null && state.pickup.id == state.dropOff.id) {
            newErrors["sameArea"] = "Pickup and drop-off must be different"
        }
        if (state.departFrom == null) newErrors["departFrom"] = "Pick a departure time"
        if (state.days.isEmpty()) newErrors["days"] = "Pick at least one day"

        val from = state.departFrom
        val to = state.departTo ?: from?.let { LocalTime.fromSecondOfDay((it.toSecondOfDay() + 900) % 86400) }

        if (from != null && to != null && to.toSecondOfDay() <= from.toSecondOfDay()) {
            newErrors["window"] = "The second time must be after the first"
        }

        val minBudget = state.budgetMinPkr.toLongOrNull()
        val maxBudget = state.budgetMaxPkr.toLongOrNull()
        if (minBudget != null && maxBudget != null && maxBudget < minBudget) {
            newErrors["budget"] = "Max must be at least the min"
        }

        if (newErrors.isNotEmpty()) {
            setState { copy(errors = newErrors) }
            return
        }

        val pickupArea = state.pickup!!
        val dropOffArea = state.dropOff!!

        val draftType = if (state.kind == PostKind.Offer) CommutePostType.RIDE_OFFER else CommutePostType.RIDE_REQUEST
        val fuelSharePkr = state.fuelSharePkr.toLongOrNull()

        val details: CommutePostDetails = if (state.kind == PostKind.Offer) {
            CommutePostDetails.Offer(
                vehicleId = null,
                totalSeats = state.seatsOffered,
                availableSeats = state.seatsOffered,
                fuelShareSuggestionPkr = fuelSharePkr,
                pickupRadiusMeters = 500,
                dropOffRadiusMeters = 500,
                acAvailable = true,
                smokingAllowed = false,
            )
        } else {
            CommutePostDetails.Request(
                seatsNeeded = state.seatsNeeded,
                budgetMinPkr = minBudget,
                budgetMaxPkr = maxBudget,
                latestArrival = state.arriveBy,
                canWalkToPickup = true,
            )
        }

        val draft = CommutePostDraft(
            type = draftType,
            pickup = Place(pickupArea.name, pickupArea.point),
            dropOff = Place(dropOffArea.name, dropOffArea.point),
            schedule = CommuteSchedule(
                departureFrom = from!!,
                departureTo = to!!,
                days = state.days,
                timeZoneId = "Asia/Karachi",
            ),
            note = null,
            visibility = PostVisibility.PUBLIC,
            details = details,
        )

        setState { copy(isPublishing = true, errorMessage = null) }

        viewModelScope.launch {
            val targetId = editPostId
            val result = if (targetId != null) {
                commutePostRepository.updatePost(targetId, draft)
            } else {
                commutePostRepository.createPost(draft)
            }

            when (result) {
                is AppResult.Success -> {
                    setState { copy(isPublishing = false) }
                    sendEffect(CreatePostUiEffect.Published)
                }
                is AppResult.Error -> {
                    val msg = if (targetId != null) "Couldn't save changes. Please try again." else "Couldn't create post. Please try again."
                    setState {
                        copy(
                            isPublishing = false,
                            errorMessage = msg,
                        )
                    }
                }
            }
        }
    }
}
