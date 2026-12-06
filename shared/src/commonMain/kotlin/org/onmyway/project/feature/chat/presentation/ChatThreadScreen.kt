package org.onmyway.project.feature.chat.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.animation.AnimatedVisibility
import kotlinx.coroutines.launch
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.collectLatest
import org.koin.compose.koinInject
import org.onmyway.project.core.designsystem.components.AvatarTone
import org.onmyway.project.core.designsystem.components.ChatComposer
import org.onmyway.project.core.designsystem.components.DarkHeader
import org.onmyway.project.core.designsystem.components.IconCircleButton
import org.onmyway.project.core.designsystem.components.MessageBubble
import org.onmyway.project.core.designsystem.components.MessageMeta
import org.onmyway.project.core.designsystem.components.OmwAvatar
import org.onmyway.project.core.designsystem.components.PrivacyNote
import org.onmyway.project.core.designsystem.components.QuickReplyChip
import org.onmyway.project.core.designsystem.components.SystemPill
import org.onmyway.project.core.designsystem.icons.OmwIcons
import org.onmyway.project.core.designsystem.theme.OmwShapes
import org.onmyway.project.core.designsystem.theme.OmwTheme
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.BookingRepository
import org.onmyway.project.domain.repository.ChatRepository
import org.onmyway.project.domain.repository.SeatRequestRepository
import org.onmyway.project.domain.repository.SafetyRepository
import org.onmyway.project.domain.service.PushTokenProvider

@Composable
fun ChatThreadRoute(
    roomId: String,
    onBack: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenReport: () -> Unit = {},
    chatRepository: ChatRepository = koinInject(),
    bookingRepository: BookingRepository = koinInject(),
    seatRequestRepository: SeatRequestRepository = koinInject(),
    safetyRepository: SafetyRepository = koinInject(),
    authRepository: AuthRepository = koinInject(),
    pushTokenProvider: PushTokenProvider = koinInject(),
    viewModel: ChatThreadViewModel = viewModel {
        ChatThreadViewModel(roomId, chatRepository, bookingRepository, seatRequestRepository, safetyRepository, authRepository, pushTokenProvider)
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                ChatThreadUiEffect.Back -> onBack()
                is ChatThreadUiEffect.OpenPost -> onOpenPost(effect.postId)
                ChatThreadUiEffect.OpenReport -> onOpenReport()
            }
        }
    }

    // Realtime normally pushes new messages; this keeps the thread fresh even if it misses one.
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            try {
                CurrentChatRoomTracker.currentRoomId.value = roomId
                while (true) {
                    delay(CHAT_THREAD_POLL_MS)
                    viewModel.onIntent(ChatThreadUiIntent.Poll)
                }
            } finally {
                if (CurrentChatRoomTracker.currentRoomId.value == roomId) {
                    CurrentChatRoomTracker.currentRoomId.value = null
                }
            }
        }
    }

    ChatThreadScreen(
        state = state,
        onIntent = viewModel::onIntent,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatThreadScreen(
    state: ChatThreadUiState,
    onIntent: (ChatThreadUiIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    var showReportSheet by remember { mutableStateOf(false) }
    val isFirstLoad = remember { androidx.compose.runtime.mutableStateOf(true) }
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    val isAtBottom = remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) true
            else visibleItems.last().index >= layoutInfo.totalItemsCount - 1
        }
    }

    var unreadNewMessagesCount by remember { mutableStateOf(0) }
    var lastSeenItemCount by remember { mutableStateOf(state.items.size) }

    LaunchedEffect(state.items.size) {
        if (state.items.size > lastSeenItemCount) {
            if (!isAtBottom.value) {
                unreadNewMessagesCount += (state.items.size - lastSeenItemCount)
            }
        }
        lastSeenItemCount = state.items.size
    }

    LaunchedEffect(isAtBottom.value) {
        if (isAtBottom.value) {
            unreadNewMessagesCount = 0
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .collect { firstIndex ->
                if (firstIndex == 0 && state.hasMoreOlder && !state.isLoadingOlder && !state.isLoading && state.items.isNotEmpty()) {
                    onIntent(ChatThreadUiIntent.LoadOlder)
                }
            }
    }

    // Keep the newest message in view when one is sent or received.
    val lastItemKey = (state.items.lastOrNull() as? ChatItemUi.Message)?.id
    LaunchedEffect(state.items.size, lastItemKey) {
        if (state.items.isNotEmpty()) {
            if (isFirstLoad.value) {
                listState.scrollToItem(state.items.lastIndex)
                isFirstLoad.value = false
            } else {
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                if (lastVisible >= state.items.lastIndex - 2) {
                    listState.animateScrollToItem(state.items.lastIndex)
                }
            }
        }
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            onIntent(ChatThreadUiIntent.MessageShown)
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
                .padding(paddingValues)
                .imePadding(),
        ) {
            // 1. DarkHeader
            DarkHeader(spacing = 12.dp) {
                val header = state.header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable { onIntent(ChatThreadUiIntent.BackClicked) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(imageVector = OmwIcons.Back, contentDescription = "Back", tint = colors.onInk)
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(OmwShapes.cardS)
                            .clickable(enabled = header?.postId != null) { onIntent(ChatThreadUiIntent.RideContextClicked) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OmwAvatar(
                            initials = header?.initials ?: "??",
                            size = 42.dp,
                            tone = AvatarTone.Lime,
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = header?.name ?: "Chat", style = type.bodyStrongL, color = colors.onInk)
                            if (header != null) {
                                Text(text = header.roleLine, style = type.label, color = colors.onInkMuted)
                            }
                        }
                    }

                    IconCircleButton(
                        icon = OmwIcons.Shield,
                        onClick = { showReportSheet = true },
                        contentDescription = "Report or Block",
                        onDark = true,
                    )

                    // TODO(Batch 2): Un-hide Report/Block button here when ready
                }

                if (header != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(OmwShapes.cardS)
                            .background(colors.inkRaised)
                            .clickable { onIntent(ChatThreadUiIntent.RideContextClicked) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(colors.lime),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = header.rideTitle, style = type.labelStrong.copy(fontSize = 13.sp), color = colors.onInk)
                            Text(text = header.rideStatus, style = type.label, color = colors.onInkMuted)
                        }
                        Icon(imageVector = OmwIcons.Chevron, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.onInkMuted)
                    }
                }
            }

            // 2. Messages List
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (state.isLoadingOlder) {
                        item(key = "loading_older") {
                            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(24.dp), color = colors.ink)
                            }
                        }
                    }

                    if (state.isLoading && state.items.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                                androidx.compose.material3.CircularProgressIndicator(color = colors.ink)
                            }
                        }
                    } else if (state.items.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                                PrivacyNote(text = "Say hello to start planning your commute.")
                            }
                        }
                    } else {
                        items(state.items, key = { it.key }) { item ->
                            when (item) {
                                is ChatItemUi.System -> SystemPill(text = item.text)
                                is ChatItemUi.DateSeparator -> SystemPill(text = item.label, modifier = Modifier.padding(vertical = 4.dp))
                                is ChatItemUi.UnreadDivider -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                    ) {
                                        Box(modifier = Modifier.weight(1f).height(1.dp).background(colors.lime))
                                        Text(
                                            text = if (item.count == 1) "1 new message" else "${item.count} new messages",
                                            style = type.label,
                                            color = colors.lime,
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        )
                                        Box(modifier = Modifier.weight(1f).height(1.dp).background(colors.lime))
                                    }
                                }
                                is ChatItemUi.Message -> {
                                    val align = if (item.mine) Alignment.End else Alignment.Start
                                    val bubbleMod = Modifier.combinedClickable(
                                        onClick = { 
                                            if (item.clickable) onIntent(ChatThreadUiIntent.MessageTapped(item.id)) 
                                        },
                                        onLongClick = {
                                            clipboardManager.setText(AnnotatedString(item.text))
                                        }
                                    )

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = align,
                                    ) {
                                        MessageBubble(text = item.text, mine = item.mine, modifier = bubbleMod)
                                        MessageMeta(time = item.time, mine = item.mine, tick = item.tick)
                                    }
                                }
                            }
                        }
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                PrivacyNote(text = "Phone numbers stay hidden. Use the shield button to report or block.")
                            }
                        }
                    }
                }

                if (unreadNewMessagesCount > 0 && !isAtBottom.value) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                            .clip(CircleShape)
                            .background(colors.lime)
                            .clickable {
                                coroutineScope.launch {
                                    if (state.items.isNotEmpty()) {
                                        listState.animateScrollToItem(state.items.lastIndex)
                                    }
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "↓ $unreadNewMessagesCount new message${if (unreadNewMessagesCount > 1) "s" else ""}",
                            style = type.labelStrong,
                            color = colors.ink
                        )
                    }
                }
            }

            // 3. Bottom Composer Block
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 22.dp),
            ) {
                if (state.quickReplies.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.quickReplies.forEach { text ->
                            QuickReplyChip(text = text, onClick = { onIntent(ChatThreadUiIntent.QuickReplyClicked(text)) })
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                val firstName = state.header?.name?.substringBefore(" ") ?: ""
                val placeholder = if (firstName.isNotBlank()) "Message $firstName…" else "Message…"

                ChatComposer(
                    value = state.draft,
                    onValueChange = { onIntent(ChatThreadUiIntent.DraftChanged(it)) },
                    onSend = { onIntent(ChatThreadUiIntent.SendClicked) },
                    placeholder = placeholder,
                )
            }
        }

        if (showReportSheet) {
            ReportBlockSheet(
                onDismiss = { showReportSheet = false },
                onReport = { reason, details ->
                    showReportSheet = false
                    onIntent(ChatThreadUiIntent.ReportSubmitted(reason, details))
                },
                onBlock = {
                    showReportSheet = false
                    onIntent(ChatThreadUiIntent.BlockSubmitted)
                }
            )
        }
    }
}

private const val CHAT_THREAD_POLL_MS = 4_000L
