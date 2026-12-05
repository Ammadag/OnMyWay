package org.onmyway.project.feature.post_detail.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.presentation.MviViewModel
import org.onmyway.project.core.presentation.toPostDetailUi
import org.onmyway.project.core.presentation.toUserMessage
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.MatchingRepository

class PostDetailViewModel(
    val postId: String,
    private val matchingRepository: MatchingRepository,
    private val authRepository: AuthRepository,
) : MviViewModel<PostDetailUiState, PostDetailUiIntent, PostDetailUiEffect>(
    initialState = PostDetailUiState(isLoading = true)
) {
    init {
        loadPost()
    }

    private fun loadPost() {
        viewModelScope.launch {
            setState { copy(isLoading = true, notFound = false, message = null) }
            when (val result = matchingRepository.getFeedPost(postId)) {
                is AppResult.Success -> {
                    val feedPost = result.data
                    val currentUserId = authRepository.currentUserId()
                    val isOwn = currentUserId != null && currentUserId == feedPost.owner.id
                    setState {
                        copy(
                            isLoading = false,
                            post = feedPost.toPostDetailUi(),
                            isOwnPost = isOwn,
                        )
                    }
                }
                is AppResult.Error -> {
                    val userMsg = result.error.toUserMessage()
                    setState {
                        copy(
                            isLoading = false,
                            notFound = true,
                            message = userMsg,
                        )
                    }
                }
            }
        }
    }

    override fun onIntent(intent: PostDetailUiIntent) {
        when (intent) {
            PostDetailUiIntent.BackClicked -> sendEffect(PostDetailUiEffect.Back)
            PostDetailUiIntent.RetryClicked -> loadPost()
            PostDetailUiIntent.MessageShown -> setState { copy(message = null) }
            PostDetailUiIntent.MessageClicked -> {
                // Wired in Phase 4.6
            }
            PostDetailUiIntent.RequestSeatClicked -> {
                // Wired in Phase 3.5
            }
            PostDetailUiIntent.SeatDialogDismissed -> setState { copy(seatDialog = null) }
            is PostDetailUiIntent.SeatCountChanged -> {
                currentState.seatDialog?.let { dialog ->
                    setState { copy(seatDialog = dialog.copy(seats = intent.seats)) }
                }
            }
            is PostDetailUiIntent.SeatNoteChanged -> {
                currentState.seatDialog?.let { dialog ->
                    setState { copy(seatDialog = dialog.copy(note = intent.note)) }
                }
            }
            PostDetailUiIntent.ConfirmSeatRequestClicked -> {
                // Wired in Phase 3.5
            }
            PostDetailUiIntent.CancelRequestClicked -> {
                // Wired in Phase 3.5
            }
        }
    }
}
