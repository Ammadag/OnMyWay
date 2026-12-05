package org.onmyway.project.feature.my_rides.presentation

sealed interface MyRidesUiEffect {
    data class OpenChat(val roomId: String) : MyRidesUiEffect
    data object OpenCreatePost : MyRidesUiEffect
    data class OpenEditPost(val id: String) : MyRidesUiEffect
}
