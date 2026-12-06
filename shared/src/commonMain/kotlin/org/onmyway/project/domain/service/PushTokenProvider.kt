package org.onmyway.project.domain.service

/** Gives this device's push token (Firebase on Android, APNs/Firebase on iOS once set up). */
interface PushTokenProvider {
    /** "android" or "ios" — sent to the server with the token. */
    val platform: String

    /** The current token, or null when push is not available on this device or not configured. */
    suspend fun currentToken(): String?

    fun clearNotification(tag: String) {}
}
