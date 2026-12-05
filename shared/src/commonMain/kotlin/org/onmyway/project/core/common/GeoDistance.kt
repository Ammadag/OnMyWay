package org.onmyway.project.core.common

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Calculates haversine distance in meters between two coordinates. Earth radius = 6,371,000 m. */
fun distanceMeters(a: GeoPoint, b: GeoPoint): Double {
    val earthRadius = 6_371_000.0
    fun toRadians(deg: Double): Double = deg * PI / 180.0

    val lat1Rad = toRadians(a.latitude)
    val lat2Rad = toRadians(b.latitude)
    val dLat = toRadians(b.latitude - a.latitude)
    val dLng = toRadians(b.longitude - a.longitude)

    val sinDLat = sin(dLat / 2.0)
    val sinDLng = sin(dLng / 2.0)

    val valA = sinDLat * sinDLat + cos(lat1Rad) * cos(lat2Rad) * sinDLng * sinDLng
    val c = 2 * atan2(sqrt(valA), sqrt(1.0 - valA))
    return earthRadius * c
}
