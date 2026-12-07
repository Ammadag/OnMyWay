package org.onmyway.project.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface Route {
    @Serializable
    data object Splash : Route

    @Serializable
    data object Auth : Route

    @Serializable
    data object Home : Route

    @Serializable
    data object CreatePost : Route

    @Serializable
    data object ChatList : Route

    @Serializable
    data object Profile : Route

    @Serializable
    data object VerificationCenter : Route

    @Serializable
    data object PhoneVerify : Route

    @Serializable
    data object ReviewQueue : Route

    @Serializable
    data object DeleteAccount : Route

    @Serializable
    data class PostDetail(val postId: String) : Route

    @Serializable
    data object MyRides : Route

    @Serializable
    data class ChatThread(val roomId: String) : Route

    @Serializable
    data object FindRide : Route

    @Serializable
    data class EditPost(val postId: String) : Route
}
