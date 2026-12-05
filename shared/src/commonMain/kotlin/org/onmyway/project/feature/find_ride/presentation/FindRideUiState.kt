package org.onmyway.project.feature.find_ride.presentation

import kotlinx.datetime.DayOfWeek
import org.onmyway.project.core.common.GeoPoint
import org.onmyway.project.core.designsystem.components.PostRowUi

enum class FindKind { Offers, Requests }
data class FindAreaUi(val id: String, val name: String, val city: String, val point: GeoPoint)
enum class FindTarget { From, To }

data class FindRideUiState(
    val kind: FindKind = FindKind.Offers,
    val from: FindAreaUi? = null,
    val to: FindAreaUi? = null,
    val days: Set<DayOfWeek> = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY
    ),
    val picker: FindTarget? = null,
    val query: String = "",
    val options: List<FindAreaUi> = emptyList(),
    val isLoading: Boolean = false,
    val results: List<PostRowUi> = emptyList(),
    val searched: Boolean = false,
    val showingSaved: Boolean = false,
    val message: String? = null,
)
