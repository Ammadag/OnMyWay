package org.onmyway.project.feature.home.presentation

sealed interface TodayUiEffect {
    data class OpenChat(val roomId: String) : TodayUiEffect
    data object OpenChats : TodayUiEffect
    data class OpenPost(val postId: String) : TodayUiEffect
    data object OpenCreatePost : TodayUiEffect
    data object OpenFindRide : TodayUiEffect
}
