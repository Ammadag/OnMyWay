package org.onmyway.project.domain.model

data class RouteSummary(
    val type: CommutePostType,
    val pickupTitle: String,
    val dropOffTitle: String,
    val schedule: CommuteSchedule,
)
