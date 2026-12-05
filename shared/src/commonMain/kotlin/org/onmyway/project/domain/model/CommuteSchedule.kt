package org.onmyway.project.domain.model

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

data class CommuteSchedule(
    val departureFrom: LocalTime,
    val departureTo: LocalTime,
    val days: Set<DayOfWeek>,
    val timeZoneId: String = "Asia/Karachi",
)
