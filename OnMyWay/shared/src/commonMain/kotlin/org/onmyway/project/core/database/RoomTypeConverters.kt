package org.onmyway.project.core.database

import androidx.room.TypeConverter
import kotlinx.datetime.Instant

class RoomTypeConverters {
    @TypeConverter
    fun fromInstant(value: Instant?): Long? = value?.toEpochMilliseconds()

    @TypeConverter
    fun toInstant(value: Long?): Instant? = value?.let { Instant.fromEpochMilliseconds(it) }
}
