package org.onmyway.project.core.common

actual class LocationService {
    actual suspend fun getCurrentLocation(): GeoPoint = GeoPoint(0.0, 0.0)
}

actual class NotificationService {
    actual suspend fun getPushToken(): String? = null
}

actual class PlatformAuthService {
    actual suspend fun signInWithGoogle(): String = ""
    actual suspend fun signInWithApple(): String? = null
}

actual class FilePickerService {
    actual suspend fun pickImage(): String? = null
    actual suspend fun pickDocument(): String? = null
}

actual class GeofenceService {
    actual suspend fun registerGeofence(request: GeofenceRequest) {}
    actual suspend fun clearGeofence(id: String) {}
    actual suspend fun clearAllGeofences() {}
}
