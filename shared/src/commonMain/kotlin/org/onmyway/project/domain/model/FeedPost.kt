package org.onmyway.project.domain.model

/** Someone else's post, as returned by matching. Locations are approximate. */
data class FeedPost(
    val id: String,
    val owner: OwnerSummary,
    val type: CommutePostType,
    val approxPickup: Place,
    val approxDropOff: Place,
    val schedule: CommuteSchedule,
    val status: CommutePostStatus,
    val details: CommutePostDetails,
    val pickupDistanceMeters: Int?,
    val note: String?,
    val ownerRating: Double?,
    val ownerCompletedCommutes: Int,
)
