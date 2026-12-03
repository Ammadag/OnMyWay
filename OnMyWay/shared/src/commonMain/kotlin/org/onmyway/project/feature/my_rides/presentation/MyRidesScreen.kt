package org.onmyway.project.feature.my_rides.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.collectLatest
import org.onmyway.project.core.designsystem.components.DarkCard
import org.onmyway.project.core.designsystem.components.DarkHeader
import org.onmyway.project.core.designsystem.components.OmwAvatar
import org.onmyway.project.core.designsystem.components.OmwButton
import org.onmyway.project.core.designsystem.components.OmwButtonStyle
import org.onmyway.project.core.designsystem.components.OmwCard
import org.onmyway.project.core.designsystem.components.OmwPill
import org.onmyway.project.core.designsystem.components.PillTone
import org.onmyway.project.core.designsystem.components.SeatMeter
import org.onmyway.project.core.designsystem.icons.OmwIcons
import org.onmyway.project.core.designsystem.spacing.Spacing
import org.onmyway.project.core.designsystem.theme.OmwShapes
import org.onmyway.project.core.designsystem.theme.OmwTheme

@Composable
fun MyRidesRoute(
    onOpenChat: (String) -> Unit,
    onOpenCreatePost: () -> Unit,
    viewModel: MyRidesViewModel = viewModel { MyRidesViewModel() },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                is MyRidesUiEffect.OpenChat -> onOpenChat(effect.roomId)
                MyRidesUiEffect.OpenCreatePost -> onOpenCreatePost()
            }
        }
    }

    MyRidesScreen(
        state = state,
        onIntent = viewModel::onIntent,
    )
}

@Composable
fun MyRidesScreen(
    state: MyRidesUiState,
    onIntent: (MyRidesUiIntent) -> Unit,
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
        // 1. DarkHeader
        DarkHeader(spacing = 16.dp) {
            Text(text = "My rides", style = type.titleL, color = colors.onInk)

            Spacer(modifier = Modifier.height(16.dp))

            if (state.activeOffer != null) {
                val offer = state.activeOffer
                DarkCard(shape = OmwShapes.cardL, padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = offer.overline, style = type.overline, color = colors.onInkMuted)
                        OmwPill(text = "Active", tone = PillTone.Lime)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(text = offer.title, style = type.titleXS, color = colors.onInk)

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SeatMeter(total = offer.totalSeats, taken = offer.takenSeats)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(text = offer.seatsLine, style = type.body.copy(fontSize = 13.sp), color = colors.onInkMuted)
                    }
                }
            } else {
                DarkCard(shape = OmwShapes.cardL, padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                    Text(text = "You're not offering a ride yet", style = type.bodyStrong, color = colors.onInk)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Post your commute and people on your route can ask for a seat.", style = type.label, color = colors.onInkMuted)
                    Spacer(modifier = Modifier.height(12.dp))
                    OmwButton("Offer seats", OmwButtonStyle.Accent, onClick = { onIntent(MyRidesUiIntent.PostRouteClicked) })
                }
            }
        }

        // 2. Section Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 20.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "Seat requests", style = type.titleS, color = colors.text)
            if (state.requests.isNotEmpty()) {
                OmwPill(text = "${state.requests.size} new", tone = PillTone.Violet)
            }
        }

        // 3. Requests list or Empty
        if (state.requests.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                state.requests.forEach { req ->
                    OmwCard(shape = OmwShapes.cardL, padding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OmwAvatar(initials = req.initials, size = 48.dp, tone = req.tone)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(text = req.title, style = type.bodyStrong.copy(fontSize = 15.sp), color = colors.text)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(text = req.subtitle, style = type.label, color = colors.textMuted)
                            }
                        }

                        if (!req.message.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(OmwShapes.button)
                                    .background(colors.background)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = "“${req.message}”",
                                    style = type.body.copy(fontSize = 13.sp, lineHeight = 20.sp),
                                    color = colors.text,
                                )
                            }
                        }

                        if (!req.warning.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(OmwShapes.button)
                                    .background(colors.violetSoft)
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(imageVector = OmwIcons.Info, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.violet)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = req.warning, style = type.body.copy(fontSize = 13.sp), color = colors.violet)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OmwButton(
                                text = "Decline",
                                style = OmwButtonStyle.Secondary,
                                onClick = { onIntent(MyRidesUiIntent.DeclineClicked(req.id)) },
                                modifier = Modifier.weight(1f),
                            )
                            if (req.canApprove) {
                                OmwButton(
                                    text = "Approve",
                                    style = OmwButtonStyle.Primary,
                                    onClick = { onIntent(MyRidesUiIntent.ApproveClicked(req.id)) },
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                OmwButton(
                                    text = "Message",
                                    style = OmwButtonStyle.Soft,
                                    onClick = { onIntent(MyRidesUiIntent.MessageClicked(req.id)) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                OmwCard {
                    Text(
                        text = "No seat requests yet. They'll show up here.",
                        style = type.body,
                        color = colors.textMuted,
                    )
                }
            }
        }
    }
}
