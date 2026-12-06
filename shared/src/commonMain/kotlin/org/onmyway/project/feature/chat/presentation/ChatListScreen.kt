package org.onmyway.project.feature.chat.presentation

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.collectLatest
import org.koin.compose.koinInject
import org.onmyway.project.core.designsystem.components.DarkHeader
import org.onmyway.project.core.designsystem.components.OmwAvatar
import org.onmyway.project.core.designsystem.components.OmwCard
import org.onmyway.project.core.designsystem.components.OmwPill
import org.onmyway.project.core.designsystem.components.PillTone
import org.onmyway.project.core.designsystem.spacing.Spacing
import org.onmyway.project.core.designsystem.theme.OmwTheme
import org.onmyway.project.domain.repository.ChatRepository

@Composable
fun ChatListRoute(
    onOpenThread: (String) -> Unit,
    chatRepository: ChatRepository = koinInject(),
    viewModel: ChatListViewModel = viewModel { ChatListViewModel(chatRepository) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                is ChatListUiEffect.OpenThread -> onOpenThread(effect.roomId)
            }
        }
    }

    // Refresh on every visit, then every few seconds while visible (backup for Realtime).
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                viewModel.onIntent(ChatListUiIntent.Refresh)
                delay(CHAT_LIST_POLL_MS)
            }
        }
    }

    ChatListScreen(
        state = state,
        onIntent = viewModel::onIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(
    state: ChatListUiState,
    onIntent: (ChatListUiIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            onIntent(ChatListUiIntent.MessageShown)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.background,
    ) { paddingValues ->
        PullToRefreshBox(
            isRefreshing = state.isLoading && state.rooms.isNotEmpty(),
            onRefresh = { onIntent(ChatListUiIntent.Refresh) },
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = Spacing.bottomBarClearance),
            ) {
                DarkHeader(spacing = 16.dp) {
                    Text(text = "Messages", style = type.titleL, color = colors.onInk)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Connect with commuters on your route", style = type.label, color = colors.onInkMuted)
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (state.isLoading && state.rooms.isEmpty()) {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.CircularProgressIndicator(color = colors.ink)
                    }
                } else if (state.rooms.isNotEmpty()) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        state.rooms.forEach { room ->
                            val isUnread = room.unread > 0
                            val nameStyle = if (isUnread) type.bodyStrong else type.bodyStrong
                            val msgStyle = if (isUnread) type.bodyStrong.copy(fontSize = 13.sp) else type.body.copy(fontSize = 13.sp)
                            val msgColor = if (isUnread) colors.text else colors.textMuted

                            OmwCard(
                                padding = PaddingValues(14.dp),
                                onClick = { onIntent(ChatListUiIntent.RoomClicked(room.roomId)) },
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OmwAvatar(initials = room.initials, size = 44.dp, tone = room.tone)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = room.name, style = nameStyle, color = colors.text)
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(text = room.contextLine, style = type.label, color = colors.textMuted)
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = room.lastMessage,
                                            style = msgStyle,
                                            color = msgColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(text = room.time, style = type.caption, color = colors.textMuted)
                                        if (room.unread > 0) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            OmwPill(text = "${room.unread}", tone = PillTone.Lime)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        OmwCard {
                            Text(
                                text = "No conversations yet. Message a car owner or rider from their post.",
                                style = type.body,
                                color = colors.textMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val CHAT_LIST_POLL_MS = 10_000L
