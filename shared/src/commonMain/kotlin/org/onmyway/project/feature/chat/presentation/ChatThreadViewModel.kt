package org.onmyway.project.feature.chat.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.time.Clock
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.presentation.MviViewModel
import org.onmyway.project.core.presentation.formatChatDateSeparator
import org.onmyway.project.core.presentation.formatChatTimeOnly
import org.onmyway.project.core.presentation.initialsOf
import org.onmyway.project.core.presentation.toUserMessage
import org.onmyway.project.domain.model.BookingStatus
import org.onmyway.project.domain.model.ChatMessage
import org.onmyway.project.domain.model.SeatRequestStatus
import org.onmyway.project.domain.model.SyncStatus
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.BookingRepository
import org.onmyway.project.domain.repository.ChatRepository
import org.onmyway.project.domain.repository.SafetyRepository
import org.onmyway.project.domain.repository.SeatRequestRepository
import org.onmyway.project.domain.service.PushTokenProvider

class ChatThreadViewModel(
    val roomId: String,
    private val chatRepository: ChatRepository,
    private val bookingRepository: BookingRepository,
    private val seatRequestRepository: SeatRequestRepository,
    private val safetyRepository: SafetyRepository,
    private val authRepository: AuthRepository,
    private val pushTokenProvider: PushTokenProvider,
    private val clock: Clock = Clock.System,
) : MviViewModel<ChatThreadUiState, ChatThreadUiIntent, ChatThreadUiEffect>(ChatThreadUiState()) {

    private var currentMessages: List<ChatMessage> = emptyList()
    private var currentMyLastReadAt: kotlin.time.Instant? = null
    private var otherUserId: String? = null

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
                    if (room != null) otherUserId = room.otherUser.id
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

                    val quickReplies = if (isConfirmed) listOf("Running 5 min late", "At the pickup") else emptyList()

                    val initialMyLastReadAt = currentMyLastReadAt ?: room?.myLastReadAt
                    if (currentMyLastReadAt == null && room?.myLastReadAt != null) {
                        currentMyLastReadAt = room.myLastReadAt
                    }

                    val outItems = mutableListOf<ChatItemUi>()
                    outItems.add(systemItem)

                    var lastDateLabel = ""
                    var unreadDividerInserted = false
                    val unreadCount = messages.count { msg ->
                        msg.senderId != myUserId && (initialMyLastReadAt == null || msg.sentAt > initialMyLastReadAt)
                    }

                    messages.forEach { msg ->
                        val dateLabel = formatChatDateSeparator(msg.sentAt, now)
                        if (dateLabel != lastDateLabel) {
                            outItems.add(ChatItemUi.DateSeparator(dateLabel))
                            lastDateLabel = dateLabel
                        }

                        if (!unreadDividerInserted && unreadCount > 0) {
                            val isUnread = msg.senderId != myUserId && (initialMyLastReadAt == null || msg.sentAt > initialMyLastReadAt)
                            if (isUnread) {
                                outItems.add(ChatItemUi.UnreadDivider(unreadCount))
                                unreadDividerInserted = true
                            }
                        }

                        val mine = myUserId != null && msg.senderId == myUserId
                        val timeStr = formatChatTimeOnly(msg.sentAt)
                        val tick = if (mine) {
                            when (msg.syncStatus) {
                                SyncStatus.PENDING -> MessageTick.PENDING
                                SyncStatus.FAILED, SyncStatus.CONFLICT -> MessageTick.FAILED
                                SyncStatus.BLOCKED -> MessageTick.BLOCKED
                                SyncStatus.SYNCED -> {
                                    val readTime = room?.otherLastReadAt
                                    if (readTime != null && msg.sentAt <= readTime) MessageTick.READ else MessageTick.SENT
                                }
                            }
                        } else MessageTick.NONE

                        val clickable = msg.syncStatus == SyncStatus.FAILED || msg.syncStatus == SyncStatus.CONFLICT

                        outItems.add(
                            ChatItemUi.Message(
                                id = msg.id,
                                text = msg.body,
                                mine = mine,
                                time = timeStr,
                                tick = tick,
                                clickable = clickable
                            )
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
                            items = outItems,
                            isLoading = false,
                            quickReplies = quickReplies,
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
            is ChatThreadUiIntent.ReportSubmitted -> {
                val otherId = otherUserId
                if (otherId == null) {
                    setState { copy(message = "Still loading this chat. Try again in a moment.") }
                } else {
                    viewModelScope.launch {
                        when (val res = safetyRepository.reportUser(otherId, currentState.header?.postId, null, intent.reason, intent.details)) {
                            is AppResult.Success -> setState { copy(message = "Report submitted. Thank you.") }
                            is AppResult.Error -> setState { copy(message = res.error.toUserMessage()) }
                        }
                    }
                }
            }
            ChatThreadUiIntent.BlockSubmitted -> {
                val otherId = otherUserId
                if (otherId == null) {
                    setState { copy(message = "Still loading this chat. Try again in a moment.") }
                } else {
                    viewModelScope.launch {
                        when (val res = safetyRepository.blockUser(otherId)) {
                            is AppResult.Success -> {
                                setState { copy(message = "Member blocked.") }
                                sendEffect(ChatThreadUiEffect.Back)
                            }
                            is AppResult.Error -> setState { copy(message = res.error.toUserMessage()) }
                        }
                    }
                }
            }
            ChatThreadUiIntent.LoadOlder -> {
                if (!currentState.isLoadingOlder && currentState.hasMoreOlder) {
                    setState { copy(isLoadingOlder = true) }
                    viewModelScope.launch {
                        when (val res = chatRepository.loadOlder(roomId)) {
                            is AppResult.Success -> {
                                setState { copy(isLoadingOlder = false, hasMoreOlder = res.data) }
                            }
                            is AppResult.Error -> {
                                setState { copy(isLoadingOlder = false) }
                            }
                        }
                    }
                }
            }
        }
    }
}
