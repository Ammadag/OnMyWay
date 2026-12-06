package org.onmyway.project.feature.chat.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.time.Clock
import org.onmyway.project.core.designsystem.components.AvatarTone
import org.onmyway.project.core.presentation.MviViewModel
import org.onmyway.project.core.presentation.formatChatTime
import org.onmyway.project.core.presentation.initialsOf
import org.onmyway.project.domain.repository.ChatRepository

class ChatListViewModel(
    private val chatRepository: ChatRepository,
    private val clock: Clock = Clock.System,
) : MviViewModel<ChatListUiState, ChatListUiIntent, ChatListUiEffect>(ChatListUiState()) {

    init {
        viewModelScope.launch {
            chatRepository.observeRooms().collectLatest { rooms ->
                val now = clock.now()
                val mapped = rooms.map { room ->
                    val initials = initialsOf(room.otherUser.displayName)
                    val tone = if (room.otherUser.id.hashCode() % 2 == 0) AvatarTone.Lime else AvatarTone.Violet
                    val context = room.routeTitle ?: "Direct message"
                    val msgText = when {
                        room.lastMessagePreview != null -> {
                            val prefix = if (room.lastMessageFromMe) "You: " else ""
                            prefix + room.lastMessagePreview
                        }
                        else -> "No messages yet"
                    }
                    val timeStr = if (room.lastMessageAt != null) formatChatTime(room.lastMessageAt, now) else ""

                    ChatRoomRowUi(
                        roomId = room.id,
                        initials = initials,
                        tone = tone,
                        name = room.otherUser.displayName,
                        contextLine = context,
                        lastMessage = msgText,
                        time = timeStr,
                        unread = room.unreadCount,
                    )
                }
                setState { copy(rooms = mapped, isLoading = false) }
            }
        }

        viewModelScope.launch {
            chatRepository.refreshRooms()
        }
    }

    override fun onIntent(intent: ChatListUiIntent) {
        when (intent) {
            is ChatListUiIntent.RoomClicked -> sendEffect(ChatListUiEffect.OpenThread(intent.roomId))
            ChatListUiIntent.MessageShown -> setState { copy(message = null) }
            ChatListUiIntent.Refresh -> viewModelScope.launch { chatRepository.refreshRooms() }
        }
    }
}
