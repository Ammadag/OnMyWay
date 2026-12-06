package org.onmyway.project.feature.chat.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.time.Clock
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.presentation.MviViewModel
import org.onmyway.project.core.presentation.formatChatTime
import org.onmyway.project.core.presentation.initialsOf
import org.onmyway.project.core.presentation.toUserMessage
import org.onmyway.project.domain.model.BookingStatus
import org.onmyway.project.domain.model.ChatMessage
import org.onmyway.project.domain.model.SeatRequestStatus
import org.onmyway.project.domain.model.SyncStatus
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.BookingRepository
import org.onmyway.project.domain.repository.ChatRepository
import org.onmyway.project.domain.repository.SeatRequestRepository
import org.onmyway.project.domain.service.PushTokenProvider

class ChatThreadViewModel(
    val roomId: String,
    private val chatRepository: ChatRepository,
    private val bookingRepository: BookingRepository,
    private val seatRequestRepository: SeatRequestRepository,
    private val authRepository: AuthRepository,
    private val pushTokenProvider: PushTokenProvider,
    private val clock: Clock = Clock.System,
) : MviViewModel<ChatThreadUiState, ChatThreadUiIntent, ChatThreadUiEffect>(ChatThreadUiState()) {

    private var currentMessages: List<ChatMessage> = emptyList()

    init {
        pushTokenProvider.clearNotification(roomId)

        viewModelScope.launch {
            // The room may not be cached yet (e.g. opened from a notification), so load it too.
            launch { chatRepository.refreshRooms() }
            chatRepository.refreshMessages(roomId)
            chatRepository.markRead(roomId)
        }

        viewModelScope.launch {
            combine(
                chatRepository.observeRoom(roomId),
                chatRepository.observeMessages(roomId),
                bookingRepository.observeMyBookings(),
                seatRequestRepository.observeIncoming(),
                seatRequestRepository.observeOutgoing(),
            ) { room, messages, bookings, incomingReqs, outgoingReqs ->
                Tuple5(room, messages, bookings, incomingReqs, outgoingReqs)
            }.distinctUntilChanged().collectLatest { (room, messages, bookings, incomingReqs, outgoingReqs) ->
                run {
                    val myUserId = authRepository.currentUserId()
                    val isConfirmed = bookings.any { it.roomId == roomId && it.status == BookingStatus.CONFIRMED }
                    val isPending = !isConfirmed && (
                        incomingReqs.any { it.roomId == roomId && it.status == SeatRequestStatus.PENDING } ||
                        outgoingReqs.any { it.roomId == roomId && it.status == SeatRequestStatus.PENDING }
                    )

                    val statusStr = when {
                        isConfirmed -> "Confirmed"
                        isPending -> "Request pending"
                        else -> ""
                    }

                    // Messages are shown even before the room details have loaded.
                    val headerUi = if (room == null) null else ChatHeaderUi(
                        initials = initialsOf(room.otherUser.displayName),
                        name = room.otherUser.displayName,
                        roleLine = if (room.otherUser.verified) "CNIC verified" else "Member",
                        rideTitle = room.routeTitle ?: "Direct message",
                        rideStatus = statusStr,
                        postId = room.postId,
                    )

                    val now = clock.now()
                    val systemItem = ChatItemUi.System("Fuel share is settled between you, outside the app.")
                    val messageItems = messages.map { msg ->
                        val mine = myUserId != null && msg.senderId == myUserId
                        val timeStr = formatChatTime(msg.sentAt, now)
                        val statusSuffix = if (mine) {
                            when (msg.syncStatus) {
                                SyncStatus.PENDING -> " · Sending…"
                                SyncStatus.FAILED -> " · Not sent – tap to retry"
                                SyncStatus.CONFLICT -> " · Not sent – tap to retry"
                                SyncStatus.BLOCKED -> " · You can't message this member"
                                SyncStatus.SYNCED -> ""
                            }
                        } else ""

                        ChatItemUi.Message(
                            id = msg.id,
                            text = msg.body,
                            mine = mine,
                            meta = timeStr + statusSuffix,
                        )
                    }

                    // Check if new incoming message arrived to auto markRead
                    val hasNewIncoming = messages.isNotEmpty() &&
                        currentMessages.isNotEmpty() &&
                        messages.last().id != currentMessages.last().id &&
                        messages.last().senderId != myUserId

                    currentMessages = messages

                    if (hasNewIncoming) {
                        viewModelScope.launch { chatRepository.markRead(roomId) }
                    }

                    setState {
                        copy(
                            header = headerUi,
                            items = listOf(systemItem) + messageItems,
                            isLoading = false,
                        )
                    }
                }
            }
        }
    }

    private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)

    override fun onIntent(intent: ChatThreadUiIntent) {
        when (intent) {
            ChatThreadUiIntent.BackClicked -> sendEffect(ChatThreadUiEffect.Back)
            ChatThreadUiIntent.ReportClicked -> sendEffect(ChatThreadUiEffect.OpenReport)
            ChatThreadUiIntent.RideContextClicked -> {
                currentState.header?.postId?.let { sendEffect(ChatThreadUiEffect.OpenPost(it)) }
            }
            is ChatThreadUiIntent.DraftChanged -> setState { copy(draft = intent.text) }
            is ChatThreadUiIntent.QuickReplyClicked -> setState { copy(draft = intent.text) }
            ChatThreadUiIntent.SendClicked -> {
                val draftText = currentState.draft
                if (draftText.isNotBlank()) {
                    viewModelScope.launch {
                        when (val res = chatRepository.sendMessage(roomId, draftText)) {
                            is AppResult.Success -> setState { copy(draft = "") }
                            is AppResult.Error -> setState { copy(message = res.error.toUserMessage()) }
                        }
                    }
                }
            }
            is ChatThreadUiIntent.MessageTapped -> {
                val msg = currentMessages.find { it.id == intent.id }
                if (msg != null && (msg.syncStatus == SyncStatus.FAILED || msg.syncStatus == SyncStatus.CONFLICT)) {
                    viewModelScope.launch { chatRepository.retryMessage(msg.id) }
                }
            }
            ChatThreadUiIntent.MessageShown -> setState { copy(message = null) }
            ChatThreadUiIntent.Poll -> viewModelScope.launch { chatRepository.refreshMessages(roomId) }
        }
    }
}
