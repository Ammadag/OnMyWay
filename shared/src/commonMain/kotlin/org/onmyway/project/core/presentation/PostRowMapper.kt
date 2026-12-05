package org.onmyway.project.core.presentation

import org.onmyway.project.core.designsystem.components.PostRowUi
import org.onmyway.project.domain.model.CommutePostDetails
import org.onmyway.project.domain.model.CommutePostType
import org.onmyway.project.domain.model.FeedPost

fun FeedPost.toPostRowUi(): PostRowUi {
    val initials = initialsOf(owner.displayName)
    val isOffer = type == CommutePostType.RIDE_OFFER
    val window = formatWindow(schedule.departureFrom, schedule.departureTo)
    val title = "${owner.displayName} · $window"

    val seatsPart = when (val d = details) {
        is CommutePostDetails.Offer -> {
            val avail = d.availableSeats
            if (avail == 1) "1 seat open" else "$avail seats open"
        }
        is CommutePostDetails.Request -> {
            val needed = d.seatsNeeded
            if (needed == 1) "needs 1 seat" else "needs $needed seats"
        }
    }

    val route = routeTitle(approxPickup.title, approxDropOff.title)
    val subtitle = "$route · $seatsPart"

    return PostRowUi(
        postId = id,
        initials = initials,
        isOffer = isOffer,
        title = title,
        subtitle = subtitle,
    )
}
