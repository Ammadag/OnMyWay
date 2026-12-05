package org.onmyway.project.core.presentation

import org.onmyway.project.domain.model.CommutePostDetails
import org.onmyway.project.domain.model.CommutePostType
import org.onmyway.project.domain.model.FeedPost
import org.onmyway.project.feature.post_detail.presentation.PostDetailUi

fun FeedPost.toPostDetailUi(): PostDetailUi {
    val isOffer = type == CommutePostType.RIDE_OFFER
    val daysLabelStr = schedule.days.daysLabel()
    val badgeText = if (isOffer) "Ride offer · $daysLabelStr" else "Ride request · $daysLabelStr"
    val titleStr = "${approxPickup.title} to ${approxDropOff.title}"
    val leaveTimeStr = schedule.departureFrom.formatClock()

    val (arriveLabelStr, arriveTimeStr) = when (val d = details) {
        is CommutePostDetails.Offer -> "Leaves by" to schedule.departureTo.formatClock()
        is CommutePostDetails.Request -> {
            if (d.latestArrival != null) "Arrive by" to d.latestArrival.formatClock()
            else "Leaves by" to schedule.departureTo.formatClock()
        }
    }

    val seatsTextStr = when (val d = details) {
        is CommutePostDetails.Offer -> "${d.availableSeats} of ${d.totalSeats}"
        is CommutePostDetails.Request -> "Needs ${d.seatsNeeded}"
    }

    val initials = initialsOf(owner.displayName)
    val firstName = owner.displayName.trim().split("\\s+".toRegex()).firstOrNull() ?: owner.displayName
    val ownerLineStr = if (ownerRating != null) {
        "$ownerRating rating · $ownerCompletedCommutes commutes"
    } else {
        "New member · $ownerCompletedCommutes commutes"
    }

    val badgesList = if (owner.verified) listOf("CNIC verified") else emptyList()

    val featuresList = mutableListOf<String>()
    when (val d = details) {
        is CommutePostDetails.Offer -> {
            if (d.acAvailable) featuresList.add("AC")
            if (!d.smokingAllowed) featuresList.add("No smoking")
        }
        is CommutePostDetails.Request -> {
            if (d.canWalkToPickup) featuresList.add("Can walk to pickup")
        }
    }

    val rowsList = mutableListOf<Pair<String, String>>()
    rowsList.add("Days" to daysLabelStr)
    rowsList.add("Leaves" to formatWindow(schedule.departureFrom, schedule.departureTo))

    when (val d = details) {
        is CommutePostDetails.Offer -> {
            d.fuelShareSuggestionPkr?.let {
                rowsList.add("Suggested fuel share" to "~Rs $it / day")
            }
        }
        is CommutePostDetails.Request -> {
            if (d.budgetMinPkr != null && d.budgetMaxPkr != null) {
                rowsList.add("Budget" to "Rs ${d.budgetMinPkr}–${d.budgetMaxPkr} / day")
            } else if (d.budgetMaxPkr != null) {
                rowsList.add("Budget" to "Up to Rs ${d.budgetMaxPkr} / day")
            }
        }
    }

    if (!note.isNullOrBlank()) {
        rowsList.add("Note" to note)
    }

    val privacyTextStr = if (isOffer) {
        "Exact pickup point is shared in chat after $firstName approves your seat. Fuel share is settled between you, outside the app."
    } else {
        "$firstName sees your profile when you message. Exact pickup is agreed in chat."
    }

    return PostDetailUi(
        isOffer = isOffer,
        badgeText = badgeText,
        title = titleStr,
        leaveTime = leaveTimeStr,
        arriveTime = arriveTimeStr,
        arriveLabel = arriveLabelStr,
        seatsText = seatsTextStr,
        ownerInitials = initials,
        ownerName = owner.displayName,
        ownerLine = ownerLineStr,
        badges = badgesList,
        features = featuresList,
        rows = rowsList,
        privacyText = privacyTextStr,
        ownerFirstName = firstName,
    )
}
