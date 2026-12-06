package org.onmyway.project.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Where a tapped push notification should take the member. */
sealed interface NotificationTarget {
    data class Chat(val roomId: String) : NotificationTarget
    /** Seat requests and bookings live on My rides. */
    data object MyRides : NotificationTarget
    /** Verification approved or rejected. */
    data object Verification : NotificationTarget
}

/** Maps the notification's data payload (see supabase/README.md, push) to a screen. Null = just open the app. */
fun notificationTargetFrom(data: Map<String, String?>): NotificationTarget? = when (data["type"]) {
    "chat" -> data["room_id"]?.takeIf { it.isNotBlank() }?.let { NotificationTarget.Chat(it) }
    "seat_request", "booking" -> NotificationTarget.MyRides
    "verification" -> NotificationTarget.Verification
    else -> null
}

/**
 * Holds the screen a tapped notification asked for until the navigation graph is ready
 * and the member is signed in. Platforms call [open]; AppNavHost calls [consume].
 */
class NotificationRouter {
    private val _pending = MutableStateFlow<NotificationTarget?>(null)
    val pending: StateFlow<NotificationTarget?> = _pending.asStateFlow()

    fun open(data: Map<String, String?>) {
        notificationTargetFrom(data)?.let { _pending.value = it }
    }

    fun consume() {
        _pending.value = null
    }
}
