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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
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
import org.onmyway.project.domain.repository.AreaRepository
import org.onmyway.project.domain.repository.CommutePostRepository

fun LocalTime.formatAmPm(): String {
    val h = if (hour % 12 == 0) 12 else hour % 12
    val amPm = if (hour < 12) "AM" else "PM"
    val m = minute.toString().padStart(2, '0')
    return "$h:$m $amPm"
}

@Composable
fun CreatePostRoute(
    onClose: () -> Unit,
    areaRepository: AreaRepository = koinInject(),
    commutePostRepository: CommutePostRepository = koinInject(),
    viewModel: CreatePostViewModel = viewModel { CreatePostViewModel(areaRepository, commutePostRepository) },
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
                Text(text = "Post your route", style = type.titleM, color = colors.text)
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
                // Route Card (Buttons)
                OmwCard(padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
                    // Pickup Area Button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onIntent(CreatePostUiIntent.AreaPickerOpened(AreaPickerTarget.Pickup)) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .border(3.dp, colors.ink, CircleShape),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Pickup area", style = type.fieldLabel, color = colors.textMuted)
                            val valueText = state.pickup?.let { "${it.name} · ${it.city}" } ?: "Choose an area"
                            val textColor = if (state.pickup != null) colors.text else colors.textMuted
                            Text(text = valueText, style = type.bodyStrong, color = textColor)
                        }
                    }

                    state.errors["pickup"]?.let {
                        Text(text = it, style = type.label, color = colors.danger, modifier = Modifier.padding(start = 24.dp, bottom = 4.dp))
                    }

                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.line))

                    // DropOff Area Button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onIntent(CreatePostUiIntent.AreaPickerOpened(AreaPickerTarget.DropOff)) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(colors.ink, shape = OmwShapes.small),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Drop-off area", style = type.fieldLabel, color = colors.textMuted)
                            val valueText = state.dropOff?.let { "${it.name} · ${it.city}" } ?: "Choose an area"
                            val textColor = if (state.dropOff != null) colors.text else colors.textMuted
                            Text(text = valueText, style = type.bodyStrong, color = textColor)
                        }
                    }

                    state.errors["dropOff"]?.let {
                        Text(text = it, style = type.label, color = colors.danger, modifier = Modifier.padding(start = 24.dp, bottom = 4.dp))
                    }
                    state.errors["sameArea"]?.let {
                        Text(text = it, style = type.label, color = colors.danger, modifier = Modifier.padding(start = 24.dp, bottom = 4.dp))
                    }
                }

                // Times Row (Chips)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Leave between card
                    OmwCard(
                        modifier = Modifier.weight(1.5f),
                        padding = PaddingValues(12.dp),
                    ) {
                        Text(text = "Leave between", style = type.fieldLabel, color = colors.textMuted)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // From Chip
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(OmwShapes.button)
                                    .background(colors.background)
                                    .clickable { onIntent(CreatePostUiIntent.TimeChipClicked(TimeTarget.From)) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = state.departFrom?.formatAmPm() ?: "From",
                                    style = type.bodyStrong,
                                    color = if (state.departFrom != null) colors.text else colors.textMuted,
                                )
                            }
                            // To Chip
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(OmwShapes.button)
                                    .background(colors.background)
                                    .clickable { onIntent(CreatePostUiIntent.TimeChipClicked(TimeTarget.To)) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = state.departTo?.formatAmPm() ?: "To",
                                    style = type.bodyStrong,
                                    color = if (state.departTo != null) colors.text else colors.textMuted,
                                )
                            }
                        }
                        state.errors["departFrom"]?.let {
                            Text(text = it, style = type.label, color = colors.danger, modifier = Modifier.padding(top = 4.dp))
                        }
                        state.errors["departTo"]?.let {
                            Text(text = it, style = type.label, color = colors.danger, modifier = Modifier.padding(top = 4.dp))
                        }
                        state.errors["window"]?.let {
                            Text(text = it, style = type.label, color = colors.danger, modifier = Modifier.padding(top = 4.dp))
                        }
                    }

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
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            val isPickupTarget = state.areaPicker == AreaPickerTarget.Pickup
            val titleText = if (isPickupTarget) "Choose pickup area" else "Choose drop-off area"
            val otherSelectedId = if (isPickupTarget) state.dropOff?.id else state.pickup?.id
            val currentSelectedId = if (isPickupTarget) state.pickup?.id else state.dropOff?.id

            ModalBottomSheet(
                onDismissRequest = { onIntent(CreatePostUiIntent.AreaPickerClosed) },
                sheetState = sheetState,
                containerColor = colors.surface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Text(text = titleText, style = type.titleS, color = colors.text)
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = state.areaQuery,
                        onValueChange = { onIntent(CreatePostUiIntent.AreaQueryChanged(it)) },
                        placeholder = { Text("Search areas", color = colors.textMuted) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = OmwShapes.cardS,
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = colors.line,
                            focusedBorderColor = colors.ink,
                        ),
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (state.areas.isEmpty()) {
                        Text(
                            text = "Couldn't load areas. Check your connection.",
                            style = type.body,
                            color = colors.textMuted,
                            modifier = Modifier.padding(vertical = 24.dp),
                        )
                    } else {
                        val grouped = state.areas.groupBy { it.city }
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(360.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            grouped.forEach { (city, cityAreas) ->
                                item {
                                    Text(
                                        text = city,
                                        style = type.labelStrong,
                                        color = colors.textMuted,
                                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                                    )
                                }
                                items(cityAreas, key = { it.id }) { area ->
                                    val isOther = area.id == otherSelectedId
                                    val isCurrent = area.id == currentSelectedId

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .clip(OmwShapes.cardS)
                                            .background(if (isCurrent) colors.line else colors.surface)
                                            .clickable(enabled = !isOther) {
                                                onIntent(CreatePostUiIntent.AreaPicked(area.id))
                                            }
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column {
                                            Text(
                                                text = area.name,
                                                style = type.bodyStrong,
                                                color = if (isOther) colors.textMuted else colors.text,
                                            )
                                            if (isOther) {
                                                val disabledMsg = if (isPickupTarget) "Already your drop-off" else "Already your pickup"
                                                Text(text = disabledMsg, style = type.label, color = colors.textMuted)
                                            }
                                        }
                                        if (isCurrent) {
                                            Icon(
                                                imageVector = OmwIcons.Check,
                                                contentDescription = null,
                                                tint = colors.lime,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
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
                confirmButton = {
                    TextButton(
                        onClick = {
                            onIntent(CreatePostUiIntent.TimePicked(LocalTime(timePickerState.hour, timePickerState.minute)))
                        }
                    ) {
                        Text("OK", color = colors.ink)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { onIntent(CreatePostUiIntent.TimePickerClosed) }) {
                        Text("Cancel", color = colors.textMuted)
                    }
                },
                text = {
                    TimePicker(state = timePickerState)
                },
            )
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
