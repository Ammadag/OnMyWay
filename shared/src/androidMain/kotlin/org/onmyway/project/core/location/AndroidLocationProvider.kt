package org.onmyway.project.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import org.onmyway.project.core.common.AppError
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.common.GeoPoint
import org.onmyway.project.domain.service.LocationProvider

class AndroidLocationProvider(
    private val context: Context,
) : LocationProvider {

    @SuppressLint("MissingPermission")
    override suspend fun currentLocation(): AppResult<GeoPoint> {
        val permissionState = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (permissionState != PackageManager.PERMISSION_GRANTED) {
            return AppResult.Error(AppError.AccessDenied)
        }

        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val cts = CancellationTokenSource()

        return suspendCancellableCoroutine { cont ->
            fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        if (cont.isActive) cont.resume(AppResult.Success(GeoPoint(loc.latitude, loc.longitude)))
                    } else {
                        if (cont.isActive) cont.resume(AppResult.Error(AppError.Unknown("Location is null")))
                    }
                }
                .addOnFailureListener { e ->
                    if (cont.isActive) cont.resume(AppResult.Error(AppError.Unknown(e.message, e)))
                }

            cont.invokeOnCancellation {
                cts.cancel()
            }
        }
    }
}
