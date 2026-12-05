package org.onmyway.project.feature.find_ride.presentation.preview

import androidx.compose.runtime.Composable
import org.onmyway.project.core.designsystem.theme.OnMyWayTheme
import org.onmyway.project.feature.find_ride.presentation.FindRideScreen

@Composable
fun FindRideScreenPreview() {
    OnMyWayTheme {
        FindRideScreen(
            state = FindRidePreviewData.sampleState,
            onIntent = {},
        )
    }
}
