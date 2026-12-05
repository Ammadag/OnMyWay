package org.onmyway.project.feature.post_detail.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.collectLatest
import org.koin.compose.koinInject
import org.onmyway.project.core.designsystem.components.AvatarTone
import org.onmyway.project.core.designsystem.components.DarkHeader
import org.onmyway.project.core.designsystem.components.IconCircleButton
import org.onmyway.project.core.designsystem.components.InfoRow
import org.onmyway.project.core.designsystem.components.OmwAvatar
import org.onmyway.project.core.designsystem.components.OmwButton
import org.onmyway.project.core.designsystem.components.OmwButtonStyle
import org.onmyway.project.core.designsystem.components.OmwCard
import org.onmyway.project.core.designsystem.components.OmwPill
import org.onmyway.project.core.designsystem.components.PillTone
import org.onmyway.project.core.designsystem.components.PrivacyNote
import org.onmyway.project.core.designsystem.components.RouteMapArt
import org.onmyway.project.core.designsystem.components.RouteMapStyle
import org.onmyway.project.core.designsystem.components.StatTile
import org.onmyway.project.core.designsystem.components.Stepper
import org.onmyway.project.core.designsystem.components.SystemPill
import org.onmyway.project.core.designsystem.icons.OmwIcons
import org.onmyway.project.core.designsystem.theme.OmwShapes
import org.onmyway.project.core.designsystem.theme.OmwTheme
import org.onmyway.project.domain.model.SeatRequestStatus
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.ChatRepository
import org.onmyway.project.domain.repository.MatchingRepository
import org.onmyway.project.domain.repository.SeatRequestRepository

@Composable
fun PostDetailRoute(
    postId: String,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    matchingRepository: MatchingRepository = koinInject(),
    seatRequestRepository: SeatRequestRepository = koinInject(),
    chatRepository: ChatRepository = koinInject(),
    authRepository: AuthRepository = koinInject(),
    viewModel: PostDetailViewModel = viewModel {
        PostDetailViewModel(postId, matchingRepository, seatRequestRepository, chatRepository, authRepository)
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                PostDetailUiEffect.Back -> onBack()
                is PostDetailUiEffect.OpenChat -> onOpenChat(effect.roomId)
            }
        }
    }

    PostDetailScreen(
        state = state,
        onIntent = viewModel::onIntent,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostDetailScreen(
    state: PostDetailUiState,
    onIntent: (PostDetailUiIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            onIntent(PostDetailUiIntent.MessageShown)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.background,
    ) { paddingValues ->
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = colors.ink)
                }
            }
            state.notFound || state.post == null -> {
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
                                onClick = { onIntent(PostDetailUiIntent.BackClicked) },
                                onDark = true,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier.weight(1f).padding(20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("This post isn't available", style = type.titleS, color = colors.text)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("It may have been paused or removed.", style = type.body, color = colors.textMuted)
                            Spacer(modifier = Modifier.height(16.dp))
                            OmwButton("Back to Today", OmwButtonStyle.Primary, onClick = { onIntent(PostDetailUiIntent.BackClicked) })
                        }
                    }
                }
            }
            else -> {
                val post = state.post
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 100.dp),
                    ) {
                        // 1. Top Map Box
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp),
                        ) {
                            RouteMapArt(style = RouteMapStyle.Full, showPickupArea = true)

                            // Back button
                            Box(
                                modifier = Modifier
                                    .windowInsetsPadding(WindowInsets.statusBars)
                                    .padding(start = 16.dp, top = 16.dp),
                            ) {
                                IconCircleButton(
                                    icon = OmwIcons.Back,
                                    contentDescription = "Back",
                                    onClick = { onIntent(PostDetailUiIntent.BackClicked) },
                                    onDark = true,
                                )
                            }
                        }

                        // 2. Sheet Content
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = (-28).dp)
                                .clip(OmwShapes.sheetTop)
                                .background(colors.background)
                                .padding(top = 22.dp, start = 20.dp, end = 20.dp),
                        ) {
                            OmwPill(
                                text = post.badgeText,
                                tone = if (post.isOffer) PillTone.Lime else PillTone.Violet,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = post.title, style = type.titleM, color = colors.text)

                            Spacer(modifier = Modifier.height(14.dp))

                            // 3 Stat tiles
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                StatTile("Leaves", post.leaveTime, modifier = Modifier.weight(1f))
                                StatTile(post.arriveLabel, post.arriveTime, modifier = Modifier.weight(1f))
                                StatTile("Seats left", post.seatsText, modifier = Modifier.weight(1f))
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Owner card
                            OmwCard(shape = OmwShapes.cardL, padding = PaddingValues(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val avatarTone = if (post.isOffer) AvatarTone.Lime else AvatarTone.Violet
                                    OmwAvatar(post.ownerInitials, 52.dp, avatarTone)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(post.ownerName, style = type.bodyStrongL)
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(post.ownerLine, style = type.label, color = colors.textMuted)
                                    }
                                }

                                if (post.badges.isNotEmpty() || post.features.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(12.dp))

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        post.badges.forEach { badge ->
                                            OmwPill(badge, PillTone.Ink)
                                        }
                                        post.features.forEach { feature ->
                                            OmwPill(feature, PillTone.Neutral)
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Info rows
                            Column(
                                modifier = Modifier.padding(horizontal = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                post.rows.forEach { (label, value) ->
                                    InfoRow(label, value)
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            PrivacyNote(post.privacyText, modifier = Modifier.padding(horizontal = 4.dp))
                        }
                    }

                    // Bottom Bar
                    if (!state.isOwnPost) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(colors.background)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!post.isOffer) {
                                // Ride request: wide "Message ${firstName}" button
                                OmwButton(
                                    text = "Message ${post.ownerFirstName}",
                                    style = OmwButtonStyle.Primary,
                                    leadingIcon = OmwIcons.Chats,
                                    large = true,
                                    enabled = !state.busy,
                                    onClick = { onIntent(PostDetailUiIntent.MessageClicked) },
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                // Ride offer
                                when (state.requestStatus) {
                                    SeatRequestStatus.PENDING -> {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Request sent · waiting for ${post.ownerFirstName}",
                                                style = type.bodyStrong,
                                                color = colors.text,
                                            )
                                            Text(
                                                text = "Cancel request",
                                                style = type.label.copy(color = colors.danger),
                                                modifier = Modifier.clickable(enabled = !state.busy) {
                                                    onIntent(PostDetailUiIntent.CancelRequestClicked)
                                                },
                                            )
                                        }
                                    }
                                    SeatRequestStatus.APPROVED -> {
                                        Text(
                                            text = "Seat confirmed",
                                            style = type.bodyStrong,
                                            color = colors.lime,
                                            modifier = Modifier.padding(end = 12.dp),
                                        )
                                        OmwButton(
                                            text = "Message ${post.ownerFirstName}",
                                            style = OmwButtonStyle.Primary,
                                            leadingIcon = OmwIcons.Chats,
                                            large = true,
                                            enabled = !state.busy,
                                            onClick = { onIntent(PostDetailUiIntent.MessageClicked) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    else -> {
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(OmwShapes.cardS)
                                                .background(colors.surface)
                                                .clickable(enabled = !state.busy) { onIntent(PostDetailUiIntent.MessageClicked) },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = OmwIcons.Chats,
                                                contentDescription = "Message ${post.ownerFirstName}",
                                                modifier = Modifier.size(22.dp),
                                                tint = colors.text,
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(10.dp))

                                        val isFull = post.seatsText.startsWith("0 ")
                                        val buttonText = if (isFull) "Full" else "Request a seat"
                                        OmwButton(
                                            text = buttonText,
                                            style = OmwButtonStyle.Primary,
                                            large = true,
                                            enabled = !isFull && !state.busy,
                                            onClick = { onIntent(PostDetailUiIntent.RequestSeatClicked) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(colors.background)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            SystemPill("This is your post")
                        }
                    }

                    // Seat Dialog
                    if (state.seatDialog != null) {
                        val dialog = state.seatDialog
                        AlertDialog(
                            onDismissRequest = { onIntent(PostDetailUiIntent.SeatDialogDismissed) },
                            title = { Text("Request a seat") },
                            text = {
                                Column {
                                    Text("How many seats do you need?", style = type.label, color = colors.textMuted)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Stepper(
                                        value = dialog.seats,
                                        onDecrement = { onIntent(PostDetailUiIntent.SeatCountChanged((dialog.seats - 1).coerceAtLeast(1))) },
                                        onIncrement = { onIntent(PostDetailUiIntent.SeatCountChanged((dialog.seats + 1).coerceAtMost(dialog.maxSeats))) },
                                        min = 1,
                                        max = dialog.maxSeats,
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedTextField(
                                        value = dialog.note,
                                        onValueChange = { if (it.length <= 280) onIntent(PostDetailUiIntent.SeatNoteChanged(it)) },
                                        placeholder = { Text("Note for ${post.ownerFirstName} (optional)") },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = OmwShapes.cardS,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            unfocusedBorderColor = colors.line,
                                            focusedBorderColor = colors.ink,
                                        ),
                                    )
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { onIntent(PostDetailUiIntent.ConfirmSeatRequestClicked) }) {
                                    Text("Confirm", color = colors.ink)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { onIntent(PostDetailUiIntent.SeatDialogDismissed) }) {
                                    Text("Cancel", color = colors.textMuted)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
