package org.onmyway.project.core.common

import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

object DateTimeHelpers {
    fun now(): Instant = Clock.System.now()
    
    fun Instant.formatToLocale(): String {
        // Simplified for now, real implementation would use platform specific formatters
        val dateTime = this.toLocalDateTime(TimeZone.currentSystemDefault())
        return "${dateTime.dayOfMonth}/${dateTime.monthNumber}/${dateTime.year} ${dateTime.hour}:${dateTime.minute}"
    }
}
