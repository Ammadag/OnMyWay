package org.onmyway.project.feature.home.presentation

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant
import org.onmyway.project.core.designsystem.components.WeekDayStatus
import org.onmyway.project.core.designsystem.components.WeekDayUi
import org.onmyway.project.core.presentation.formatClock
import org.onmyway.project.core.presentation.shortName
import org.onmyway.project.domain.model.Booking
import org.onmyway.project.domain.model.BookingStatus

data class TodayRidePick(val postId: String, val bookings: List<Booking>)

fun selectTodayRide(bookings: List<Booking>, now: Instant): TodayRidePick? {
    val confirmed = bookings.filter { it.status == BookingStatus.CONFIRMED }
    if (confirmed.isEmpty()) return null

    val candidates = confirmed.filter { booking ->
        val tz = runCatching { TimeZone.of(booking.route.schedule.timeZoneId) }.getOrDefault(TimeZone.currentSystemDefault())
        val localNow = now.toLocalDateTime(tz)
        val todayOfWeek = localNow.date.dayOfWeek
        val isTodayDay = booking.route.schedule.days.contains(todayOfWeek)

        val departToMinutes = booking.route.schedule.departureTo.hour * 60 + booking.route.schedule.departureTo.minute
        val nowMinutes = localNow.hour * 60 + localNow.minute
        val isNotExpired = nowMinutes <= (departToMinutes + 60)

        isTodayDay && isNotExpired
    }

    if (candidates.isEmpty()) return null
    val earliest = candidates.minByOrNull { it.route.schedule.departureFrom.toSecondOfDay() } ?: return null
    val hostBookings = candidates.filter { it.postId == earliest.postId }
    return TodayRidePick(postId = earliest.postId, bookings = hostBookings)
}

fun buildWeek(bookings: List<Booking>, now: Instant, tz: TimeZone = TimeZone.currentSystemDefault()): List<WeekDayUi> {
    val confirmed = bookings.filter { it.status == BookingStatus.CONFIRMED }
    val nowLocal = now.toLocalDateTime(tz)
    val todayOfWeek = nowLocal.date.dayOfWeek

    return DayOfWeek.entries.map { day ->
        val dayBookings = confirmed.filter { it.route.schedule.days.contains(day) }
        val earliestTime = dayBookings.minByOrNull { it.route.schedule.departureFrom.toSecondOfDay() }?.route?.schedule?.departureFrom
        val statusText = earliestTime?.formatClock() ?: "—"

        val status = when {
            day == todayOfWeek -> WeekDayStatus.Today
            day.ordinal < todayOfWeek.ordinal -> if (dayBookings.isNotEmpty()) WeekDayStatus.Done else WeekDayStatus.None
            else -> if (dayBookings.isNotEmpty()) WeekDayStatus.Upcoming else WeekDayStatus.None
        }

        WeekDayUi(
            dayShort = day.shortName(),
            status = status,
            statusText = statusText,
        )
    }
}
