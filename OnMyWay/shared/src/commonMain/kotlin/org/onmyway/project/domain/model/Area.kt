package org.onmyway.project.domain.model

import org.onmyway.project.core.common.GeoPoint

data class Area(
    val id: String,
    val name: String,
    val city: String,
    val point: GeoPoint,
    val kind: AreaKind,
)

enum class AreaKind { OFFICE_HUB, NEIGHBOURHOOD, LANDMARK }
