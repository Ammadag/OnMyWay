package org.onmyway.project.feature.post_detail.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.presentation.MviViewModel
import org.onmyway.project.core.presentation.toPostDetailUi
import org.onmyway.project.core.presentation.toUserMessage
import org.onmyway.project.domain.model.CommutePostDetails
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.ChatRepository
import org.onmyway.project.domain.repository.MatchingRepository
import org.onmyway.project.domain.repository.SeatRequestRepository

class PostDetailViewModel(
    val postId: String,
    private val matchingRepository: MatchingRepository,
    private val seatRequestRepository: SeatRequestRepository,
    private val chatRepository: ChatRepository,
    private val authRepository: AuthRepository,
) : MviViewModel<PostDetailUiState, PostDetailUiIntent, PostDetailUiEffect>(
    initialState = PostDetailUiState(isLoading = true)
) {
    private var outgoingRequestId: String? = null
    private var currentRoomId: String? = null
    private var availableSeats: Int = 1

    init {
        loadPost()

        viewModelScope.launch {
            seatRequestRepository.observeMyRequestFor(postId).collectLatest { req ->
                outgoingRequestId = req?.id
                currentRoomId = req?.roomId
                setState { copy(requestStatus = req?.status) }
            }
        }
    }

    private fun loadPost() {
        viewModelScope.launch {
            setState { copy(isLoading = true, notFound = false, message = null) }
            when (val result = matchingRepository.getFeedPost(postId)) {
                is AppResult.Success -> {
                    val feedPost = result.data
                    val currentUserId = authRepository.currentUserId()
                    val isOwn = currentUserId != null && currentUserId == feedPost.owner.id
                    availableSeats = (feedPost.details as? CommutePostDetails.Offer)?.availableSeats ?: 1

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
                val knownRoomId = currentRoomId
                if (knownRoomId != null) {
                    sendEffect(PostDetailUiEffect.OpenChat(knownRoomId))
                } else {
                    setState { copy(busy = true) }
                    viewModelScope.launch {
                        when (val res = chatRepository.openRoomForPost(postId)) {
                            is AppResult.Success -> {
                                setState { copy(busy = false) }
                                sendEffect(PostDetailUiEffect.OpenChat(res.data))
                            }
                            is AppResult.Error -> {
                                setState { copy(busy = false, message = res.error.toUserMessage()) }
                            }
                        }
                    }
                }
            }
            PostDetailUiIntent.RequestSeatClicked -> {
                val maxS = minOf(4, availableSeats.coerceAtLeast(1))
                setState { copy(seatDialog = SeatDialogUi(seats = 1, maxSeats = maxS, note = "")) }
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
                val dialog = currentState.seatDialog
                if (dialog != null) {
                    setState { copy(seatDialog = null, busy = true) }
                    viewModelScope.launch {
                        val noteText = dialog.note.ifBlank { null }
                        when (val res = seatRequestRepository.requestSeat(postId, dialog.seats, noteText)) {
                            is AppResult.Success -> setState { copy(busy = false) }
                            is AppResult.Error -> setState { copy(busy = false, message = res.error.toUserMessage()) }
                        }
                    }
                }
            }
            PostDetailUiIntent.CancelRequestClicked -> {
                val reqId = outgoingRequestId
                if (reqId != null) {
                    setState { copy(busy = true) }
                    viewModelScope.launch {
                        when (val res = seatRequestRepository.cancel(reqId)) {
                            is AppResult.Success -> setState { copy(busy = false) }
                            is AppResult.Error -> setState { copy(busy = false, message = res.error.toUserMessage()) }
                        }
                    }
                }
            }
        }
    }
}
