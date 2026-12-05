package org.onmyway.project.feature.find_ride.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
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
import kotlinx.datetime.DayOfWeek
import org.koin.compose.koinInject
import org.onmyway.project.core.designsystem.components.AreaPickerSheet
import org.onmyway.project.core.designsystem.components.DarkHeader
import org.onmyway.project.core.designsystem.components.DayToggleRow
import org.onmyway.project.core.designsystem.components.DayToggleUi
import org.onmyway.project.core.designsystem.components.IconCircleButton
import org.onmyway.project.core.designsystem.components.OmwCard
import org.onmyway.project.core.designsystem.components.PickerOption
import org.onmyway.project.core.designsystem.components.PostRowCard
import org.onmyway.project.core.designsystem.components.SystemPill
import org.onmyway.project.core.designsystem.icons.OmwIcons
import org.onmyway.project.core.designsystem.spacing.Spacing
import org.onmyway.project.core.designsystem.theme.OmwShapes
import org.onmyway.project.core.designsystem.theme.OmwTheme
import org.onmyway.project.core.location.rememberLocationPermissionRequest
import org.onmyway.project.domain.repository.AreaRepository
import org.onmyway.project.domain.repository.CommutePostRepository
import org.onmyway.project.domain.repository.MatchingRepository
import org.onmyway.project.domain.service.LocationProvider

@Composable
fun FindRideRoute(
    onBack: () -> Unit,
    onOpenPost: (String) -> Unit,
    areaRepository: AreaRepository = koinInject(),
    matchingRepository: MatchingRepository = koinInject(),
    commutePostRepository: CommutePostRepository = koinInject(),
    locationProvider: LocationProvider = koinInject(),
    viewModel: FindRideViewModel = viewModel {
        FindRideViewModel(areaRepository, matchingRepository, commutePostRepository, locationProvider)
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                FindRideUiEffect.Back -> onBack()
                is FindRideUiEffect.OpenPost -> onOpenPost(effect.postId)
            }
        }
    }

    LifecycleResumeEffect(Unit) {
        viewModel.onIntent(FindRideUiIntent.ScreenResumed)
        onPauseOrDispose { }
    }

    FindRideScreen(
        state = state,
        onIntent = viewModel::onIntent,
    )
}

@Composable
fun FindRideScreen(
    state: FindRideUiState,
    onIntent: (FindRideUiIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            onIntent(FindRideUiIntent.MessageShown)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.background,
    ) { paddingValues ->
        Box(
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
                // Header
                DarkHeader(spacing = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconCircleButton(
                            icon = OmwIcons.Back,
                            contentDescription = "Back",
                            onClick = { onIntent(FindRideUiIntent.BackClicked) },
                            onDark = true,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(text = "Find a ride", style = type.titleM, color = colors.onInk)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Kind toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(OmwShapes.pill)
                            .background(colors.inkRaised)
                            .padding(4.dp),
                    ) {
                        val isOffers = state.kind == FindKind.Offers
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(OmwShapes.pill)
                                .background(if (isOffers) colors.surface else colors.inkRaised)
                                .clickable { onIntent(FindRideUiIntent.KindSelected(FindKind.Offers)) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "People driving",
                                style = type.labelStrong,
                                color = if (isOffers) colors.text else colors.onInkMuted,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(OmwShapes.pill)
                                .background(if (!isOffers) colors.surface else colors.inkRaised)
                                .clickable { onIntent(FindRideUiIntent.KindSelected(FindKind.Requests)) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Looking for a ride",
                                style = type.labelStrong,
                                color = if (!isOffers) colors.text else colors.onInkMuted,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Search fields
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            // From Card
                            OmwCard(
                                onClick = { onIntent(FindRideUiIntent.PickerOpened(FindTarget.From)) },
                                padding = PaddingValues(12.dp),
                            ) {
                                Text(text = "From", style = type.fieldLabel, color = colors.textMuted)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = state.from?.name ?: "Select pickup area",
                                    style = type.bodyStrong,
                                    color = if (state.from != null) colors.text else colors.textMuted,
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // To Card
                            OmwCard(
                                onClick = { onIntent(FindRideUiIntent.PickerOpened(FindTarget.To)) },
                                padding = PaddingValues(12.dp),
                            ) {
                                Text(text = "To", style = type.fieldLabel, color = colors.textMuted)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = state.to?.name ?: "Anywhere",
                                    style = type.bodyStrong,
                                    color = if (state.to != null) colors.text else colors.textMuted,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        IconCircleButton(
                            icon = OmwIcons.Swap,
                            contentDescription = "Swap areas",
                            onClick = { onIntent(FindRideUiIntent.SwapClicked) },
                        )
                    }

                    // Days
                    OmwCard(padding = PaddingValues(12.dp)) {
                        Text(text = "Commute days", style = type.fieldLabel, color = colors.textMuted)
                        Spacer(modifier = Modifier.height(8.dp))
                        val daysList = DayOfWeek.entries.map { DayToggleUi(it, state.days.contains(it)) }
                        DayToggleRow(days = daysList, onToggle = { onIntent(FindRideUiIntent.DayToggled(it)) })
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Results section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                ) {
                    if (state.showingSaved) {
                        SystemPill(text = "Showing saved results")
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    if (state.isLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = colors.ink)
                        }
                    } else if (state.from == null) {
                        OmwCard {
                            Text(
                                text = "Select a pickup area above to search for commuters on your route.",
                                style = type.body,
                                color = colors.textMuted,
                            )
                        }
                    } else if (state.searched && state.results.isEmpty()) {
                        OmwCard {
                            Text(
                                text = "No one on this route yet. Try a wider area or post your own route.",
                                style = type.body,
                                color = colors.textMuted,
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.results.forEach { post ->
                                PostRowCard(
                                    row = post,
                                    onClick = { onIntent(FindRideUiIntent.ResultClicked(post.postId)) },
                                )
                            }
                        }
                    }
                }
            }

            // Picker Sheet
            if (state.picker != null) {
                val titleText = if (state.picker == FindTarget.From) "Choose pickup area" else "Choose drop-off area"
                val otherSelectedId = if (state.picker == FindTarget.From) state.to?.id else state.from?.id
                val currentSelectedId = if (state.picker == FindTarget.From) state.from?.id else state.to?.id

                val options = state.options.map { area ->
                    val isOther = area.id == otherSelectedId
                    val isCurrent = area.id == currentSelectedId
                    val disabledMsg = if (isOther) {
                        if (state.picker == FindTarget.From) "Already your drop-off" else "Already your pickup"
                    } else null

                    PickerOption(
                        id = area.id,
                        title = area.name,
                        subtitle = area.city,
                        isDisabled = isOther,
                        disabledReason = disabledMsg,
                        isSelected = isCurrent,
                    )
                }

                val requestLocation = rememberLocationPermissionRequest { granted ->
                    if (granted) onIntent(FindRideUiIntent.UseMyLocationClicked)
                }

                val topAction: (@Composable () -> Unit)? = if (state.picker == FindTarget.From) {
                    {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(OmwShapes.cardS)
                                .background(colors.line)
                                .clickable { requestLocation() }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(imageVector = OmwIcons.Location, contentDescription = null, modifier = Modifier.size(20.dp), tint = colors.ink)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(text = "Use my location", style = type.bodyStrong, color = colors.ink)
                        }
                    }
                } else null

                AreaPickerSheet(
                    title = titleText,
                    query = state.query,
                    options = options,
                    onQueryChange = { onIntent(FindRideUiIntent.QueryChanged(it)) },
                    onPick = { onIntent(FindRideUiIntent.AreaPicked(it)) },
                    onDismiss = { onIntent(FindRideUiIntent.PickerClosed) },
                    topAction = topAction,
                )
            }
        }
    }
}
