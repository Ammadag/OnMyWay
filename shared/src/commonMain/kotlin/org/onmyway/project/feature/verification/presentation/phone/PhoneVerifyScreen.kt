package org.onmyway.project.feature.verification.presentation.phone

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.collectLatest
import org.koin.compose.koinInject
import org.onmyway.project.core.designsystem.components.DarkHeader
import org.onmyway.project.core.designsystem.components.IconCircleButton
import org.onmyway.project.core.designsystem.components.OmwButton
import org.onmyway.project.core.designsystem.components.OmwCard
import org.onmyway.project.core.designsystem.components.PrivacyNote
import org.onmyway.project.core.designsystem.icons.OmwIcons
import org.onmyway.project.core.designsystem.theme.OmwTheme
import org.onmyway.project.domain.repository.PhoneRepository

@Composable
fun PhoneVerifyRoute(
    onBack: () -> Unit,
    phoneRepository: PhoneRepository = koinInject(),
    viewModel: PhoneVerifyViewModel = viewModel { PhoneVerifyViewModel(phoneRepository) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                PhoneVerifyUiEffect.Back -> onBack()
            }
        }
    }

    PhoneVerifyScreen(
        state = state,
        onIntent = viewModel::onIntent,
    )
}

@Composable
fun PhoneVerifyScreen(
    state: PhoneVerifyUiState,
    onIntent: (PhoneVerifyUiIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            onIntent(PhoneVerifyUiIntent.ErrorDismissed)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.background,
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            DarkHeader {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconCircleButton(
                        icon = OmwIcons.Back,
                        contentDescription = "Back",
                        onClick = { onIntent(PhoneVerifyUiIntent.BackClicked) },
                        onDark = true,
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = "Phone Verification", style = type.titleM, color = colors.onInk)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Verify your Pakistani phone number for safer community commuting.",
                    style = type.label,
                    color = colors.onInkMuted,
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
            ) {
                OmwCard(padding = PaddingValues(16.dp)) {
                    if (state.step == PhoneVerifyStep.EnterPhone) {
                        Text(text = "Enter phone number", style = type.bodyStrong, color = colors.text)
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "+92",
                                style = type.bodyStrong.copy(fontSize = 18.sp),
                                color = colors.text,
                                modifier = Modifier.padding(end = 8.dp),
                            )
                            OutlinedTextField(
                                value = state.phoneInput,
                                onValueChange = { onIntent(PhoneVerifyUiIntent.PhoneInputChanged(it)) },
                                placeholder = { Text("3001234567") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        val canSend = state.phoneInput.length == 10 && state.phoneInput.startsWith("3") && !state.isSendingCode
                        OmwButton(
                            text = if (state.isSendingCode) "Sending code..." else "Send verification code",
                            enabled = canSend,
                            onClick = { onIntent(PhoneVerifyUiIntent.RequestCodeClicked) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Text(text = "Enter 6-digit code sent to +92 ${state.phoneInput}", style = type.bodyStrong, color = colors.text)
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = state.otpInput,
                            onValueChange = { onIntent(PhoneVerifyUiIntent.OtpInputChanged(it)) },
                            placeholder = { Text("123456") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (state.countdownSeconds > 0) {
                                Text(
                                    text = "Resend code in 0:${state.countdownSeconds.toString().padStart(2, '0')}",
                                    style = type.label,
                                    color = colors.textMuted,
                                )
                            } else {
                                TextButton(onClick = { onIntent(PhoneVerifyUiIntent.ResendCodeClicked) }) {
                                    Text(text = "Resend code", color = colors.ink)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        val canVerify = state.otpInput.length == 6 && !state.isVerifyingCode
                        OmwButton(
                            text = if (state.isVerifyingCode) "Verifying..." else "Verify code",
                            enabled = canVerify,
                            onClick = { onIntent(PhoneVerifyUiIntent.VerifyCodeClicked) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                PrivacyNote(text = "Your phone number is kept private and never shown publicly on your profile or posts.")
            }
        }
    }
}
