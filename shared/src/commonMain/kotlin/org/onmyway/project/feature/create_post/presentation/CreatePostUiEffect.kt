package org.onmyway.project.feature.create_post.presentation

sealed interface CreatePostUiEffect {
    data object Close : CreatePostUiEffect
    data object Published : CreatePostUiEffect
    data object OpenVerification : CreatePostUiEffect
}
