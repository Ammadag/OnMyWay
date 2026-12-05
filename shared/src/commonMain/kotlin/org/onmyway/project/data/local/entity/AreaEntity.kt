package org.onmyway.project.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.time.Instant

@Entity(tableName = "areas")
data class AreaEntity(
    @PrimaryKey val id: String,
    val name: String,
    val city: String,
    val lat: Double,
    val lng: Double,
    val kind: String,
    val sortOrder: Int,
    val updatedAt: Instant,
)
