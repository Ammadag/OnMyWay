package org.onmyway.project.feature.verification.presentation.preview

import androidx.compose.runtime.Composable
import org.onmyway.project.core.designsystem.theme.OnMyWayTheme
import org.onmyway.project.feature.verification.presentation.VerificationCenterScreen
import org.onmyway.project.feature.verification.presentation.VerificationCenterUiState

@Composable
fun VerificationCenterPreview() {
    OnMyWayTheme {
        VerificationCenterScreen(
            state = VerificationCenterUiState(
                isLoading = false,
            ),
            onIntent = {},
        )
    }
}
