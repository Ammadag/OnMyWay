package org.onmyway.project.push

import android.content.Intent

/** Keys the server puts in the notification data (see supabase/README.md, push). */
private val NOTIFICATION_KEYS = listOf("type", "room_id", "request_id", "post_id", "booking_id")

/** Notification data carried by a launch intent, or null if this intent did not come from a notification. */
fun Intent.notificationData(): Map<String, String?>? {
    val extras = extras ?: return null
    if (!extras.containsKey("type")) return null
    return NOTIFICATION_KEYS.associateWith { extras.getString(it) }
}
