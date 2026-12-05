package org.onmyway.project.feature.post_detail.presentation.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import org.onmyway.project.core.designsystem.theme.OnMyWayTheme
import org.onmyway.project.feature.post_detail.presentation.PostDetailScreen

@Preview
@Composable
fun PostDetailFilledPreview() {
    OnMyWayTheme {
        PostDetailScreen(
            state = PostDetailPreviewData.offer,
            onIntent = {},
        )
    }
}

@Preview
@Composable
fun PostDetailRequestSentPreview() {
    OnMyWayTheme {
        PostDetailScreen(
            state = PostDetailPreviewData.requestSent,
            onIntent = {},
        )
    }
}

@Preview
@Composable
fun PostDetailLoadingPreview() {
    OnMyWayTheme {
        PostDetailScreen(
            state = PostDetailPreviewData.loading,
            onIntent = {},
        )
    }
}

@Preview
@Composable
fun PostDetailNotFoundPreview() {
    OnMyWayTheme {
        PostDetailScreen(
            state = PostDetailPreviewData.notFound,
            onIntent = {},
        )
    }
}
