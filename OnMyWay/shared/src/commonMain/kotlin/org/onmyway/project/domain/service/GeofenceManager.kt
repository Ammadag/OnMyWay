package org.onmyway.project.domain.service

import org.onmyway.project.core.common.GeoPoint

data class GeofenceRequest(val id: String, val center: GeoPoint, val radiusMeters: Float)

interface GeofenceManager {
    suspend fun register(request: GeofenceRequest)
    suspend fun clear(id: String)
    suspend fun clearAll()
}
