package org.onmyway.project.feature.chat.presentation.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import org.onmyway.project.core.designsystem.theme.OnMyWayTheme
import org.onmyway.project.feature.chat.presentation.ChatThreadScreen

@Preview
@Composable
fun ChatThreadFilledPreview() {
    OnMyWayTheme {
        ChatThreadScreen(
            state = ChatThreadPreviewData.filled,
            onIntent = {},
        )
    }
}

@Preview
@Composable
fun ChatThreadEmptyPreview() {
    OnMyWayTheme {
        ChatThreadScreen(
            state = ChatThreadPreviewData.empty,
            onIntent = {},
        )
    }
}
