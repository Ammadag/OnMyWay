package org.onmyway.project.feature.create_post.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.datetime.DayOfWeek
import org.onmyway.project.core.designsystem.components.DayToggleRow
import org.onmyway.project.core.designsystem.components.DayToggleUi
import org.onmyway.project.core.designsystem.components.FieldCard
import org.onmyway.project.core.designsystem.components.IconCircleButton
import org.onmyway.project.core.designsystem.components.OmwButton
import org.onmyway.project.core.designsystem.components.OmwButtonStyle
import org.onmyway.project.core.designsystem.components.OmwCard
import org.onmyway.project.core.designsystem.components.PrivacyNote
import org.onmyway.project.core.designsystem.components.Stepper
import org.onmyway.project.core.designsystem.icons.OmwIcons
import org.onmyway.project.core.designsystem.theme.OmwShapes
import org.onmyway.project.core.designsystem.theme.OmwTheme

// TODO(ui): per-screen status bar style

@Composable
fun CreatePostRoute(
    onClose: () -> Unit,
    viewModel: CreatePostViewModel = viewModel { CreatePostViewModel() },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                CreatePostUiEffect.Close -> onClose()
                CreatePostUiEffect.Published -> onClose()
            }
        }
    }

    CreatePostScreen(
        state = state,
        onIntent = viewModel::onIntent,
    )
}

@Composable
fun CreatePostScreen(
    state: CreatePostUiState,
    onIntent: (CreatePostUiIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 100.dp),
        ) {
            // 1. Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, start = 20.dp, end = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "Post your route", style = type.titleM, color = colors.text)
                IconCircleButton(
                    icon = OmwIcons.Close,
                    contentDescription = "Close",
                    onClick = { onIntent(CreatePostUiIntent.CloseClicked) },
                    onDark = false,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Kind tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Offer Tab
                val isOffer = state.kind == PostKind.Offer
                val offerBg = if (isOffer) colors.ink else colors.surface
                val offerContent = if (isOffer) colors.onInk else colors.text
                val offerIconColor = if (isOffer) colors.lime else colors.text
                val offerBorder = if (!isOffer) BorderStroke(1.dp, colors.line) else null

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(112.dp)
                        .clip(OmwShapes.cardL)
                        .background(offerBg)
                        .then(if (offerBorder != null) Modifier.border(offerBorder, OmwShapes.cardL) else Modifier)
                        .selectable(selected = isOffer, role = Role.Tab, onClick = { onIntent(CreatePostUiIntent.KindSelected(PostKind.Offer)) })
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Icon(imageVector = OmwIcons.Car, contentDescription = null, modifier = Modifier.size(24.dp), tint = offerIconColor)
                    Column {
                        Text(text = "I'm driving", style = type.bodyStrongL, color = offerContent)
                        Text(text = "Offer empty seats", style = type.label, color = offerContent.copy(alpha = 0.75f))
                    }
                }

                // Request Tab
                val isRequest = state.kind == PostKind.Request
                val requestBg = if (isRequest) colors.violet else colors.surface
                val requestContent = if (isRequest) colors.onViolet else colors.text
                val requestIconColor = if (isRequest) colors.violetSoft else colors.text
                val requestBorder = if (!isRequest) BorderStroke(1.dp, colors.line) else null

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(112.dp)
                        .clip(OmwShapes.cardL)
                        .background(requestBg)
                        .then(if (requestBorder != null) Modifier.border(requestBorder, OmwShapes.cardL) else Modifier)
                        .selectable(selected = isRequest, role = Role.Tab, onClick = { onIntent(CreatePostUiIntent.KindSelected(PostKind.Request)) })
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Icon(imageVector = OmwIcons.Person, contentDescription = null, modifier = Modifier.size(24.dp), tint = requestIconColor)
                    Column {
                        Text(text = "I need a ride", style = type.bodyStrongL, color = requestContent)
                        Text(text = "Find a seat", style = type.label, color = requestContent.copy(alpha = 0.75f))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Form fields
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Route Card
                OmwCard(padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                    FieldCard(
                        label = "Pickup area",
                        value = state.pickup,
                        onValueChange = { onIntent(CreatePostUiIntent.PickupChanged(it)) },
                        placeholder = "e.g. Jinnah Garden Phase 1",
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .border(3.dp, colors.ink, CircleShape),
                            )
                        },
                    )
                    state.errors["pickup"]?.let {
                        Text(text = it, style = type.label, color = colors.danger, modifier = Modifier.padding(start = 16.dp, bottom = 4.dp))
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.line))
                    FieldCard(
                        label = "Drop-off area",
                        value = state.dropOff,
                        onValueChange = { onIntent(CreatePostUiIntent.DropOffChanged(it)) },
                        placeholder = "e.g. Blue Area, Jinnah Avenue",
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(colors.ink, shape = OmwShapes.small),
                            )
                        },
                    )
                    state.errors["dropOff"]?.let {
                        Text(text = it, style = type.label, color = colors.danger, modifier = Modifier.padding(start = 16.dp, bottom = 4.dp))
                    }
                }

                // Times Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        FieldCard(
                            label = "Leave between",
                            value = state.leaveWindow,
                            onValueChange = { onIntent(CreatePostUiIntent.LeaveWindowChanged(it)) },
                            placeholder = "8:00–8:15",
                            numeric = true,
                        )
                        state.errors["leaveWindow"]?.let {
                            Text(text = it, style = type.label, color = colors.danger, modifier = Modifier.padding(top = 2.dp))
                        }
                    }

                    FieldCard(
                        label = "Arrive by",
                        value = state.arriveBy,
                        onValueChange = { onIntent(CreatePostUiIntent.ArriveByChanged(it)) },
                        placeholder = "9:00",
                        numeric = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Days Card
                OmwCard(padding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
                    Text(text = "Commute days", style = type.fieldLabel, color = colors.textMuted)
                    Spacer(modifier = Modifier.height(10.dp))
                    val daysList = DayOfWeek.entries.map { DayToggleUi(it, state.days.contains(it)) }
                    DayToggleRow(days = daysList, onToggle = { onIntent(CreatePostUiIntent.DayToggled(it)) })
                }
                state.errors["days"]?.let {
                    Text(text = it, style = type.label, color = colors.danger)
                }

                // Kind-specific fields
                if (state.kind == PostKind.Offer) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OmwCard(
                            modifier = Modifier.weight(1f),
                            padding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                        ) {
                            Text(text = "Seats to offer", style = type.fieldLabel, color = colors.textMuted)
                            Spacer(modifier = Modifier.height(8.dp))
                            Stepper(
                                value = state.seatsOffered,
                                onDecrement = { onIntent(CreatePostUiIntent.SeatsOfferedDecrement) },
                                onIncrement = { onIntent(CreatePostUiIntent.SeatsOfferedIncrement) },
                                min = 1,
                                max = 6,
                            )
                        }

                        FieldCard(
                            label = "Suggested fuel share",
                            value = state.fuelShare,
                            onValueChange = { onIntent(CreatePostUiIntent.FuelShareChanged(it)) },
                            placeholder = "Rs 300 / day",
                            numeric = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OmwCard(
                            modifier = Modifier.weight(1f),
                            padding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                        ) {
                            Text(text = "Seats needed", style = type.fieldLabel, color = colors.textMuted)
                            Spacer(modifier = Modifier.height(8.dp))
                            Stepper(
                                value = state.seatsNeeded,
                                onDecrement = { onIntent(CreatePostUiIntent.SeatsNeededDecrement) },
                                onIncrement = { onIntent(CreatePostUiIntent.SeatsNeededIncrement) },
                                min = 1,
                                max = 4,
                            )
                        }

                        FieldCard(
                            label = "Budget (optional)",
                            value = state.budget,
                            onValueChange = { onIntent(CreatePostUiIntent.BudgetChanged(it)) },
                            placeholder = "Rs 250–300",
                            numeric = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                PrivacyNote("Members see your area, never your address. Share the exact pickup point in chat after a seat is confirmed.")
            }
        }

        // Pinned Bottom Button
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
        ) {
            if (state.isPublishing) {
                Box(modifier = Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = colors.ink)
                }
            } else {
                OmwButton(
                    text = state.publishLabel,
                    style = OmwButtonStyle.Primary,
                    large = true,
                    onClick = { onIntent(CreatePostUiIntent.PublishClicked) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
