package org.onmyway.project

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import org.onmyway.project.core.common.GeoPoint
import org.onmyway.project.domain.model.CommutePostType
import org.onmyway.project.domain.model.FeedFilter

class FeedFilterTest {
    @Test
    fun sameFilterProducesSameKey() {
        val filter1 = FeedFilter(
            type = CommutePostType.RIDE_OFFER,
            pickupNear = GeoPoint(33.6844, 73.0479),
            pickupRadiusMeters = 5000,
            dropOffNear = GeoPoint(33.7294, 73.0931),
            dropOffRadiusMeters = 5000,
            departureAround = LocalTime(8, 0),
            days = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY),
        )
        val filter2 = FeedFilter(
            type = CommutePostType.RIDE_OFFER,
            pickupNear = GeoPoint(33.6844, 73.0479),
            pickupRadiusMeters = 5000,
            dropOffNear = GeoPoint(33.7294, 73.0931),
            dropOffRadiusMeters = 5000,
            departureAround = LocalTime(8, 0),
            days = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY),
        )
        assertEquals(filter1.cacheKey(), filter2.cacheKey())
    }

    @Test
    fun smallGpsJitterProducesSameKey() {
        val filter1 = FeedFilter(
            type = CommutePostType.RIDE_OFFER,
            pickupNear = GeoPoint(33.68441, 73.04791),
            pickupRadiusMeters = 5000,
            dropOffNear = null,
            dropOffRadiusMeters = null,
            departureAround = null,
            days = setOf(DayOfWeek.MONDAY),
        )
        val filter2 = FeedFilter(
            type = CommutePostType.RIDE_OFFER,
            pickupNear = GeoPoint(33.68442, 73.04792),
            pickupRadiusMeters = 5000,
            dropOffNear = null,
            dropOffRadiusMeters = null,
            departureAround = null,
            days = setOf(DayOfWeek.MONDAY),
        )
        assertEquals(filter1.cacheKey(), filter2.cacheKey())
    }

    @Test
    fun differentDaysProduceDifferentKeys() {
        val filter1 = FeedFilter(
            type = CommutePostType.RIDE_OFFER,
            pickupNear = GeoPoint(33.684, 73.048),
            pickupRadiusMeters = 5000,
            dropOffNear = null,
            dropOffRadiusMeters = null,
            departureAround = null,
            days = setOf(DayOfWeek.MONDAY),
        )
        val filter2 = FeedFilter(
            type = CommutePostType.RIDE_OFFER,
            pickupNear = GeoPoint(33.684, 73.048),
            pickupRadiusMeters = 5000,
            dropOffNear = null,
            dropOffRadiusMeters = null,
            departureAround = null,
            days = setOf(DayOfWeek.TUESDAY),
        )
        assertNotEquals(filter1.cacheKey(), filter2.cacheKey())
    }
}
