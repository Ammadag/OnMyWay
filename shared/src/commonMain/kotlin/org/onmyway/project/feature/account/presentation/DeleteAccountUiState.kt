package org.onmyway.project.feature.account.presentation

data class DeleteAccountUiState(
    /** Confirmed rides that will be cancelled (the other members are told). */
    val activeRides: Int = 0,
    /** Short names of members shared a ride with in the last 7 days (lost-property reminder). */
    val recentRiders: List<String> = emptyList(),
    val confirmText: String = "",
    val deleting: Boolean = false,
    /** Deleted on the server; the confirmation is showing. */
    val done: Boolean = false,
    val errorMessage: String? = null,
    /** After this error the session is gone anyway, so dismissing it signs out. */
    val signOutOnDismiss: Boolean = false,
) {
    val canDelete: Boolean get() = confirmText.trim().equals(CONFIRM_WORD, ignoreCase = true) && !deleting && !done

    companion object {
        const val CONFIRM_WORD = "DELETE"
        const val SUPPORT_EMAIL = "factostic@gmail.com"
    }
}
