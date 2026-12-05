package org.onmyway.project.domain.service

import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.common.GeoPoint

interface LocationProvider {
    suspend fun currentLocation(): AppResult<GeoPoint>
}
