package org.onmyway.project.feature.account.presentation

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.collectLatest
import org.koin.compose.koinInject
import org.onmyway.project.core.designsystem.components.DarkHeader
import org.onmyway.project.core.designsystem.components.DialogTone
import org.onmyway.project.core.designsystem.components.IconCircleButton
import org.onmyway.project.core.designsystem.components.OmwButton
import org.onmyway.project.core.designsystem.components.OmwButtonStyle
import org.onmyway.project.core.designsystem.components.OmwCard
import org.onmyway.project.core.designsystem.components.OmwDialog
import org.onmyway.project.core.designsystem.icons.OmwIcons
import org.onmyway.project.core.designsystem.spacing.Spacing
import org.onmyway.project.core.designsystem.theme.OmwShapes
import org.onmyway.project.core.designsystem.theme.OmwTheme
import org.onmyway.project.domain.repository.AccountRepository
import org.onmyway.project.domain.repository.BookingRepository

@Composable
fun DeleteAccountRoute(
    onBack: () -> Unit,
    accountRepository: AccountRepository = koinInject(),
    bookingRepository: BookingRepository = koinInject(),
    viewModel: DeleteAccountViewModel = viewModel { DeleteAccountViewModel(accountRepository, bookingRepository) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                DeleteAccountUiEffect.Back -> onBack()
            }
        }
    }

    DeleteAccountScreen(state = state, onIntent = viewModel::onIntent)
}

@Composable
fun DeleteAccountScreen(
    state: DeleteAccountUiState,
    onIntent: (DeleteAccountUiIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(bottom = Spacing.bottomBarClearance),
    ) {
        DarkHeader {
            IconCircleButton(
                icon = OmwIcons.Back,
                contentDescription = "Back",
                onClick = { onIntent(DeleteAccountUiIntent.BackClicked) },
                onDark = true,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "Delete account", style = type.titleM, color = colors.onInk)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "This can't be undone.", style = type.label, color = colors.onInkMuted)
        }

        val cardModifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 14.dp)

        if (state.activeRides > 0 || state.recentRiders.isNotEmpty()) {
            OmwCard(shape = OmwShapes.cardL, padding = PaddingValues(16.dp), modifier = cardModifier) {
                Text(text = "Before you go", style = type.titleS, color = colors.danger)
                if (state.activeRides > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val rides = if (state.activeRides == 1) "1 active ride" else "${state.activeRides} active rides"
                    Text(
                        text = "You have $rides. They will be cancelled and the other members told that you left.",
                        style = type.body,
                        color = colors.text,
                    )
                }
                if (state.recentRiders.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "You rode with ${state.recentRiders.joinToString(", ")} this week. Check nothing was " +
                            "left behind and message them first if needed: after deleting, they can't reach you.",
                        style = type.body,
                        color = colors.text,
                    )
                }
            }
        }

        OmwCard(shape = OmwShapes.cardL, padding = PaddingValues(16.dp), modifier = cardModifier) {
            Text(text = "What gets deleted", style = type.titleS, color = colors.text)
            Spacer(modifier = Modifier.height(8.dp))
            listOf(
                "Your profile, photo and phone number",
                "Your ride posts and seat requests",
                "All your chats, for both people in them",
                "Your CNIC, licence and car photos and details",
                "Your sign-in. Signing in again with the same Google account starts a new, empty account.",
            ).forEach { Bullet(it) }
        }

        OmwCard(shape = OmwShapes.cardL, padding = PaddingValues(16.dp), modifier = cardModifier) {
            Text(text = "What stays", style = type.titleS, color = colors.text)
            Spacer(modifier = Modifier.height(8.dp))
            Bullet("Rides you shared stay in the other member's history as \"Deleted member\", without your name or photo.")
            Bullet(
                "For 30 days we keep your sign-in email and phone number sealed, only to handle lost property " +
                    "and safety reports. After 30 days they, and any reports about your rides, are deleted.",
            )
        }

        OmwCard(shape = OmwShapes.cardL, padding = PaddingValues(16.dp), modifier = cardModifier) {
            Text(
                text = "Type ${DeleteAccountUiState.CONFIRM_WORD} to confirm",
                style = type.bodyStrong,
                color = colors.text,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = state.confirmText,
                onValueChange = { onIntent(DeleteAccountUiIntent.ConfirmTextChanged(it)) },
                enabled = !state.deleting && !state.done,
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth(),
                textStyle = type.body.copy(color = colors.text),
            )
            Spacer(modifier = Modifier.height(14.dp))
            OmwButton(
                text = if (state.deleting) "Deleting…" else "Delete my account",
                style = OmwButtonStyle.Primary,
                enabled = state.canDelete,
                onClick = { onIntent(DeleteAccountUiIntent.DeleteClicked) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Text(
            text = "Questions? Email ${DeleteAccountUiState.SUPPORT_EMAIL}",
            style = type.label,
            color = colors.textMuted,
            modifier = Modifier.padding(horizontal = 24.dp).padding(top = 14.dp),
        )
    }

    if (state.done) {
        OmwDialog(
            tone = DialogTone.Success,
            title = "Account deleted",
            message = "Your posts, chats, documents and sign-in have been removed. Thanks for commuting with OnMyWay.",
            confirmText = "OK",
            onConfirm = { onIntent(DeleteAccountUiIntent.DoneAcknowledged) },
            onDismiss = { onIntent(DeleteAccountUiIntent.DoneAcknowledged) },
        )
    }

    val error = state.errorMessage
    if (error != null) {
        OmwDialog(
            tone = DialogTone.Error,
            title = if (state.signOutOnDismiss) "Couldn't confirm the deletion" else "Account not deleted",
            message = error,
            confirmText = "OK",
            onConfirm = { onIntent(DeleteAccountUiIntent.ErrorDismissed) },
            onDismiss = { onIntent(DeleteAccountUiIntent.ErrorDismissed) },
        )
    }
}

@Composable
private fun Bullet(text: String) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type
    Row(modifier = Modifier.padding(vertical = 3.dp)) {
        Text(text = "•", style = type.body, color = colors.textMuted)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = text, style = type.body, color = colors.text)
    }
}
