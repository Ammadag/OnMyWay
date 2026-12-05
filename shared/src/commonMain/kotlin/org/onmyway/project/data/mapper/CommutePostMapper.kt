package org.onmyway.project.data.mapper

import kotlinx.datetime.LocalTime
import kotlin.time.Instant
import org.onmyway.project.core.common.GeoPoint
import org.onmyway.project.core.database.RoomTypeConverters
import org.onmyway.project.data.local.dao.MyCommutePostWithDetails
import org.onmyway.project.data.local.entity.MyCommutePostEntity
import org.onmyway.project.data.local.entity.MyRideOfferDetailsEntity
import org.onmyway.project.data.local.entity.MyRideRequestDetailsEntity
import org.onmyway.project.data.remote.MyPostDto
import org.onmyway.project.domain.model.CommutePost
import org.onmyway.project.domain.model.CommutePostDetails
import org.onmyway.project.domain.model.CommutePostDraft
import org.onmyway.project.domain.model.CommutePostStatus
import org.onmyway.project.domain.model.CommutePostType
import org.onmyway.project.domain.model.CommuteSchedule
import org.onmyway.project.domain.model.Place
import org.onmyway.project.domain.model.PostVisibility
import org.onmyway.project.domain.model.SyncStatus

fun MyCommutePostWithDetails.toDomain(): CommutePost {
    val details: CommutePostDetails = when (post.postType) {
        CommutePostType.RIDE_OFFER -> {
            val o = offer ?: throw IllegalStateException("Offer details missing for post ${post.id}")
            CommutePostDetails.Offer(
                vehicleId = o.vehicleId,
                totalSeats = o.totalSeats,
                availableSeats = o.availableSeats,
                fuelShareSuggestionPkr = o.fuelShareSuggestionPkr,
                pickupRadiusMeters = o.pickupRadiusMeters,
                dropOffRadiusMeters = o.dropOffRadiusMeters,
                acAvailable = o.acAvailable,
                smokingAllowed = o.smokingAllowed,
            )
        }
        CommutePostType.RIDE_REQUEST -> {
            val r = request ?: throw IllegalStateException("Request details missing for post ${post.id}")
            CommutePostDetails.Request(
                seatsNeeded = r.seatsNeeded,
                budgetMinPkr = r.budgetMinPkr,
                budgetMaxPkr = r.budgetMaxPkr,
                latestArrival = r.latestArrival,
                canWalkToPickup = r.canWalkToPickup,
            )
        }
    }

    return CommutePost(
        id = post.id,
        ownerId = post.ownerId,
        type = post.postType,
        pickup = Place(post.pickupTitle, GeoPoint(post.pickupLat, post.pickupLng)),
        dropOff = Place(post.dropOffTitle, GeoPoint(post.dropOffLat, post.dropOffLng)),
        schedule = CommuteSchedule(
            departureFrom = post.departureFrom,
            departureTo = post.departureTo,
            days = post.commuteDays,
            timeZoneId = post.timeZoneId,
        ),
        note = post.note,
        visibility = post.visibility,
        status = post.status,
        details = details,
        syncStatus = post.syncStatus,
        createdAt = post.createdAt,
        updatedAt = post.updatedAt,
    )
}

fun CommutePostDraft.toEntities(
    id: String,
    ownerId: String,
    now: Instant,
    version: Long = 0L,
): Triple<MyCommutePostEntity, MyRideOfferDetailsEntity?, MyRideRequestDetailsEntity?> {
    val postEntity = MyCommutePostEntity(
        id = id,
        ownerId = ownerId,
        postType = type,
        pickupTitle = pickup.title,
        pickupLat = pickup.point.latitude,
        pickupLng = pickup.point.longitude,
        dropOffTitle = dropOff.title,
        dropOffLat = dropOff.point.latitude,
        dropOffLng = dropOff.point.longitude,
        departureFrom = schedule.departureFrom,
        departureTo = schedule.departureTo,
        commuteDays = schedule.days,
        timeZoneId = schedule.timeZoneId,
        note = note,
        visibility = visibility,
        status = CommutePostStatus.ACTIVE,
        syncStatus = SyncStatus.PENDING,
        version = version,
        createdAt = now,
        updatedAt = now,
        lastSyncedAt = null,
        deletedAt = null,
    )

    return when (type) {
        CommutePostType.RIDE_OFFER -> {
            val o = details as? CommutePostDetails.Offer
                ?: throw IllegalArgumentException("Details must be Offer for RIDE_OFFER post")
            val offerEntity = MyRideOfferDetailsEntity(
                postId = id,
                vehicleId = o.vehicleId,
                totalSeats = o.totalSeats,
                availableSeats = o.availableSeats,
                fuelShareSuggestionPkr = o.fuelShareSuggestionPkr,
                pickupRadiusMeters = o.pickupRadiusMeters,
                dropOffRadiusMeters = o.dropOffRadiusMeters,
                acAvailable = o.acAvailable,
                smokingAllowed = o.smokingAllowed,
            )
            Triple(postEntity, offerEntity, null)
        }
        CommutePostType.RIDE_REQUEST -> {
            val r = details as? CommutePostDetails.Request
                ?: throw IllegalArgumentException("Details must be Request for RIDE_REQUEST post")
            val requestEntity = MyRideRequestDetailsEntity(
                postId = id,
                seatsNeeded = r.seatsNeeded,
                budgetMinPkr = r.budgetMinPkr,
                budgetMaxPkr = r.budgetMaxPkr,
                latestArrival = r.latestArrival,
                canWalkToPickup = r.canWalkToPickup,
            )
            Triple(postEntity, null, requestEntity)
        }
    }
}

fun MyPostDto.toEntities(now: Instant): Triple<MyCommutePostEntity, MyRideOfferDetailsEntity?, MyRideRequestDetailsEntity?> {
    val type = when (postType.lowercase()) {
        "ride_offer" -> CommutePostType.RIDE_OFFER
        "ride_request" -> CommutePostType.RIDE_REQUEST
        else -> CommutePostType.RIDE_OFFER
    }
    val postStatus = try {
        CommutePostStatus.valueOf(status.uppercase())
    } catch (_: Exception) {
        CommutePostStatus.ACTIVE
    }
    val postVisibility = try {
        PostVisibility.valueOf(visibility.uppercase())
    } catch (_: Exception) {
        PostVisibility.PUBLIC
    }
    val days = RoomTypeConverters().maskToDays(commuteDays)

    val postEntity = MyCommutePostEntity(
        id = id,
        ownerId = ownerId,
        postType = type,
        pickupTitle = pickupTitle,
        pickupLat = pickupLat,
        pickupLng = pickupLng,
        dropOffTitle = dropOffTitle,
        dropOffLat = dropOffLat,
        dropOffLng = dropOffLng,
        departureFrom = LocalTime.parse(departureFrom.take(5)),
        departureTo = LocalTime.parse(departureTo.take(5)),
        commuteDays = days,
        timeZoneId = timeZoneId,
        note = note,
        visibility = postVisibility,
        status = postStatus,
        syncStatus = SyncStatus.SYNCED,
        version = version,
        createdAt = createdAt,
        updatedAt = updatedAt,
        lastSyncedAt = now,
        deletedAt = deletedAt,
    )

    val offerEntity = offer?.let { o ->
        MyRideOfferDetailsEntity(
            postId = id,
            vehicleId = o.vehicleId,
            totalSeats = o.totalSeats,
            availableSeats = o.availableSeats,
            fuelShareSuggestionPkr = o.fuelShareSuggestionPkr,
            pickupRadiusMeters = o.pickupRadiusMeters,
            dropOffRadiusMeters = o.dropOffRadiusMeters,
            acAvailable = o.acAvailable,
            smokingAllowed = o.smokingAllowed,
        )
    }

    val requestEntity = request?.let { r ->
        MyRideRequestDetailsEntity(
            postId = id,
            seatsNeeded = r.seatsNeeded,
            budgetMinPkr = r.budgetMinPkr,
            budgetMaxPkr = r.budgetMaxPkr,
            latestArrival = r.latestArrival?.let { LocalTime.parse(it.take(5)) },
            canWalkToPickup = r.canWalkToPickup,
        )
    }

    return Triple(postEntity, offerEntity, requestEntity)
}
