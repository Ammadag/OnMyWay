package org.onmyway.project.feature.chat.presentation

sealed interface ChatThreadUiIntent {
    data object BackClicked : ChatThreadUiIntent
    data object ReportClicked : ChatThreadUiIntent
    data object RideContextClicked : ChatThreadUiIntent
    data class DraftChanged(val text: String) : ChatThreadUiIntent
    data object SendClicked : ChatThreadUiIntent
    data class QuickReplyClicked(val text: String) : ChatThreadUiIntent
    data class MessageTapped(val id: String) : ChatThreadUiIntent
    data object MessageShown : ChatThreadUiIntent
    data object LoadOlder : ChatThreadUiIntent
    data class ReportSubmitted(val reason: org.onmyway.project.domain.model.ReportReason, val details: String?) : ChatThreadUiIntent
    data object BlockSubmitted : ChatThreadUiIntent
    /** Screen is visible: fetch new messages (backup for Realtime). */
    data object Poll : ChatThreadUiIntent
}
