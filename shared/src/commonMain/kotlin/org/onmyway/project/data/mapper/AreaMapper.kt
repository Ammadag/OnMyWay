package org.onmyway.project.data.mapper

import kotlin.time.Clock
import kotlin.time.Instant
import org.onmyway.project.core.common.GeoPoint
import org.onmyway.project.data.local.entity.AreaEntity
import org.onmyway.project.data.remote.AreaDto
import org.onmyway.project.domain.model.Area
import org.onmyway.project.domain.model.AreaKind

fun AreaEntity.toDomain(): Area = Area(
    id = id,
    name = name,
    city = city,
    point = GeoPoint(lat, lng),
    kind = when (kind.lowercase()) {
        "office_hub" -> AreaKind.OFFICE_HUB
        "landmark" -> AreaKind.LANDMARK
        else -> AreaKind.NEIGHBOURHOOD
    },
)

fun AreaDto.toEntity(now: Instant = Clock.System.now()): AreaEntity = AreaEntity(
    id = id,
    name = name,
    city = city,
    lat = lat,
    lng = lng,
    kind = kind,
    sortOrder = sortOrder,
    updatedAt = now,
)
