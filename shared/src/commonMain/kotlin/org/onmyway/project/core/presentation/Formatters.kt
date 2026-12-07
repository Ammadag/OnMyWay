package org.onmyway.project.core.presentation

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant
import org.onmyway.project.core.common.AppError

expect fun is24HourFormat(): Boolean

fun LocalTime.formatAmPm(): String {
    val hour12 = when (val h = hour % 12) {
        0 -> 12
        else -> h
    }
    val minuteStr = minute.toString().padStart(2, '0')
    val amPm = if (hour < 12) "AM" else "PM"
    return "$hour12:$minuteStr $amPm"
}

fun LocalTime.formatClock(): String {
    val hour12 = when (val h = hour % 12) {
        0 -> 12
        else -> h
    }
    val minuteStr = minute.toString().padStart(2, '0')
    return "$hour12:$minuteStr"
}

fun formatWindow(from: LocalTime, to: LocalTime): String {
    val fromAmPm = if (from.hour < 12) "AM" else "PM"
    val toAmPm = if (to.hour < 12) "AM" else "PM"

    return if (fromAmPm == toAmPm) {
        "${from.formatClock()}–${to.formatClock()} $toAmPm"
    } else {
        "${from.formatAmPm()}–${to.formatAmPm()}"
    }
}

fun DayOfWeek.shortName(): String = when (this) {
    DayOfWeek.MONDAY -> "Mon"
    DayOfWeek.TUESDAY -> "Tue"
    DayOfWeek.WEDNESDAY -> "Wed"
    DayOfWeek.THURSDAY -> "Thu"
    DayOfWeek.FRIDAY -> "Fri"
    DayOfWeek.SATURDAY -> "Sat"
    DayOfWeek.SUNDAY -> "Sun"
}

fun Set<DayOfWeek>.daysLabel(): String {
    if (isEmpty()) return "No days"
    val sorted = sortedBy { it.ordinal }.toSet()
    val all7 = DayOfWeek.entries.toSet()
    val monFri = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
    val weekends = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
    val monSat = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY)

    return when (sorted) {
        all7 -> "Every day"
        monFri -> "Mon–Fri"
        weekends -> "Weekends"
        monSat -> "Mon–Sat"
        else -> sorted.joinToString(", ") { it.shortName() }
    }
}

fun initialsOf(name: String): String {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return "?"
    val parts = trimmed.split("\\s+".toRegex()).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(1).uppercase()
        else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
    }
}

fun routeTitle(from: String, to: String): String = "$from → $to"

fun formatChatTime(at: Instant, now: Instant, tz: TimeZone = TimeZone.currentSystemDefault()): String {
    val atLocal = at.toLocalDateTime(tz)
    val nowLocal = now.toLocalDateTime(tz)

    val atDate = atLocal.date
    val nowDate = nowLocal.date
    val daysDiff = (nowDate.toEpochDays() - atDate.toEpochDays())

    return when {
        daysDiff == 0L -> {
            if (is24HourFormat()) atLocal.time.formatClock() else atLocal.time.formatAmPm()
        }
        daysDiff == 1L -> "Yesterday"
        daysDiff in 2..6 -> atLocal.dayOfWeek.shortName()
        else -> {
            val monthStr = atLocal.month.name.lowercase().take(3).replaceFirstChar { it.uppercase() }
            "${atLocal.dayOfMonth} $monthStr"
        }
    }
}

fun formatChatTimeOnly(at: Instant, tz: TimeZone = TimeZone.currentSystemDefault()): String {
    val atLocal = at.toLocalDateTime(tz)
    return if (is24HourFormat()) {
        "${atLocal.hour.toString().padStart(2, '0')}:${atLocal.minute.toString().padStart(2, '0')}"
    } else {
        atLocal.time.formatAmPm()
    }
}

fun formatChatDateSeparator(at: Instant, now: Instant, tz: TimeZone = TimeZone.currentSystemDefault()): String {
    val atLocal = at.toLocalDateTime(tz)
    val nowLocal = now.toLocalDateTime(tz)

    val atDate = atLocal.date
    val nowDate = nowLocal.date
    val daysDiff = (nowDate.toEpochDays() - atDate.toEpochDays())

    return when {
        daysDiff == 0L -> "Today"
        daysDiff == 1L -> "Yesterday"
        daysDiff in 2..6 -> atLocal.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }
        else -> {
            val monthStr = atLocal.month.name.lowercase().take(3).replaceFirstChar { it.uppercase() }
            if (atLocal.year == nowLocal.year) {
                "${atLocal.day} $monthStr"
            } else {
                "${atLocal.day} $monthStr ${atLocal.year}"
            }
        }
    }
}

fun formatMinutesUntil(minutes: Long): String = when {
    minutes <= 0 -> "now"
    minutes < 60 -> "in $minutes min"
    else -> {
        val h = minutes / 60
        val m = minutes % 60
        if (m == 0L) "in $h h" else "in $h h $m min"
    }
}

fun AppError.toUserMessage(): String = when (this) {
    AppError.Offline -> "You're offline. Try again when you're connected."
    is AppError.Conflict -> when {
        message.contains("not_enough_seats") -> "Not enough seats left on this ride."
        message.contains("already_requested") -> "You've already asked for a seat on this ride."
        message.contains("post_not_active") || message.contains("post_deleted") -> "This ride is paused or no longer active."
        message.contains("request_not_pending") -> "This request has already been answered."
        message.contains("booking_not_cancellable") -> "This booking can't be cancelled any more."
        message.contains("member_deleted") -> "This member has left OnMyWay."
        message.contains("booking_too_old") -> "This ride ended more than 30 days ago."
        else -> "Conflict: $message"
    }
    AppError.NotFound -> "This ride is no longer available."
    AppError.AccessDenied -> "You can't do that."
    is AppError.Validation -> "Please check the details and try again."
    is AppError.Auth -> "Please sign in again."
    else -> "Something went wrong. Please try again."
}
