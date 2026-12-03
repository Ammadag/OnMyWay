package org.onmyway.project.feature.create_post.presentation.preview

import kotlinx.datetime.DayOfWeek
import org.onmyway.project.feature.create_post.presentation.CreatePostUiState
import org.onmyway.project.feature.create_post.presentation.PostKind

object CreatePostPreviewData {
    val offerEmpty = CreatePostUiState(kind = PostKind.Offer)

    val offerFilled = CreatePostUiState(
        kind = PostKind.Offer,
        pickup = "Jinnah Garden Phase 1",
        dropOff = "Blue Area, Jinnah Avenue",
        leaveWindow = "8:00–8:15",
        arriveBy = "9:00",
        fuelShare = "Rs 300 / day",
    )

    val requestFilled = CreatePostUiState(
        kind = PostKind.Request,
        pickup = "PWD",
        dropOff = "Blue Area",
        leaveWindow = "8:15",
        budget = "Rs 250–300",
    )

    val errors = CreatePostUiState(
        kind = PostKind.Offer,
        days = emptySet<DayOfWeek>(),
        errors = mapOf(
            "pickup" to "Add a pickup area",
            "dropOff" to "Add a drop-off area",
            "leaveWindow" to "Add a departure time",
            "days" to "Pick at least one day",
        ),
    )
}
