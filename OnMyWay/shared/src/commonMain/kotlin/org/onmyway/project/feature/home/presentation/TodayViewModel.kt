package org.onmyway.project.feature.home.presentation

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import org.onmyway.project.core.presentation.MviViewModel

class TodayViewModel : MviViewModel<TodayUiState, TodayUiIntent, TodayUiEffect>(
    initialState = TodayUiState(
        dateLabel = formatDateLabel(),
    )
) {
    override fun onIntent(intent: TodayUiIntent) {
        when (intent) {
            TodayUiIntent.NotificationsClicked -> {
                // TODO(feature-home): open notifications
            }
            TodayUiIntent.MessageDriverClicked -> {
                currentState.todayRide?.roomId?.let { sendEffect(TodayUiEffect.OpenChat(it)) }
            }
            TodayUiIntent.ArrivedClicked -> {
                setState { copy(arrivedSent = !arrivedSent) }
                // TODO(feature-home): notify driver via chat use case
            }
            TodayUiIntent.PostRouteClicked -> {
                sendEffect(TodayUiEffect.OpenCreatePost)
            }
            is TodayUiIntent.NearbyPostClicked -> {
                sendEffect(TodayUiEffect.OpenPost(intent.postId))
            }
            TodayUiIntent.FindRideClicked -> {
                // TODO(feature-home): find ride
            }
        }
    }
}

private fun formatDateLabel(): String {
    val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
    val dayName = now.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }
    val monthName = now.month.name.lowercase().replaceFirstChar { it.uppercase() }
    return "$dayName, ${now.dayOfMonth} $monthName"
}
