package org.onmyway.project.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import org.onmyway.project.core.designsystem.icons.OmwIcons
import org.onmyway.project.core.designsystem.theme.OmwShapes
import org.onmyway.project.core.designsystem.theme.OmwTheme

data class PickerOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val isDisabled: Boolean = false,
    val disabledReason: String? = null,
    val isSelected: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AreaPickerSheet(
    title: String,
    query: String,
    options: List<PickerOption>,
    onQueryChange: (String) -> Unit,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    topAction: (@Composable () -> Unit)? = null,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Text(text = title, style = type.titleS, color = colors.text)
            Spacer(modifier = Modifier.height(12.dp))

            topAction?.let {
                it()
                Spacer(modifier = Modifier.height(12.dp))
            }

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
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

            if (options.isEmpty()) {
                Text(
                    text = "No areas found.",
                    style = type.body,
                    color = colors.textMuted,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                val grouped = options.groupBy { it.subtitle }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    grouped.forEach { (subtitleGroup, cityAreas) ->
                        item {
                            Text(
                                text = subtitleGroup,
                                style = type.labelStrong,
                                color = colors.textMuted,
                                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                            )
                        }
                        items(cityAreas, key = { it.id }) { option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .clip(OmwShapes.cardS)
                                    .background(if (option.isSelected) colors.line else colors.surface)
                                    .clickable(enabled = !option.isDisabled) {
                                        onPick(option.id)
                                    }
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(
                                        text = option.title,
                                        style = type.bodyStrong,
                                        color = if (option.isDisabled) colors.textMuted else colors.text,
                                    )
                                    if (option.isDisabled && option.disabledReason != null) {
                                        Text(
                                            text = option.disabledReason,
                                            style = type.label,
                                            color = colors.textMuted,
                                        )
                                    }
                                }
                                if (option.isSelected) {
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
