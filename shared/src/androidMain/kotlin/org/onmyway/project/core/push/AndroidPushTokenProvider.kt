package org.onmyway.project.core.push

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.suspendCancellableCoroutine
import org.onmyway.project.domain.service.PushTokenProvider
import kotlin.coroutines.resume

object ChatNotificationHistory {
    val histories = java.util.concurrent.ConcurrentHashMap<String, java.util.ArrayDeque<String>>()
}

/** Firebase Cloud Messaging token. Null when Firebase is not configured (no google-services.json). */
class AndroidPushTokenProvider(
    private val context: Context,
) : PushTokenProvider {
    override val platform: String = "android"

    override suspend fun currentToken(): String? {
        if (FirebaseApp.getApps(context).isEmpty()) return null
        return suspendCancellableCoroutine { cont ->
            FirebaseMessaging.getInstance().token
                .addOnSuccessListener { token -> if (cont.isActive) cont.resume(token?.takeIf { it.isNotBlank() }) }
                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
        }
    }

    override fun clearNotification(tag: String) {
        ChatNotificationHistory.histories.remove(tag)
        androidx.core.app.NotificationManagerCompat.from(context).cancel(tag, 0)
    }
}
