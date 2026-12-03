package org.onmyway.project.feature.post_detail.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.collectLatest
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
import org.onmyway.project.core.designsystem.icons.OmwIcons
import org.onmyway.project.core.designsystem.theme.OmwShapes
import org.onmyway.project.core.designsystem.theme.OmwTheme

@Composable
fun PostDetailRoute(
    postId: String,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    viewModel: PostDetailViewModel = viewModel { PostDetailViewModel(postId) },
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

    when {
        state.isLoading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(colors.background),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = colors.ink)
            }
        }
        state.notFound || state.post == null -> {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .background(colors.background),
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
                modifier = modifier
                    .fillMaxSize()
                    .background(colors.background),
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

                        // Map labels
                        OmwPill(
                            text = "Pickup area · approx.",
                            tone = PillTone.Lime,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 36.dp, top = 222.dp),
                        )
                        Text(
                            text = "Blue Area",
                            style = type.labelStrong,
                            color = colors.onInk,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(end = 20.dp, top = 98.dp),
                        )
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
                            StatTile("Arrives", post.arriveTime, modifier = Modifier.weight(1f))
                            StatTile("Seats left", post.seatsText, modifier = Modifier.weight(1f))
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Owner card
                        OmwCard(shape = OmwShapes.cardL, padding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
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

                // 3. Pinned bottom bar
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(colors.background)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(OmwShapes.cardS)
                            .background(colors.surface)
                            .clickable { onIntent(PostDetailUiIntent.MessageClicked) },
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

                    if (!state.requestSent) {
                        OmwButton(
                            text = "Request a seat",
                            style = OmwButtonStyle.Primary,
                            large = true,
                            onClick = { onIntent(PostDetailUiIntent.RequestSeatClicked) },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        OmwButton(
                            text = "Request sent · waiting for ${post.ownerFirstName}",
                            style = OmwButtonStyle.Secondary,
                            large = true,
                            onClick = { onIntent(PostDetailUiIntent.CancelRequestClicked) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}
