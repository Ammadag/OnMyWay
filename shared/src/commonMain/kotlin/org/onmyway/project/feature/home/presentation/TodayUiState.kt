package org.onmyway.project.feature.home.presentation

import org.onmyway.project.core.designsystem.components.AvatarTone
import org.onmyway.project.core.designsystem.components.PostRowUi
import org.onmyway.project.core.designsystem.components.WeekDayUi

data class TodayUiState(
    val dateLabel: String = "",
    val greetingName: String = "",
    val hasUnreadNotifications: Boolean = false,
    val isRefreshing: Boolean = false,
    val todayRide: TodayRideUi? = null,
    val week: List<WeekDayUi> = emptyList(),
    val nearby: List<PostRowUi> = emptyList(),
    val arrivedSent: Boolean = false,
)

data class TodayRideUi(
    val leaveTime: String,
    val inLabel: String,
    val pickupLabel: String,
    val dropOffLabel: String,
    val arriveTime: String,
    val driverInitials: String,
    val driverLine: String,
    val carLine: String,
    val riders: List<Pair<String, AvatarTone>>,
    val roomId: String,
)
