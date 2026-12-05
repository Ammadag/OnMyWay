package org.onmyway.project.data.remote

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import org.onmyway.project.data.local.dao.MyCommutePostWithDetails
import org.onmyway.project.data.local.entity.MyCommutePostEntity
import org.onmyway.project.data.local.entity.MyRideOfferDetailsEntity
import org.onmyway.project.data.local.entity.MyRideRequestDetailsEntity
import org.onmyway.project.domain.model.CommutePostStatus
import org.onmyway.project.domain.model.CommutePostType
import org.onmyway.project.domain.model.PostVisibility
import org.onmyway.project.domain.model.SyncStatus

class CommutePostPayloadTest {

    private val now = Instant.fromEpochMilliseconds(1000000L)

    @Test
    fun offerPayloadHasCorrectKeysAndMonToFriMask31() {
        val post = MyCommutePostEntity(
            id = "p1",
            ownerId = "u1",
            postType = CommutePostType.RIDE_OFFER,
            pickupTitle = "Jinnah Garden",
            pickupLat = 33.5465,
            pickupLng = 73.1585,
            dropOffTitle = "Blue Area",
            dropOffLat = 33.7009,
            dropOffLng = 73.0387,
            departureFrom = LocalTime(8, 5),
            departureTo = LocalTime(8, 15),
            commuteDays = setOf(
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY,
            ),
            timeZoneId = "Asia/Karachi",
            note = null,
            visibility = PostVisibility.PUBLIC,
            status = CommutePostStatus.ACTIVE,
            syncStatus = SyncStatus.PENDING,
            version = 0L,
            createdAt = now,
            updatedAt = now,
            lastSyncedAt = null,
            deletedAt = null,
        )
        val offer = MyRideOfferDetailsEntity(
            postId = "p1",
            vehicleId = null,
            totalSeats = 3,
            availableSeats = 3,
            fuelShareSuggestionPkr = 300L,
            pickupRadiusMeters = 500,
            dropOffRadiusMeters = 500,
            acAvailable = true,
            smokingAllowed = false,
        )
        val withDetails = MyCommutePostWithDetails(post, offer, null)

        val json = withDetails.toPayloadJsonObject()

        assertEquals("p1", json["id"]?.jsonPrimitive?.content)
        assertEquals("ride_offer", json["post_type"]?.jsonPrimitive?.content)
        assertEquals("active", json["status"]?.jsonPrimitive?.content)
        assertEquals("public", json["visibility"]?.jsonPrimitive?.content)
        assertEquals("08:05", json["departure_from"]?.jsonPrimitive?.content)
        assertEquals("08:15", json["departure_to"]?.jsonPrimitive?.content)
        assertEquals(31, json["commute_days"]?.jsonPrimitive?.int)
        assertFalse(json.containsKey("note"))

        val offerObj = json["offer"]?.jsonObject
        assertTrue(offerObj != null)
        assertEquals(3, offerObj["total_seats"]?.jsonPrimitive?.int)
        assertEquals(300L, offerObj["fuel_share_suggestion_pkr"]?.jsonPrimitive?.content?.toLong())
        assertFalse(offerObj.containsKey("vehicle_id"))
    }

    @Test
    fun requestPayloadOmitsNullsAndFormatsTime() {
        val post = MyCommutePostEntity(
            id = "p2",
            ownerId = "u1",
            postType = CommutePostType.RIDE_REQUEST,
            pickupTitle = "PWD",
            pickupLat = 33.5730,
            pickupLng = 73.1440,
            dropOffTitle = "Blue Area",
            dropOffLat = 33.7009,
            dropOffLng = 73.0387,
            departureFrom = LocalTime(8, 0),
            departureTo = LocalTime(8, 15),
            commuteDays = setOf(DayOfWeek.MONDAY),
            timeZoneId = "Asia/Karachi",
            note = "Prefer non-smoker",
            visibility = PostVisibility.PUBLIC,
            status = CommutePostStatus.PAUSED,
            syncStatus = SyncStatus.PENDING,
            version = 1L,
            createdAt = now,
            updatedAt = now,
            lastSyncedAt = null,
            deletedAt = null,
        )
        val request = MyRideRequestDetailsEntity(
            postId = "p2",
            seatsNeeded = 1,
            budgetMinPkr = null,
            budgetMaxPkr = 300L,
            latestArrival = LocalTime(9, 0),
            canWalkToPickup = true,
        )
        val withDetails = MyCommutePostWithDetails(post, null, request)

        val json = withDetails.toPayloadJsonObject()

        assertEquals("ride_request", json["post_type"]?.jsonPrimitive?.content)
        assertEquals("paused", json["status"]?.jsonPrimitive?.content)
        assertEquals("Prefer non-smoker", json["note"]?.jsonPrimitive?.content)

        val reqObj = json["request"]?.jsonObject
        assertTrue(reqObj != null)
        assertEquals(1, reqObj["seats_needed"]?.jsonPrimitive?.int)
        assertEquals("09:00", reqObj["latest_arrival"]?.jsonPrimitive?.content)
        assertFalse(reqObj.containsKey("budget_min_pkr"))
        assertEquals(300L, reqObj["budget_max_pkr"]?.jsonPrimitive?.content?.toLong())
    }
}
