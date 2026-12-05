package org.onmyway.project.feature.chat.presentation

sealed interface ChatThreadUiIntent {
    data object BackClicked : ChatThreadUiIntent
    data object ReportClicked : ChatThreadUiIntent
    data object RideContextClicked : ChatThreadUiIntent
    data class DraftChanged(val text: String) : ChatThreadUiIntent
    data object SendClicked : ChatThreadUiIntent
    data class QuickReplyClicked(val text: String) : ChatThreadUiIntent
}
