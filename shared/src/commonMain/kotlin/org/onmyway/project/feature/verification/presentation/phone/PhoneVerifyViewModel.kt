package org.onmyway.project.feature.verification.presentation.phone

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.onmyway.project.core.common.AppError
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.presentation.MviViewModel
import org.onmyway.project.core.presentation.toUserMessage
import org.onmyway.project.domain.repository.PhoneRepository

class PhoneVerifyViewModel(
    private val phoneRepository: PhoneRepository,
) : MviViewModel<PhoneVerifyUiState, PhoneVerifyUiIntent, PhoneVerifyUiEffect>(
    PhoneVerifyUiState()
) {

    private var countdownJob: Job? = null

    override fun onIntent(intent: PhoneVerifyUiIntent) {
        when (intent) {
            is PhoneVerifyUiIntent.PhoneInputChanged -> {
                val digits = intent.text.filter { it.isDigit() }.take(10)
                setState { copy(phoneInput = digits) }
            }
            is PhoneVerifyUiIntent.OtpInputChanged -> {
                val digits = intent.text.filter { it.isDigit() }.take(6)
                setState { copy(otpInput = digits) }
            }
            PhoneVerifyUiIntent.RequestCodeClicked -> requestCode()
            PhoneVerifyUiIntent.ResendCodeClicked -> requestCode()
            PhoneVerifyUiIntent.VerifyCodeClicked -> verifyCode()
            PhoneVerifyUiIntent.BackClicked -> {
                if (currentState.step == PhoneVerifyStep.EnterOtp) {
                    setState { copy(step = PhoneVerifyStep.EnterPhone) }
                } else {
                    sendEffect(PhoneVerifyUiEffect.Back)
                }
            }
            PhoneVerifyUiIntent.ErrorDismissed -> setState { copy(errorMessage = null) }
        }
    }

    private fun requestCode() {
        val raw = currentState.phoneInput.trim()
        if (raw.length != 10 || !raw.startsWith("3")) {
            setState { copy(errorMessage = "Enter a valid 10-digit number starting with 3 (e.g. 3001234567)") }
            return
        }

        val e164 = "+92$raw"
        setState { copy(isSendingCode = true, errorMessage = null) }

        viewModelScope.launch {
            when (val res = phoneRepository.requestCode(e164)) {
                is AppResult.Success -> {
                    setState {
                        copy(
                            isSendingCode = false,
                            step = PhoneVerifyStep.EnterOtp,
                            countdownSeconds = 30,
                        )
                    }
                    startCountdown()
                }
                is AppResult.Error -> {
                    val msg = mapError(res.error)
                    setState { copy(isSendingCode = false, errorMessage = msg) }
                }
            }
        }
    }

    private fun verifyCode() {
        val code = currentState.otpInput.trim()
        if (code.length != 6) {
            setState { copy(errorMessage = "Enter the 6-digit verification code.") }
            return
        }

        val e164 = "+92${currentState.phoneInput.trim()}"
        setState { copy(isVerifyingCode = true, errorMessage = null) }

        viewModelScope.launch {
            when (val res = phoneRepository.verifyCode(e164, code)) {
                is AppResult.Success -> {
                    setState { copy(isVerifyingCode = false, isSuccess = true, errorMessage = "Phone verified successfully!") }
                    delay(1200)
                    sendEffect(PhoneVerifyUiEffect.Back)
                }
                is AppResult.Error -> {
                    val msg = mapError(res.error)
                    setState { copy(isVerifyingCode = false, errorMessage = msg) }
                }
            }
        }
    }

    private fun startCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            while (currentState.countdownSeconds > 0) {
                delay(1000)
                setState { copy(countdownSeconds = (countdownSeconds - 1).coerceAtLeast(0)) }
            }
        }
    }

    private fun mapError(error: AppError): String = when {
        error is AppError.Offline -> "You're offline. Check your connection and try again."
        error.toUserMessage().contains("rate limit", ignoreCase = true) -> "Too many attempts, try again in a minute"
        error.toUserMessage().contains("invalid", ignoreCase = true) || error.toUserMessage().contains("expired", ignoreCase = true) -> "That code didn't work"
        else -> "Phone verification isn't available yet."
    }
}
