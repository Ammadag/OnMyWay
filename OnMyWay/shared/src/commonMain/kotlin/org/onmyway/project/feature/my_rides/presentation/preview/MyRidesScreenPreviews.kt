package org.onmyway.project.feature.my_rides.presentation.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import org.onmyway.project.core.designsystem.theme.OnMyWayTheme
import org.onmyway.project.feature.my_rides.presentation.MyRidesScreen

@Preview
@Composable
fun MyRidesFilledPreview() {
    OnMyWayTheme {
        MyRidesScreen(
            state = MyRidesPreviewData.filled,
            onIntent = {},
        )
    }
}

@Preview
@Composable
fun MyRidesEmptyPreview() {
    OnMyWayTheme {
        MyRidesScreen(
            state = MyRidesPreviewData.empty,
            onIntent = {},
        )
    }
}
