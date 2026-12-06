package org.onmyway.project.feature.chat.presentation.preview

import org.onmyway.project.feature.chat.presentation.ChatHeaderUi
import org.onmyway.project.feature.chat.presentation.ChatItemUi
import org.onmyway.project.feature.chat.presentation.ChatThreadUiState

import org.onmyway.project.feature.chat.presentation.MessageTick

object ChatThreadPreviewData {
    val filled = ChatThreadUiState(
        header = ChatHeaderUi(
            initials = "HR",
            name = "Hamza R.",
            roleLine = "Car owner · CNIC verified",
            rideTitle = "Weekdays · Jinnah Garden to Blue Area",
            rideStatus = "Seat confirmed · leaves 8:05",
            postId = "post-hamza",
        ),
        items = listOf(
            ChatItemUi.System("Hamza approved your seat"),
            ChatItemUi.Message("m1", "Welcome aboard! Pickup is the bus stop right outside the Jinnah Garden main gate.", false, "9:44 PM", MessageTick.NONE, false),
            ChatItemUi.Message("m2", "Perfect, I'll be there by 8:00. Thanks Hamza!", true, "9:45 PM", MessageTick.READ, false),
            ChatItemUi.Message("m3", "Fatima also rides with us from Phase 1. See you tomorrow.", false, "9:47 PM", MessageTick.NONE, false),
        ),
    )

    val empty = ChatThreadUiState()
}
