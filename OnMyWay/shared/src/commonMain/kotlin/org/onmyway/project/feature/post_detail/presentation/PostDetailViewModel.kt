package org.onmyway.project.feature.post_detail.presentation

import org.onmyway.project.core.presentation.MviViewModel

class PostDetailViewModel(val postId: String) : MviViewModel<PostDetailUiState, PostDetailUiIntent, PostDetailUiEffect>(
    initialState = PostDetailUiState(
        isLoading = false,
        notFound = true,
        // TODO(feature-post-detail): load from MatchingRepository.getFeedPost(postId)
    )
) {
    override fun onIntent(intent: PostDetailUiIntent) {
        when (intent) {
            PostDetailUiIntent.BackClicked -> sendEffect(PostDetailUiEffect.Back)
            PostDetailUiIntent.MessageClicked -> {
                // TODO(feature-post-detail): open or create chat room for post owner
            }
            PostDetailUiIntent.RequestSeatClicked -> {
                // TODO(feature-seat-request): server-authoritative seat request
            }
            PostDetailUiIntent.CancelRequestClicked -> {
                // TODO(feature-seat-request): cancel seat request
            }
        }
    }
}
