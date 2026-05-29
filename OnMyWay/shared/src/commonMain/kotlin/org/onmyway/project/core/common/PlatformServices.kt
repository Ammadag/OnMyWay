package org.onmyway.project.core.common

import org.onmyway.project.core.common.GeoPoint

expect class LocationService {
    suspend fun getCurrentLocation(): GeoPoint
}

expect class NotificationService {
    suspend fun getPushToken(): String?
}

expect class PlatformAuthService {
    suspend fun signInWithGoogle(): String // Token
    suspend fun signInWithApple(): String? // Token
}

expect class FilePickerService {
    suspend fun pickImage(): String? // Path or URI
    suspend fun pickDocument(): String? // Path or URI
}

data class GeofenceRequest(
    val id: String,
    val center: GeoPoint,
    val radiusMeters: Float
)

expect class GeofenceService {
    suspend fun registerGeofence(request: GeofenceRequest)
    suspend fun clearGeofence(id: String)
    suspend fun clearAllGeofences()
}
