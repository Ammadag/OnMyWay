package org.onmyway.project.feature.auth.presentation.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import org.onmyway.project.core.designsystem.theme.OnMyWayTheme
import org.onmyway.project.feature.auth.presentation.WelcomeScreen

@Preview
@Composable
fun WelcomePreview() {
    OnMyWayTheme {
        WelcomeScreen(
            state = WelcomePreviewData.state,
            onIntent = {},
        )
    }
}

@Preview
@Composable
fun WelcomeSigningInPreview() {
    OnMyWayTheme {
        WelcomeScreen(
            state = WelcomePreviewData.signingIn,
            onIntent = {},
        )
    }
}
