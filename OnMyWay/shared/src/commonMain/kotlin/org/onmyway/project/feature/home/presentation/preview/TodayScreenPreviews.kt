package org.onmyway.project.feature.home.presentation.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import org.onmyway.project.core.designsystem.theme.OnMyWayTheme
import org.onmyway.project.feature.home.presentation.TodayScreen

@Preview
@Composable
fun TodayFilledPreview() {
    OnMyWayTheme {
        TodayScreen(
            state = TodayPreviewData.filled,
            onIntent = {},
        )
    }
}

@Preview
@Composable
fun TodayEmptyPreview() {
    OnMyWayTheme {
        TodayScreen(
            state = TodayPreviewData.empty,
            onIntent = {},
        )
    }
}

@Preview
@Composable
fun TodayArrivedPreview() {
    OnMyWayTheme {
        TodayScreen(
            state = TodayPreviewData.arrived,
            onIntent = {},
        )
    }
}
