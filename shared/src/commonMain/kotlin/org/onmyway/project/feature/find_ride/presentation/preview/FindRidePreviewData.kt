package org.onmyway.project.feature.find_ride.presentation.preview

import org.onmyway.project.core.common.GeoPoint
import org.onmyway.project.core.designsystem.components.PostRowUi
import org.onmyway.project.feature.find_ride.presentation.FindAreaUi
import org.onmyway.project.feature.find_ride.presentation.FindKind
import org.onmyway.project.feature.find_ride.presentation.FindRideUiState

object FindRidePreviewData {
    val sampleState = FindRideUiState(
        kind = FindKind.Offers,
        from = FindAreaUi("a1", "Jinnah Garden", "Islamabad", GeoPoint(33.5, 73.1)),
        to = FindAreaUi("a2", "Blue Area", "Islamabad", GeoPoint(33.7, 73.0)),
        searched = true,
        results = listOf(
            PostRowUi("p1", "HR", true, "Hamza R. · 8:00–8:15 AM", "Jinnah Garden → Blue Area · 3 seats open"),
            PostRowUi("p2", "S", true, "Sana · 8:05–8:20 AM", "Jinnah Garden → Blue Area · 2 seats open"),
        )
    )
}
