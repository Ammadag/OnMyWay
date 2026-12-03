package org.onmyway.project.feature.chat.presentation.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import org.onmyway.project.core.designsystem.theme.OnMyWayTheme
import org.onmyway.project.feature.chat.presentation.ChatListScreen

@Preview
@Composable
fun ChatListFilledPreview() {
    OnMyWayTheme {
        ChatListScreen(
            state = ChatListPreviewData.filled,
            onIntent = {},
        )
    }
}

@Preview
@Composable
fun ChatListEmptyPreview() {
    OnMyWayTheme {
        ChatListScreen(
            state = ChatListPreviewData.empty,
            onIntent = {},
        )
    }
}
