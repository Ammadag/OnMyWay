package org.onmyway.project.feature.create_post.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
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
import kotlinx.datetime.LocalTime
import org.koin.compose.koinInject
import org.onmyway.project.core.designsystem.components.AreaPickerSheet
import org.onmyway.project.core.designsystem.components.DayToggleRow
import org.onmyway.project.core.designsystem.components.DayToggleUi
import org.onmyway.project.core.designsystem.components.FieldCard
import org.onmyway.project.core.designsystem.components.IconCircleButton
import org.onmyway.project.core.designsystem.components.OmwButton
import org.onmyway.project.core.designsystem.components.OmwButtonStyle
import org.onmyway.project.core.designsystem.components.OmwCard
import org.onmyway.project.core.designsystem.components.PickerOption
import org.onmyway.project.core.designsystem.components.PrivacyNote
import org.onmyway.project.core.designsystem.components.Stepper
import org.onmyway.project.core.designsystem.icons.OmwIcons
import org.onmyway.project.core.designsystem.theme.OmwShapes
import org.onmyway.project.core.designsystem.theme.OmwTheme
import org.onmyway.project.core.location.rememberLocationPermissionRequest
import org.onmyway.project.domain.repository.AreaRepository
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.CommutePostRepository
import org.onmyway.project.domain.repository.ProfileRepository
import org.onmyway.project.domain.repository.VerificationRepository
import org.onmyway.project.domain.service.LocationProvider

fun LocalTime.formatAmPm(): String {
    val h = if (hour % 12 == 0) 12 else hour % 12
    val amPm = if (hour < 12) "AM" else "PM"
    val m = minute.toString().padStart(2, '0')
    return "$h:$m $amPm"
}

@Composable
fun CreatePostRoute(
    postId: String? = null,
    onClose: () -> Unit,
    onOpenVerification: () -> Unit = {},
    areaRepository: AreaRepository = koinInject(),
    commutePostRepository: CommutePostRepository = koinInject(),
    locationProvider: LocationProvider = koinInject(),
    authRepository: AuthRepository = koinInject(),
    profileRepository: ProfileRepository = koinInject(),
    verificationRepository: VerificationRepository = koinInject(),
    viewModel: CreatePostViewModel = viewModel {
        CreatePostViewModel(areaRepository, commutePostRepository, locationProvider, authRepository, profileRepository, verificationRepository, postId)
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                CreatePostUiEffect.Close -> onClose()
                CreatePostUiEffect.Published -> onClose()
                CreatePostUiEffect.OpenVerification -> onOpenVerification()
            }
        }
    }

    CreatePostScreen(
        state = state,
        onIntent = viewModel::onIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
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
                Text(text = if (state.isEditing) "Edit route" else "Post your route", style = type.titleM, color = colors.text)
                IconCircleButton(
                    icon = OmwIcons.Close,
                    contentDescription = "Close",
                    onClick = { onIntent(CreatePostUiIntent.CloseClicked) },
                    onDark = false,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Error banner
            if (state.errorMessage != null) {
                OmwCard(
                    modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 12.dp),
                    padding = PaddingValues(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = state.errorMessage,
                            style = type.body,
                            color = colors.danger,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OmwButton(
                            text = "OK",
                            style = OmwButtonStyle.Secondary,
                            onClick = { onIntent(CreatePostUiIntent.ErrorDismissed) },
                        )
                    }
                }
            }

            // 2. Kind tabs (only if not editing)
            if (!state.isEditing) {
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
                    val reqBg = if (isRequest) colors.ink else colors.surface
                    val reqContent = if (isRequest) colors.onInk else colors.text
                    val reqIconColor = if (isRequest) colors.lime else colors.text
                    val reqBorder = if (!isRequest) BorderStroke(1.dp, colors.line) else null

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(112.dp)
                            .clip(OmwShapes.cardL)
                            .background(reqBg)
                            .then(if (reqBorder != null) Modifier.border(reqBorder, OmwShapes.cardL) else Modifier)
                            .selectable(selected = isRequest, role = Role.Tab, onClick = { onIntent(CreatePostUiIntent.KindSelected(PostKind.Request)) })
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Icon(imageVector = OmwIcons.Person, contentDescription = null, modifier = Modifier.size(24.dp), tint = reqIconColor)
                        Column {
                            Text(text = "I need a ride", style = type.bodyStrongL, color = reqContent)
                            Text(text = "Request a seat", style = type.label, color = reqContent.copy(alpha = 0.75f))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // 3. Main Form
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Pickup & DropOff Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Pickup Card
                    OmwCard(
                        modifier = Modifier.weight(1f),
                        padding = PaddingValues(12.dp),
                        onClick = { onIntent(CreatePostUiIntent.AreaPickerOpened(AreaPickerTarget.Pickup)) },
                    ) {
                        Text(text = "Pickup area", style = type.fieldLabel, color = colors.textMuted)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = state.pickup?.name ?: "Select area",
                            style = type.bodyStrong,
                            color = if (state.pickup != null) colors.text else colors.textMuted,
                        )
                    }

                    // DropOff Card
                    OmwCard(
                        modifier = Modifier.weight(1f),
                        padding = PaddingValues(12.dp),
                        onClick = { onIntent(CreatePostUiIntent.AreaPickerOpened(AreaPickerTarget.DropOff)) },
                    ) {
                        Text(text = "Drop-off area", style = type.fieldLabel, color = colors.textMuted)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = state.dropOff?.name ?: "Select area",
                            style = type.bodyStrong,
                            color = if (state.dropOff != null) colors.text else colors.textMuted,
                        )
                    }
                }

                state.errors["pickup"]?.let { Text(text = it, style = type.label, color = colors.danger) }
                state.errors["dropOff"]?.let { Text(text = it, style = type.label, color = colors.danger) }
                state.errors["sameArea"]?.let { Text(text = it, style = type.label, color = colors.danger) }

                // Time window Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // From time
                    OmwCard(
                        modifier = Modifier.weight(1f),
                        padding = PaddingValues(12.dp),
                    ) {
                        Text(text = "Departure window from", style = type.fieldLabel, color = colors.textMuted)
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(OmwShapes.button)
                                .background(colors.background)
                                .clickable { onIntent(CreatePostUiIntent.TimeChipClicked(TimeTarget.From)) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = state.departFrom?.formatAmPm() ?: "Select time",
                                style = type.bodyStrong,
                                color = if (state.departFrom != null) colors.text else colors.textMuted,
                            )
                        }
                    }

                    // To time
                    OmwCard(
                        modifier = Modifier.weight(1f),
                        padding = PaddingValues(12.dp),
                    ) {
                        Text(text = "Departure window to", style = type.fieldLabel, color = colors.textMuted)
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(OmwShapes.button)
                                .background(colors.background)
                                .clickable { onIntent(CreatePostUiIntent.TimeChipClicked(TimeTarget.To)) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val defaultToText = state.departFrom?.let { LocalTime.fromSecondOfDay((it.toSecondOfDay() + 900) % 86400).formatAmPm() } ?: "+15 min"
                            Text(
                                text = state.departTo?.formatAmPm() ?: defaultToText,
                                style = type.bodyStrong,
                                color = if (state.departTo != null) colors.text else colors.textMuted,
                            )
                        }
                    }
                }

                state.errors["departFrom"]?.let { Text(text = it, style = type.label, color = colors.danger) }
                state.errors["window"]?.let { Text(text = it, style = type.label, color = colors.danger) }

                // Arrive by & Days
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Arrive by card
                    OmwCard(
                        modifier = Modifier.weight(1f),
                        padding = PaddingValues(12.dp),
                    ) {
                        Text(text = "Arrive by", style = type.fieldLabel, color = colors.textMuted)
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(OmwShapes.button)
                                .background(colors.background)
                                .clickable { onIntent(CreatePostUiIntent.TimeChipClicked(TimeTarget.ArriveBy)) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = state.arriveBy?.formatAmPm() ?: "Optional",
                                style = type.bodyStrong,
                                color = if (state.arriveBy != null) colors.text else colors.textMuted,
                            )
                        }
                    }
                }

                // Days Card
                OmwCard(padding = PaddingValues(14.dp)) {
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
                            padding = PaddingValues(12.dp),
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
                            label = "Suggested fuel share (Rs)",
                            value = state.fuelSharePkr,
                            onValueChange = { onIntent(CreatePostUiIntent.FuelShareChanged(it)) },
                            placeholder = "300",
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
                            padding = PaddingValues(12.dp),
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
                            label = "Min budget (Rs)",
                            value = state.budgetMinPkr,
                            onValueChange = { onIntent(CreatePostUiIntent.BudgetMinChanged(it)) },
                            placeholder = "250",
                            numeric = true,
                            modifier = Modifier.weight(0.9f),
                        )

                        FieldCard(
                            label = "Max budget (Rs)",
                            value = state.budgetMaxPkr,
                            onValueChange = { onIntent(CreatePostUiIntent.BudgetMaxChanged(it)) },
                            placeholder = "300",
                            numeric = true,
                            modifier = Modifier.weight(0.9f),
                        )
                    }
                    state.errors["budget"]?.let {
                        Text(text = it, style = type.label, color = colors.danger)
                    }
                }

                PrivacyNote("Members see your area, never your address. Share the exact pickup point in chat after a seat is confirmed.")
            }
        }

        // Area Picker Bottom Sheet
        if (state.areaPicker != null) {
            val isPickupTarget = state.areaPicker == AreaPickerTarget.Pickup
            val titleText = if (isPickupTarget) "Choose pickup area" else "Choose drop-off area"
            val otherSelectedId = if (isPickupTarget) state.dropOff?.id else state.pickup?.id
            val currentSelectedId = if (isPickupTarget) state.pickup?.id else state.dropOff?.id

            val options = state.areas.map { area ->
                val isOther = area.id == otherSelectedId
                val isCurrent = area.id == currentSelectedId
                val disabledMsg = if (isOther) {
                    if (isPickupTarget) "Already your drop-off" else "Already your pickup"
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
                if (granted) onIntent(CreatePostUiIntent.UseMyLocationClicked)
            }

            val topAction: (@Composable () -> Unit)? = if (isPickupTarget) {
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
                query = state.areaQuery,
                options = options,
                onQueryChange = { onIntent(CreatePostUiIntent.AreaQueryChanged(it)) },
                onPick = { onIntent(CreatePostUiIntent.AreaPicked(it)) },
                onDismiss = { onIntent(CreatePostUiIntent.AreaPickerClosed) },
                topAction = topAction,
            )
        }

        // Time Picker Dialog
        if (state.timePicker != null) {
            val initialTime = when (state.timePicker) {
                TimeTarget.From -> state.departFrom ?: LocalTime(8, 0)
                TimeTarget.To -> state.departTo ?: LocalTime(8, 15)
                TimeTarget.ArriveBy -> state.arriveBy ?: LocalTime(9, 0)
            }
            val timePickerState = rememberTimePickerState(
                initialHour = initialTime.hour,
                initialMinute = initialTime.minute,
                is24Hour = false,
            )

            AlertDialog(
                onDismissRequest = { onIntent(CreatePostUiIntent.TimePickerClosed) },
                title = { Text(text = "Select time", style = type.titleS) },
                text = {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        TimePicker(state = timePickerState)
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val picked = LocalTime(timePickerState.hour, timePickerState.minute)
                            onIntent(CreatePostUiIntent.TimePicked(picked))
                        },
                    ) {
                        Text(text = "OK", color = colors.ink)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { onIntent(CreatePostUiIntent.TimePickerClosed) }) {
                        Text(text = "Cancel", color = colors.textMuted)
                    }
                },
            )
        }

        // Offer Gating Sheet
        if (state.showOfferGatingSheet) {
            OfferGatingSheet(
                state = state,
                onDismiss = { onIntent(CreatePostUiIntent.DismissOfferGating) },
                onGoToVerification = { onIntent(CreatePostUiIntent.OpenVerificationClicked) },
            )
        }

        // Pinned Bottom Button
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            OmwButton(
                text = if (state.isPublishing) "Publishing…" else state.publishLabel,
                style = OmwButtonStyle.Primary,
                large = true,
                enabled = !state.isPublishing,
                onClick = { onIntent(CreatePostUiIntent.PublishClicked) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
