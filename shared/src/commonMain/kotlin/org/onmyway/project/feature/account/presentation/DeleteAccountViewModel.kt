package org.onmyway.project.feature.account.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import org.onmyway.project.core.common.AppError
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.presentation.MviViewModel
import org.onmyway.project.core.presentation.toUserMessage
import org.onmyway.project.domain.model.Booking
import org.onmyway.project.domain.model.BookingStatus
import org.onmyway.project.domain.repository.AccountRepository
import org.onmyway.project.domain.repository.BookingRepository

class DeleteAccountViewModel(
    private val accountRepository: AccountRepository,
    private val bookingRepository: BookingRepository,
    private val clock: Clock = Clock.System,
) : MviViewModel<DeleteAccountUiState, DeleteAccountUiIntent, DeleteAccountUiEffect>(DeleteAccountUiState()) {

    init {
        viewModelScope.launch {
            bookingRepository.observeMyBookings().collectLatest { bookings -> updateRides(bookings) }
        }
        viewModelScope.launch { bookingRepository.refresh() }
    }

    private fun updateRides(bookings: List<Booking>) {
        val weekAgo = clock.now() - 7.days
        val live = bookings.filter { !it.otherMember.deleted }
        val active = live.count { it.status == BookingStatus.CONFIRMED }
        val recent = live
            .filter { it.status == BookingStatus.CONFIRMED || it.updatedAt >= weekAgo }
            .map { it.otherMember.displayName }
            .filter { it.isNotBlank() }
            .distinct()
        setState { copy(activeRides = active, recentRiders = recent) }
    }

    override fun onIntent(intent: DeleteAccountUiIntent) {
        when (intent) {
            is DeleteAccountUiIntent.ConfirmTextChanged -> setState { copy(confirmText = intent.text.take(20)) }
            DeleteAccountUiIntent.DeleteClicked -> delete()
            DeleteAccountUiIntent.DoneAcknowledged -> viewModelScope.launch {
                // The app's session observer then opens the welcome screen.
                accountRepository.endSessionAfterDeletion()
            }
            DeleteAccountUiIntent.ErrorDismissed -> {
                val signOut = currentState.signOutOnDismiss
                setState { copy(errorMessage = null, signOutOnDismiss = false) }
                if (signOut) viewModelScope.launch { accountRepository.endSessionAfterDeletion() }
            }
            DeleteAccountUiIntent.BackClicked -> if (!currentState.deleting && !currentState.done) {
                sendEffect(DeleteAccountUiEffect.Back)
            }
        }
    }

    private fun delete() {
        if (!currentState.canDelete) return
        setState { copy(deleting = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = accountRepository.deleteAccount()) {
                is AppResult.Success -> setState { copy(deleting = false, done = true) }
                is AppResult.Error -> {
                    val sessionGone = result.error is AppError.Auth
                    setState {
                        copy(
                            deleting = false,
                            signOutOnDismiss = sessionGone,
                            errorMessage = if (sessionGone) {
                                "Your session has ended. If your account still exists, sign in again and delete it from Profile."
                            } else {
                                result.error.toUserMessage()
                            },
                        )
                    }
                }
            }
        }
    }
}
