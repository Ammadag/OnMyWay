package org.onmyway.project.feature.my_rides.presentation

import org.onmyway.project.core.presentation.MviViewModel

class MyRidesViewModel : MviViewModel<MyRidesUiState, MyRidesUiIntent, MyRidesUiEffect>(MyRidesUiState()) {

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
        }
    }
}
