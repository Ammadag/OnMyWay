package org.onmyway.project.core.database

import androidx.room.TypeConverter
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.time.Instant

class RoomTypeConverters {
    @TypeConverter fun instantToLong(value: Instant?): Long? = value?.toEpochMilliseconds()
    @TypeConverter fun longToInstant(value: Long?): Instant? = value?.let(Instant::fromEpochMilliseconds)

    @TypeConverter fun localTimeToInt(value: LocalTime?): Int? = value?.toSecondOfDay()
    @TypeConverter fun intToLocalTime(value: Int?): LocalTime? = value?.let(LocalTime::fromSecondOfDay)

    /** Bitmask: bit n = DayOfWeek.entries[n] (MONDAY = bit 0). */
    @TypeConverter fun daysToMask(value: Set<DayOfWeek>): Int =
        value.fold(0) { acc, d -> acc or (1 shl d.ordinal) }
    @TypeConverter fun maskToDays(value: Int): Set<DayOfWeek> =
        DayOfWeek.entries.filter { value and (1 shl it.ordinal) != 0 }.toSet()
}
