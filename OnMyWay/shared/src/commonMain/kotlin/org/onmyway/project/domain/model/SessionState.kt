package org.onmyway.project.domain.model

sealed interface SessionState {
    data object Unknown : SessionState
    data object SignedOut : SessionState
    data class SignedIn(val userId: String) : SessionState
}
