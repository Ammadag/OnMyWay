package org.onmyway.project

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant
import org.onmyway.project.core.common.GeoPoint
import org.onmyway.project.data.mapper.toDomain
import org.onmyway.project.data.mapper.toEntities
import org.onmyway.project.data.local.dao.MyCommutePostWithDetails
import org.onmyway.project.domain.model.CommutePostDetails
import org.onmyway.project.domain.model.CommutePostDraft
import org.onmyway.project.domain.model.CommutePostType
import org.onmyway.project.domain.model.CommuteSchedule
import org.onmyway.project.domain.model.Place
import org.onmyway.project.domain.model.PostVisibility

class CommutePostMapperTest {
    private val now = Instant.fromEpochMilliseconds(1700000000000L)

    @Test
    fun offerDraftToEntitiesAndBackToDomain() {
        val draft = CommutePostDraft(
            type = CommutePostType.RIDE_OFFER,
            pickup = Place("Jinnah Garden", GeoPoint(33.58, 73.15)),
            dropOff = Place("Blue Area", GeoPoint(33.71, 73.06)),
            schedule = CommuteSchedule(
                departureFrom = LocalTime(7, 30),
                departureTo = LocalTime(8, 0),
                days = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY),
            ),
            note = "Morning commute",
            visibility = PostVisibility.PUBLIC,
            details = CommutePostDetails.Offer(
                vehicleId = "v1",
                totalSeats = 4,
                availableSeats = 3,
                fuelShareSuggestionPkr = 200L,
                pickupRadiusMeters = 2000,
                dropOffRadiusMeters = 2000,
                acAvailable = true,
                smokingAllowed = false,
            ),
        )

        val (postEntity, offerEntity, requestEntity) = draft.toEntities("p1", "u1", now)
        assertNotNull(offerEntity)
        assertNull(requestEntity)

        val withDetails = MyCommutePostWithDetails(postEntity, offerEntity, null)
        val domain = withDetails.toDomain()

        assertEquals("p1", domain.id)
        assertEquals("u1", domain.ownerId)
        assertEquals(CommutePostType.RIDE_OFFER, domain.type)
        assertEquals("Jinnah Garden", domain.pickup.title)
        assertEquals("Blue Area", domain.dropOff.title)
        val offerDetails = domain.details as CommutePostDetails.Offer
        assertEquals(3, offerDetails.availableSeats)
        assertEquals(200L, offerDetails.fuelShareSuggestionPkr)
    }

    @Test
    fun requestDraftToEntitiesAndBackToDomain() {
        val draft = CommutePostDraft(
            type = CommutePostType.RIDE_REQUEST,
            pickup = Place("PWD", GeoPoint(33.58, 73.15)),
            dropOff = Place("Blue Area", GeoPoint(33.71, 73.06)),
            schedule = CommuteSchedule(
                departureFrom = LocalTime(8, 0),
                departureTo = LocalTime(8, 30),
                days = setOf(DayOfWeek.MONDAY),
            ),
            note = null,
            visibility = PostVisibility.PUBLIC,
            details = CommutePostDetails.Request(
                seatsNeeded = 1,
                budgetMinPkr = 150L,
                budgetMaxPkr = 250L,
                latestArrival = LocalTime(9, 0),
                canWalkToPickup = true,
            ),
        )

        val (postEntity, offerEntity, requestEntity) = draft.toEntities("p2", "u1", now)
        assertNull(offerEntity)
        assertNotNull(requestEntity)

        val withDetails = MyCommutePostWithDetails(postEntity, null, requestEntity)
        val domain = withDetails.toDomain()

        assertEquals("p2", domain.id)
        assertEquals(CommutePostType.RIDE_REQUEST, domain.type)
        val reqDetails = domain.details as CommutePostDetails.Request
        assertEquals(1, reqDetails.seatsNeeded)
        assertEquals(250L, reqDetails.budgetMaxPkr)
    }

    @Test
    fun mismatchedDraftThrowsException() {
        val draft = CommutePostDraft(
            type = CommutePostType.RIDE_OFFER,
            pickup = Place("PWD", GeoPoint(33.58, 73.15)),
            dropOff = Place("Blue Area", GeoPoint(33.71, 73.06)),
            schedule = CommuteSchedule(
                departureFrom = LocalTime(8, 0),
                departureTo = LocalTime(8, 30),
                days = setOf(DayOfWeek.MONDAY),
            ),
            note = null,
            visibility = PostVisibility.PUBLIC,
            details = CommutePostDetails.Request(
                seatsNeeded = 1,
                budgetMinPkr = null,
                budgetMaxPkr = null,
                latestArrival = null,
                canWalkToPickup = false,
            ),
        )

        assertFailsWith<IllegalArgumentException> {
            draft.toEntities("p3", "u1", now)
        }
    }
}
