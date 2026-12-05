package org.onmyway.project.feature.home.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.collectLatest
import org.koin.compose.koinInject
import org.onmyway.project.core.designsystem.components.AvatarStack
import org.onmyway.project.core.designsystem.components.AvatarTone
import org.onmyway.project.core.designsystem.components.DarkCard
import org.onmyway.project.core.designsystem.components.DarkHeader
import org.onmyway.project.core.designsystem.components.IconCircleButton
import org.onmyway.project.core.designsystem.components.OmwAvatar
import org.onmyway.project.core.designsystem.components.OmwButton
import org.onmyway.project.core.designsystem.components.OmwButtonStyle
import org.onmyway.project.core.designsystem.components.OmwCard
import org.onmyway.project.core.designsystem.components.OmwPill
import org.onmyway.project.core.designsystem.components.PillTone
import org.onmyway.project.core.designsystem.components.PostRowCard
import org.onmyway.project.core.designsystem.components.RouteMapArt
import org.onmyway.project.core.designsystem.components.RouteMapStyle
import org.onmyway.project.core.designsystem.components.SectionHeader
import org.onmyway.project.core.designsystem.components.WeekStrip
import org.onmyway.project.core.designsystem.icons.OmwIcons
import org.onmyway.project.core.designsystem.spacing.Spacing
import org.onmyway.project.core.designsystem.theme.OmwShapes
import org.onmyway.project.core.designsystem.theme.OmwTheme
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.BookingRepository
import org.onmyway.project.domain.repository.CommutePostRepository
import org.onmyway.project.domain.repository.MatchingRepository
import org.onmyway.project.domain.repository.ProfileRepository

@Composable
fun TodayRoute(
    onOpenNotifications: () -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenChats: () -> Unit = {},
    onOpenPost: (String) -> Unit,
    onOpenCreatePost: () -> Unit,
    onOpenFindRide: () -> Unit = {},
    authRepository: AuthRepository = koinInject(),
    profileRepository: ProfileRepository = koinInject(),
    commutePostRepository: CommutePostRepository = koinInject(),
    matchingRepository: MatchingRepository = koinInject(),
    bookingRepository: BookingRepository = koinInject(),
    viewModel: TodayViewModel = viewModel {
        TodayViewModel(authRepository, profileRepository, commutePostRepository, matchingRepository, bookingRepository)
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                is TodayUiEffect.OpenChat -> onOpenChat(effect.roomId)
                TodayUiEffect.OpenChats -> onOpenChats()
                is TodayUiEffect.OpenPost -> onOpenPost(effect.postId)
                TodayUiEffect.OpenCreatePost -> onOpenCreatePost()
                TodayUiEffect.OpenFindRide -> onOpenFindRide()
            }
        }
    }

    // New posts by other members are not pushed live, so check again whenever Today becomes visible.
    LifecycleResumeEffect(Unit) {
        viewModel.onIntent(TodayUiIntent.Refresh(force = false))
        onPauseOrDispose { }
    }

    TodayScreen(
        state = state,
        onIntent = viewModel::onIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    state: TodayUiState,
    onIntent: (TodayUiIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { onIntent(TodayUiIntent.Refresh(force = true)) },
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = Spacing.bottomBarClearance),
    ) {
        // 1. DarkHeader
        DarkHeader(spacing = 18.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = state.dateLabel,
                        style = type.label.copy(fontSize = 11.sp),
                        color = colors.onInkMuted,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (state.greetingName.isNotEmpty()) "Salam, ${state.greetingName}" else "Salam!",
                        style = type.titleM,
                        color = colors.onInk,
                    )
                }

                IconCircleButton(
                    icon = OmwIcons.Bell,
                    contentDescription = "Notifications",
                    onClick = { onIntent(TodayUiIntent.NotificationsClicked) },
                    badge = state.hasUnreadNotifications,
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            val ride = state.todayRide
            if (ride != null) {
                DarkCard(shape = OmwShapes.cardL, padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = "TODAY'S COMMUTE", style = type.overline, color = colors.onInkMuted)
                        OmwPill(text = ride.inLabel, tone = PillTone.Lime)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(text = "Leave at ${ride.leaveTime}", style = type.titleL, color = colors.onInk)

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp)
                            .clip(OmwShapes.cardS),
                    ) {
                        RouteMapArt(style = RouteMapStyle.Compact)
                        Text(
                            text = ride.pickupLabel,
                            style = type.labelStrong.copy(fontSize = 11.sp),
                            color = colors.onInk,
                            modifier = Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 10.dp),
                        )
                        Text(
                            text = if (ride.arriveTime.isNotEmpty()) "${ride.dropOffLabel} · ${ride.arriveTime}" else ride.dropOffLabel,
                            style = type.label.copy(fontSize = 11.sp),
                            color = colors.onInkMuted,
                            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 10.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OmwAvatar(initials = ride.driverInitials, size = 40.dp, tone = AvatarTone.Lime)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = ride.driverLine, style = type.bodyStrong, color = colors.onInk)
                            Text(text = ride.carLine, style = type.label, color = colors.onInkMuted)
                        }
                        AvatarStack(avatars = ride.riders, size = 30.dp, ringColor = colors.inkRaised)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OmwButton(
                            text = "Message",
                            style = OmwButtonStyle.OnDarkOutline,
                            leadingIcon = OmwIcons.Chats,
                            onClick = { onIntent(TodayUiIntent.MessageDriverClicked) },
                            modifier = Modifier.weight(1f),
                        )
                        val arrivedStyle = if (state.arrivedSent) OmwButtonStyle.Primary else OmwButtonStyle.Accent
                        val arrivedText = if (state.arrivedSent) "Driver notified" else "I'm at pickup"
                        OmwButton(
                            text = arrivedText,
                            style = arrivedStyle,
                            onClick = { onIntent(TodayUiIntent.ArrivedClicked) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                DarkCard(shape = OmwShapes.cardL, padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                    Text(text = "TODAY'S RIDE", style = type.overline, color = colors.onInkMuted)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = "No ride planned for today", style = type.titleM, color = colors.onInk)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Find people on your route, or post your own commute.", style = type.body, color = colors.onInkMuted)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OmwButton(
                            text = "Find a ride",
                            style = OmwButtonStyle.Accent,
                            onClick = { onIntent(TodayUiIntent.FindRideClicked) },
                            modifier = Modifier.weight(1f),
                        )
                        OmwButton(
                            text = "Post your route",
                            style = OmwButtonStyle.OnDarkOutline,
                            onClick = { onIntent(TodayUiIntent.PostRouteClicked) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // 2. This week
        if (state.week.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 18.dp),
            ) {
                Text(
                    text = "This week",
                    style = type.labelStrong.copy(fontSize = 13.sp),
                    color = colors.textMuted,
                )
                Spacer(modifier = Modifier.height(10.dp))
                WeekStrip(days = state.week)
            }
        }

        // 3. More on your route
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .padding(top = 20.dp),
        ) {
            SectionHeader(
                title = "More on your route",
                action = {
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(OmwShapes.pill)
                            .background(colors.ink)
                            .clickable { onIntent(TodayUiIntent.PostRouteClicked) }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = "Post route", style = type.labelStrong, color = colors.onInk)
                    }
                },
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (state.nearby.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.nearby.forEach { post ->
                        PostRowCard(
                            row = post,
                            onClick = { onIntent(TodayUiIntent.NearbyPostClicked(post.postId)) },
                        )
                    }
                }
            } else {
                OmwCard {
                    Text(
                        text = "No one on your route yet. Post your commute so others can find you.",
                        style = type.body,
                        color = colors.textMuted,
                    )
                }
            }
        }
    }
    }
}
