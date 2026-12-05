package org.onmyway.project.data.mapper

import org.onmyway.project.core.common.GeoPoint
import org.onmyway.project.data.local.entity.FeedPostEntity
import org.onmyway.project.domain.model.CommutePostDetails
import org.onmyway.project.domain.model.CommutePostType
import org.onmyway.project.domain.model.CommuteSchedule
import org.onmyway.project.domain.model.FeedPost
import org.onmyway.project.domain.model.OwnerSummary
import org.onmyway.project.domain.model.Place

fun FeedPostEntity.toDomain(): FeedPost {
    val details: CommutePostDetails = when (postType) {
        CommutePostType.RIDE_OFFER -> CommutePostDetails.Offer(
            vehicleId = null,
            totalSeats = totalSeats ?: availableSeats ?: 0,
            availableSeats = availableSeats ?: 0,
            fuelShareSuggestionPkr = fuelShareSuggestionPkr,
            pickupRadiusMeters = 0,
            dropOffRadiusMeters = 0,
            acAvailable = acAvailable ?: false,
            smokingAllowed = smokingAllowed ?: false,
        )
        CommutePostType.RIDE_REQUEST -> CommutePostDetails.Request(
            seatsNeeded = seatsNeeded ?: 1,
            budgetMinPkr = budgetMinPkr,
            budgetMaxPkr = budgetMaxPkr,
            latestArrival = latestArrival,
            canWalkToPickup = canWalkToPickup ?: false,
        )
    }

    return FeedPost(
        id = postId,
        owner = OwnerSummary(
            id = ownerId,
            displayName = ownerDisplayName,
            avatarUrl = ownerAvatarUrl,
            verified = ownerVerified,
        ),
        type = postType,
        approxPickup = Place(approxPickupTitle, GeoPoint(approxPickupLat, approxPickupLng)),
        approxDropOff = Place(approxDropOffTitle, GeoPoint(approxDropOffLat, approxDropOffLng)),
        schedule = CommuteSchedule(
            departureFrom = departureFrom,
            departureTo = departureTo,
            days = commuteDays,
            timeZoneId = timeZoneId,
        ),
        status = status,
        details = details,
        pickupDistanceMeters = pickupDistanceMeters,
        note = note,
        ownerRating = ownerRating,
        ownerCompletedCommutes = ownerCompletedCommutes ?: 0,
    )
}
