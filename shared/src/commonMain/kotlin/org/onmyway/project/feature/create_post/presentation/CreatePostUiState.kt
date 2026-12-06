package org.onmyway.project.feature.create_post.presentation

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import org.onmyway.project.core.common.GeoPoint
import org.onmyway.project.domain.model.Area

enum class PostKind { Offer, Request }

enum class AreaPickerTarget { Pickup, DropOff }

enum class TimeTarget { From, To, ArriveBy }

data class AreaUi(
    val id: String,
    val name: String,
    val city: String,
    val point: GeoPoint,
)

data class CreatePostUiState(
    val isEditing: Boolean = false,
    val kind: PostKind = PostKind.Request,
    val canOffer: Boolean = false,
    val cnicVerified: Boolean = false,
    val licenceVerified: Boolean = false,
    val carVerified: Boolean = false,
    val cnicInReview: Boolean = false,
    val licenceInReview: Boolean = false,
    val carInReview: Boolean = false,
    val showOfferGatingSheet: Boolean = false,
    val pickup: Area? = null,
    val dropOff: Area? = null,
    val departFrom: LocalTime? = null,
    val departTo: LocalTime? = null,
    val arriveBy: LocalTime? = null,
    val days: Set<DayOfWeek> = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    ),
    val seatsOffered: Int = 3,
    val fuelSharePkr: String = "",
    val seatsNeeded: Int = 1,
    val budgetMinPkr: String = "",
    val budgetMaxPkr: String = "",
    val areaPicker: AreaPickerTarget? = null,
    val timePicker: TimeTarget? = null,
    val areas: List<AreaUi> = emptyList(),
    val areaQuery: String = "",
    val isPublishing: Boolean = false,
    val errorMessage: String? = null,
    val errors: Map<String, String> = emptyMap(),
) {
    val publishLabel get() = if (isEditing) "Save changes" else if (kind == PostKind.Offer) "Publish ride offer" else "Publish ride request"
}
