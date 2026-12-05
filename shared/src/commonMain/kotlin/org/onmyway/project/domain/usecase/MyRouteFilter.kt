package org.onmyway.project.domain.usecase

import org.onmyway.project.domain.model.CommutePost
import org.onmyway.project.domain.model.CommutePostType
import org.onmyway.project.domain.model.FeedFilter

/** Builds the feed filter that matches the member's newest ACTIVE post: offers see requests, requests see offers. */
fun myRouteFilter(post: CommutePost): FeedFilter = FeedFilter(
    type = if (post.type == CommutePostType.RIDE_OFFER) CommutePostType.RIDE_REQUEST else CommutePostType.RIDE_OFFER,
    pickupNear = post.pickup.point,
    pickupRadiusMeters = 2000,
    dropOffNear = post.dropOff.point,
    dropOffRadiusMeters = 3000,
    departureAround = post.schedule.departureFrom,
    days = post.schedule.days,
)
