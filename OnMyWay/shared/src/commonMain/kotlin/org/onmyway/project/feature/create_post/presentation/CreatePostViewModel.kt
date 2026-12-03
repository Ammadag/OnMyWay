package org.onmyway.project.feature.create_post.presentation

import org.onmyway.project.core.presentation.MviViewModel

class CreatePostViewModel : MviViewModel<CreatePostUiState, CreatePostUiIntent, CreatePostUiEffect>(CreatePostUiState()) {

    override fun onIntent(intent: CreatePostUiIntent) {
        when (intent) {
            is CreatePostUiIntent.KindSelected -> setState { copy(kind = intent.kind) }
            is CreatePostUiIntent.PickupChanged -> setState {
                copy(pickup = intent.value, errors = errors - "pickup")
            }
            is CreatePostUiIntent.DropOffChanged -> setState {
                copy(dropOff = intent.value, errors = errors - "dropOff")
            }
            is CreatePostUiIntent.LeaveWindowChanged -> setState {
                copy(leaveWindow = intent.value, errors = errors - "leaveWindow")
            }
            is CreatePostUiIntent.ArriveByChanged -> setState { copy(arriveBy = intent.value) }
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
            is CreatePostUiIntent.FuelShareChanged -> setState { copy(fuelShare = intent.value) }
            CreatePostUiIntent.SeatsNeededDecrement -> setState {
                copy(seatsNeeded = (seatsNeeded - 1).coerceAtLeast(1))
            }
            CreatePostUiIntent.SeatsNeededIncrement -> setState {
                copy(seatsNeeded = (seatsNeeded + 1).coerceAtMost(4))
            }
            is CreatePostUiIntent.BudgetChanged -> setState { copy(budget = intent.value) }
            CreatePostUiIntent.CloseClicked -> sendEffect(CreatePostUiEffect.Close)
            CreatePostUiIntent.PublishClicked -> publish()
        }
    }

    private fun publish() {
        val newErrors = mutableMapOf<String, String>()
        if (currentState.pickup.isBlank()) newErrors["pickup"] = "Add a pickup area"
        if (currentState.dropOff.isBlank()) newErrors["dropOff"] = "Add a drop-off area"
        if (currentState.leaveWindow.isBlank()) newErrors["leaveWindow"] = "Add a departure time"
        if (currentState.days.isEmpty()) newErrors["days"] = "Pick at least one day"

        if (newErrors.isNotEmpty()) {
            setState { copy(errors = newErrors) }
        } else {
            // TODO(feature-create-post): map to CommutePostDraft and call CommutePostRepository.createPost
        }
    }
}
