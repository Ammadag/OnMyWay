package org.onmyway.project.feature.create_post.presentation.preview

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import org.onmyway.project.core.common.GeoPoint
import org.onmyway.project.domain.model.Area
import org.onmyway.project.domain.model.AreaKind
import org.onmyway.project.feature.create_post.presentation.CreatePostUiState
import org.onmyway.project.feature.create_post.presentation.PostKind

object CreatePostPreviewData {
    val offerEmpty = CreatePostUiState(kind = PostKind.Offer)

    val offerFilled = CreatePostUiState(
        kind = PostKind.Offer,
        pickup = Area("jinnah-garden", "Jinnah Garden", "Islamabad", GeoPoint(33.5465, 73.1585), AreaKind.NEIGHBOURHOOD),
        dropOff = Area("blue-area", "Blue Area (Jinnah Avenue)", "Islamabad", GeoPoint(33.7009, 73.0387), AreaKind.OFFICE_HUB),
        departFrom = LocalTime(8, 0),
        departTo = LocalTime(8, 15),
        arriveBy = LocalTime(9, 0),
        fuelSharePkr = "300",
    )

    val requestFilled = CreatePostUiState(
        kind = PostKind.Request,
        pickup = Area("pwd-housing", "PWD Housing Society", "Islamabad", GeoPoint(33.5730, 73.1440), AreaKind.NEIGHBOURHOOD),
        dropOff = Area("blue-area", "Blue Area (Jinnah Avenue)", "Islamabad", GeoPoint(33.7009, 73.0387), AreaKind.OFFICE_HUB),
        departFrom = LocalTime(8, 15),
        budgetMinPkr = "250",
        budgetMaxPkr = "300",
    )

    val errors = CreatePostUiState(
        kind = PostKind.Offer,
        days = emptySet<DayOfWeek>(),
        errors = mapOf(
            "pickup" to "Choose a pickup area",
            "dropOff" to "Choose a drop-off area",
            "departFrom" to "Pick a departure time",
            "days" to "Pick at least one day",
        ),
    )
}
