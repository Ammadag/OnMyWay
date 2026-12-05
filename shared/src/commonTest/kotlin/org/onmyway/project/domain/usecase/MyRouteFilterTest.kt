package org.onmyway.project.domain.usecase

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Instant
import org.onmyway.project.core.common.GeoPoint
import org.onmyway.project.domain.model.CommutePost
import org.onmyway.project.domain.model.CommutePostDetails
import org.onmyway.project.domain.model.CommutePostStatus
import org.onmyway.project.domain.model.CommutePostType
import org.onmyway.project.domain.model.CommuteSchedule
import org.onmyway.project.domain.model.Place
import org.onmyway.project.domain.model.PostVisibility
import org.onmyway.project.domain.model.SyncStatus

class MyRouteFilterTest {

    private val now = Instant.fromEpochMilliseconds(1000000L)

    @Test
    fun matchesOfferToRequestFilter() {
        val offerPost = CommutePost(
            id = "p1",
            ownerId = "u1",
            type = CommutePostType.RIDE_OFFER,
            pickup = Place("Jinnah Garden", GeoPoint(33.5, 73.1)),
            dropOff = Place("Blue Area", GeoPoint(33.7, 73.0)),
            schedule = CommuteSchedule(
                departureFrom = LocalTime(8, 0),
                departureTo = LocalTime(8, 15),
                days = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY),
                timeZoneId = "Asia/Karachi",
            ),
            note = null,
            visibility = PostVisibility.PUBLIC,
            status = CommutePostStatus.ACTIVE,
            details = CommutePostDetails.Offer(null, 3, 2, 300L, 500, 500, true, false),
            syncStatus = SyncStatus.SYNCED,
            createdAt = now,
            updatedAt = now,
        )

        val filter = myRouteFilter(offerPost)
        assertNotNull(filter)
        assertEquals(CommutePostType.RIDE_REQUEST, filter.type)
        assertEquals(GeoPoint(33.5, 73.1), filter.pickupNear)
        assertEquals(GeoPoint(33.7, 73.0), filter.dropOffNear)
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY), filter.days)
    }
}
