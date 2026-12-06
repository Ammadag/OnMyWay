package org.onmyway.project.feature.review.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.collectLatest
import org.koin.compose.koinInject
import org.onmyway.project.core.designsystem.components.AvatarTone
import org.onmyway.project.core.designsystem.components.DarkHeader
import org.onmyway.project.core.designsystem.components.DialogTone
import org.onmyway.project.core.designsystem.components.OmwDialog
import org.onmyway.project.core.designsystem.components.IconCircleButton
import org.onmyway.project.core.designsystem.components.InfoRow
import org.onmyway.project.core.designsystem.components.OmwAvatar
import org.onmyway.project.core.designsystem.components.OmwButton
import org.onmyway.project.core.designsystem.components.OmwButtonStyle
import org.onmyway.project.core.designsystem.components.OmwCard
import org.onmyway.project.core.designsystem.components.OmwPill
import org.onmyway.project.core.designsystem.components.PillTone
import org.onmyway.project.core.designsystem.components.QuickReplyChip
import org.onmyway.project.core.designsystem.icons.OmwIcons
import org.onmyway.project.core.designsystem.theme.OmwTheme
import org.onmyway.project.domain.repository.ReviewRepository

@Composable
fun ReviewQueueRoute(
    onBack: () -> Unit,
    reviewRepository: ReviewRepository = koinInject(),
    viewModel: ReviewQueueViewModel = viewModel { ReviewQueueViewModel(reviewRepository) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                ReviewQueueUiEffect.Back -> onBack()
            }
        }
    }

    ReviewQueueScreen(state = state, onIntent = viewModel::onIntent)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewQueueScreen(
    state: ReviewQueueUiState,
    onIntent: (ReviewQueueUiIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            onIntent(ReviewQueueUiIntent.MessageShown)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.background,
    ) { paddingValues ->
        PullToRefreshBox(
            isRefreshing = state.isLoading && state.items.isNotEmpty(),
            onRefresh = { onIntent(ReviewQueueUiIntent.Refresh) },
            modifier = Modifier.fillMaxSize().padding(paddingValues),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
            ) {
                DarkHeader {
                    IconCircleButton(
                        icon = OmwIcons.Back,
                        contentDescription = "Back",
                        onClick = { onIntent(ReviewQueueUiIntent.BackClicked) },
                        onDark = true,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(text = "Review queue", style = type.titleM, color = colors.onInk)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when {
                            state.notAllowed -> "Only reviewers can see this."
                            state.isLoading && state.items.isEmpty() -> "Loading…"
                            state.items.isEmpty() -> "Nothing waiting. Pull down to check again."
                            state.items.size == 1 -> "1 item waiting, oldest first."
                            else -> "${state.items.size} items waiting, oldest first."
                        },
                        style = type.label,
                        color = colors.onInkMuted,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (state.isLoading && state.items.isEmpty() && !state.notAllowed) {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.text)
                    }
                }

                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    state.items.forEach { item ->
                        ReviewItemCard(item = item, onClick = { onIntent(ReviewQueueUiIntent.ItemClicked(item.id)) })
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }

        state.detail?.let { detail ->
            ReviewDetailSheet(
                detail = detail,
                isDeciding = state.isDeciding,
                showRejectInput = state.showRejectInput,
                rejectReason = state.rejectReason,
                expiryInput = state.expiryInput,
                onIntent = onIntent,
            )
        }

        val detail = state.detail
        if (state.confirmApprove && detail != null) {
            OmwDialog(
                tone = DialogTone.Confirm,
                title = "Approve ${detail.title}?",
                message = if (detail.needsExpiry) {
                    "${detail.memberName} will be marked as verified until ${state.expiryInput} and notified."
                } else {
                    "${detail.memberName} will be marked as verified and notified."
                },
                confirmText = "Approve",
                dismissText = "Cancel",
                busy = state.isDeciding,
                onConfirm = { onIntent(ReviewQueueUiIntent.ConfirmApprove) },
                onDismiss = { onIntent(ReviewQueueUiIntent.CancelApprove) },
            )
        }

        state.dialog?.let { dialog ->
            OmwDialog(
                tone = dialog.tone,
                title = dialog.title,
                message = dialog.message,
                confirmText = dialog.buttonText,
                onConfirm = { onIntent(ReviewQueueUiIntent.DialogDismissed) },
                onDismiss = { onIntent(ReviewQueueUiIntent.DialogDismissed) },
            )
        }
    }
}

@Composable
private fun ReviewItemCard(item: ReviewItemUi, onClick: () -> Unit) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type
    OmwCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OmwAvatar(initials = item.initials, size = 40.dp, tone = AvatarTone.Violet)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = item.memberName, style = type.bodyStrong, color = colors.text)
                Text(
                    text = listOf(item.submitted, "${item.documentCount} photo${if (item.documentCount == 1) "" else "s"}")
                        .filter { it.isNotBlank() }
                        .joinToString(" · "),
                    style = type.label,
                    color = colors.textMuted,
                )
            }
            OmwPill(text = item.title, tone = PillTone.VioletSoft)
            Spacer(modifier = Modifier.width(6.dp))
            Icon(imageVector = OmwIcons.Chevron, contentDescription = null, tint = colors.textMuted)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ReviewDetailSheet(
    detail: ReviewDetailUi,
    isDeciding: Boolean,
    showRejectInput: Boolean,
    rejectReason: String,
    expiryInput: String,
    onIntent: (ReviewQueueUiIntent) -> Unit,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { if (!isDeciding) onIntent(ReviewQueueUiIntent.CloseDetail) },
        sheetState = sheetState,
        containerColor = colors.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OmwAvatar(initials = detail.initials, size = 44.dp, tone = AvatarTone.Violet)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = detail.memberName, style = type.titleS, color = colors.text)
                    Text(text = detail.memberLine, style = type.label, color = colors.textMuted)
                }
                OmwPill(text = detail.title, tone = PillTone.VioletSoft)
            }

            if (detail.facts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                OmwCard {
                    detail.facts.forEach { (label, value) -> InfoRow(label = label, value = value) }
                }
            }

            detail.documents.forEach { doc ->
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = doc.label, style = type.labelStrong, color = colors.textMuted)
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 460.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.ink),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        doc.failed -> Text(text = "Couldn't load this photo", style = type.label, color = colors.onInkMuted)
                        doc.url == null -> CircularProgressIndicator(color = colors.onInk, modifier = Modifier.size(28.dp))
                        else -> AsyncImage(
                            model = doc.url,
                            contentDescription = doc.label,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            if (detail.checklist.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                OmwCard {
                    Text(text = "Check before approving", style = type.labelStrong, color = colors.text)
                    Spacer(modifier = Modifier.height(8.dp))
                    detail.checklist.forEach { line ->
                        Row(modifier = Modifier.padding(vertical = 3.dp)) {
                            Icon(
                                imageVector = OmwIcons.Check,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = line, style = type.body, color = colors.text)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (!showRejectInput && detail.needsExpiry) {
                Text(text = "Licence expiry date", style = type.labelStrong, color = colors.text)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = expiryInput,
                    onValueChange = { onIntent(ReviewQueueUiIntent.ExpiryChanged(it)) },
                    placeholder = { Text("DD/MM/YYYY") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "As printed on the licence. The member is reminded 14 days before it expires.",
                    style = type.caption,
                    color = colors.textMuted,
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (!showRejectInput) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OmwButton(
                        text = "Reject",
                        style = OmwButtonStyle.Secondary,
                        onClick = { onIntent(ReviewQueueUiIntent.RejectClicked) },
                        enabled = !isDeciding,
                        modifier = Modifier.weight(1f),
                    )
                    OmwButton(
                        text = if (isDeciding) "Saving…" else "Approve",
                        style = OmwButtonStyle.Primary,
                        onClick = { onIntent(ReviewQueueUiIntent.ApproveClicked) },
                        enabled = !isDeciding,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                Text(text = "Why? The member sees this.", style = type.labelStrong, color = colors.text)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ReviewRejectReasons.forEach { reason ->
                        QuickReplyChip(text = reason, onClick = { onIntent(ReviewQueueUiIntent.ReasonChanged(reason)) })
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = rejectReason,
                    onValueChange = { onIntent(ReviewQueueUiIntent.ReasonChanged(it)) },
                    placeholder = { Text("Reason") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OmwButton(
                        text = "Cancel",
                        style = OmwButtonStyle.Secondary,
                        onClick = { onIntent(ReviewQueueUiIntent.CancelReject) },
                        enabled = !isDeciding,
                        modifier = Modifier.weight(1f),
                    )
                    OmwButton(
                        text = if (isDeciding) "Saving…" else "Send rejection",
                        style = OmwButtonStyle.Primary,
                        onClick = { onIntent(ReviewQueueUiIntent.ConfirmReject) },
                        enabled = !isDeciding && rejectReason.isNotBlank(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
