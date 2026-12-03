package org.onmyway.project

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import org.onmyway.project.core.database.RoomTypeConverters

class RoomTypeConvertersTest {
    private val converters = RoomTypeConverters()

    @Test
    fun instantRoundTrip() {
        val now = Instant.fromEpochMilliseconds(1700000000000L)
        val ms = converters.instantToLong(now)
        assertEquals(1700000000000L, ms)
        val restored = converters.longToInstant(ms)
        assertEquals(now, restored)
    }

    @Test
    fun localTimeRoundTrip() {
        val time = LocalTime(8, 30, 0)
        val sec = converters.localTimeToInt(time)
        val restored = converters.intToLocalTime(sec)
        assertEquals(time, restored)
    }

    @Test
    fun daysSetRoundTrip() {
        val empty = emptySet<DayOfWeek>()
        assertEquals(0, converters.daysToMask(empty))
        assertEquals(empty, converters.maskToDays(0))

        val all = DayOfWeek.entries.toSet()
        val allMask = converters.daysToMask(all)
        assertEquals(127, allMask)
        assertEquals(all, converters.maskToDays(allMask))

        val monWedFri = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        val mask = converters.daysToMask(monWedFri)
        assertEquals(monWedFri, converters.maskToDays(mask))
    }
}
