package org.onmyway.project.feature.splash.presentation.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import org.onmyway.project.core.designsystem.theme.OnMyWayTheme
import org.onmyway.project.feature.splash.presentation.SplashScreen

@Preview
@Composable
fun SplashPreview() {
    OnMyWayTheme {
        SplashScreen()
    }
}
