package org.onmyway.project.core.location

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLLocationAccuracyKilometer
import platform.CoreLocation.kCLAuthorizationStatusDenied
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLAuthorizationStatusRestricted
import platform.Foundation.NSError
import platform.darwin.NSObject
import kotlin.coroutines.resume
import org.onmyway.project.core.common.AppError
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.common.GeoPoint
import org.onmyway.project.domain.service.LocationProvider

@OptIn(ExperimentalForeignApi::class)
class IosLocationProvider : LocationProvider {
    private var holder: Pair<CLLocationManager, OneShotLocationDelegate>? = null

    override suspend fun currentLocation(): AppResult<GeoPoint> = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
            val manager = CLLocationManager()
            val delegate = OneShotLocationDelegate { result ->
                holder = null
                if (cont.isActive) cont.resume(result)
            }
            holder = manager to delegate
            manager.delegate = delegate
            manager.desiredAccuracy = kCLLocationAccuracyKilometer
            when (manager.authorizationStatus) {
                kCLAuthorizationStatusNotDetermined -> manager.requestWhenInUseAuthorization()
                kCLAuthorizationStatusDenied, kCLAuthorizationStatusRestricted -> cont.resume(AppResult.Error(AppError.AccessDenied))
                else -> manager.requestLocation()
            }
            cont.invokeOnCancellation { holder = null }
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private class OneShotLocationDelegate(
    val done: (AppResult<GeoPoint>) -> Unit
) : NSObject(), CLLocationManagerDelegateProtocol {
    private var executed = false

    private fun safeDone(result: AppResult<GeoPoint>) {
        if (!executed) {
            executed = true
            done(result)
        }
    }

    override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
        when (manager.authorizationStatus) {
            kCLAuthorizationStatusDenied, kCLAuthorizationStatusRestricted -> safeDone(AppResult.Error(AppError.AccessDenied))
            kCLAuthorizationStatusNotDetermined -> {}
            else -> manager.requestLocation()
        }
    }

    override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
        val loc = didUpdateLocations.lastOrNull() as? CLLocation
        if (loc == null) {
            safeDone(AppResult.Error(AppError.Unknown("no location")))
            return
        }
        loc.coordinate.useContents { safeDone(AppResult.Success(GeoPoint(latitude, longitude))) }
    }

    override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
        safeDone(AppResult.Error(AppError.Unknown(didFailWithError.localizedDescription)))
    }
}
