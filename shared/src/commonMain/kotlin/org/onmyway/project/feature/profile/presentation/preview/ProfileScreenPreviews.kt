package org.onmyway.project.feature.profile.presentation.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import org.onmyway.project.core.designsystem.theme.OnMyWayTheme
import org.onmyway.project.feature.profile.presentation.ProfileScreen

@Preview
@Composable
fun ProfileFilledPreview() {
    OnMyWayTheme {
        ProfileScreen(
            state = ProfilePreviewData.filled,
            onIntent = {},
        )
    }
}

@Preview
@Composable
fun ProfileNewMemberPreview() {
    OnMyWayTheme {
        ProfileScreen(
            state = ProfilePreviewData.newMember,
            onIntent = {},
        )
    }
}
