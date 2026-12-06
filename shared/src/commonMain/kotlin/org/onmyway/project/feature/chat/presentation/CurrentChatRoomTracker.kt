package org.onmyway.project.feature.chat.presentation

import kotlinx.coroutines.flow.MutableStateFlow

object CurrentChatRoomTracker {
    val currentRoomId = MutableStateFlow<String?>(null)
}
