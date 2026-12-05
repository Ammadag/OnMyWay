package org.onmyway.project.feature.home.presentation.preview

import org.onmyway.project.core.designsystem.components.AvatarTone
import org.onmyway.project.core.designsystem.components.PostRowUi
import org.onmyway.project.core.designsystem.components.WeekDayStatus
import org.onmyway.project.core.designsystem.components.WeekDayUi
import org.onmyway.project.feature.home.presentation.TodayRideUi
import org.onmyway.project.feature.home.presentation.TodayUiState

object TodayPreviewData {
    val filled = TodayUiState(
        dateLabel = "Thursday, 4 December",
        greetingName = "Ammad",
        hasUnreadNotifications = true,
        todayRide = TodayRideUi(
            leaveTime = "8:05",
            inLabel = "in 14 min",
            pickupLabel = "Jinnah Garden gate",
            dropOffLabel = "Blue Area",
            arriveTime = "8:50",
            driverInitials = "HR",
            driverLine = "Hamza R. is driving",
            carLine = "White Suzuki Cultus",
            riders = listOf("FN" to AvatarTone.Violet, "You" to AvatarTone.White),
            roomId = "room-hamza",
        ),
        week = listOf(
            WeekDayUi("M", WeekDayStatus.Done, "Done"),
            WeekDayUi("T", WeekDayStatus.Done, "Done"),
            WeekDayUi("W", WeekDayStatus.Done, "Done"),
            WeekDayUi("T", WeekDayStatus.Today, "Today"),
            WeekDayUi("F", WeekDayStatus.Upcoming, "8:05"),
        ),
        nearby = listOf(
            PostRowUi("post-usman", "UT", true, "Usman T. · 8:10 AM", "Naval Anchorage → Blue Area · 1 seat open"),
            PostRowUi("post-sana", "SM", false, "Sana M. · 8:15 AM", "Jinnah Garden → Jinnah Ave · needs 1 seat"),
        ),
    )

    val empty = TodayUiState(
        dateLabel = "Thursday, 4 December",
    )

    val arrived = filled.copy(arrivedSent = true)
}
