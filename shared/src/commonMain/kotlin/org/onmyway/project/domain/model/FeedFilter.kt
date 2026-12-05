package org.onmyway.project.domain.model

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.math.roundToLong
import org.onmyway.project.core.common.GeoPoint

data class FeedFilter(
    val type: CommutePostType?,
    val pickupNear: GeoPoint,
    val pickupRadiusMeters: Int,
    val dropOffNear: GeoPoint?,
    val dropOffRadiusMeters: Int?,
    val departureAround: LocalTime?,
    val days: Set<DayOfWeek>,
) {
    /** Stable key for caching. Coordinates rounded to ~100 m so tiny GPS jitter reuses the cache. */
    fun cacheKey(): String = buildString {
        append(type?.name ?: "ANY"); append('|')
        append(pickupNear.latitude.round3()); append(','); append(pickupNear.longitude.round3()); append('|')
        append(pickupRadiusMeters); append('|')
        append(dropOffNear?.let { "${it.latitude.round3()},${it.longitude.round3()}" } ?: "-"); append('|')
        append(dropOffRadiusMeters ?: "-"); append('|')
        append(departureAround?.toSecondOfDay() ?: "-"); append('|')
        append(days.sortedBy { it.ordinal }.joinToString(",") { it.ordinal.toString() })
    }
}

private fun Double.round3(): String = ((this * 1000).roundToLong() / 1000.0).toString()
