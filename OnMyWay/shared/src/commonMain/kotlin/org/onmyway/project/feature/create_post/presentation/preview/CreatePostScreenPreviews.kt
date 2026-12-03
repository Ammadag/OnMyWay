package org.onmyway.project.feature.create_post.presentation.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import org.onmyway.project.core.designsystem.theme.OnMyWayTheme
import org.onmyway.project.feature.create_post.presentation.CreatePostScreen

@Preview
@Composable
fun CreatePostOfferEmptyPreview() {
    OnMyWayTheme {
        CreatePostScreen(
            state = CreatePostPreviewData.offerEmpty,
            onIntent = {},
        )
    }
}

@Preview
@Composable
fun CreatePostOfferFilledPreview() {
    OnMyWayTheme {
        CreatePostScreen(
            state = CreatePostPreviewData.offerFilled,
            onIntent = {},
        )
    }
}

@Preview
@Composable
fun CreatePostRequestFilledPreview() {
    OnMyWayTheme {
        CreatePostScreen(
            state = CreatePostPreviewData.requestFilled,
            onIntent = {},
        )
    }
}

@Preview
@Composable
fun CreatePostErrorsPreview() {
    OnMyWayTheme {
        CreatePostScreen(
            state = CreatePostPreviewData.errors,
            onIntent = {},
        )
    }
}
