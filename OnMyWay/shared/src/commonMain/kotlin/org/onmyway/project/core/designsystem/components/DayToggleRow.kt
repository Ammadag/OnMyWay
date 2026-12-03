package org.onmyway.project.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.datetime.DayOfWeek
import org.onmyway.project.core.designsystem.theme.OmwTheme

data class DayToggleUi(val day: DayOfWeek, val isSelected: Boolean)

@Composable
fun DayToggleRow(
    days: List<DayToggleUi>,
    onToggle: (DayOfWeek) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        days.forEach { item ->
            val bg = if (item.isSelected) colors.lime else colors.background
            val content = if (item.isSelected) colors.onLime else colors.textMuted
            val letter = item.day.name.first().toString()

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(bg)
                    .toggleable(
                        value = item.isSelected,
                        onValueChange = { onToggle(item.day) },
                        role = Role.Checkbox,
                    )
                    .semantics { contentDescription = item.day.name },
                contentAlignment = Alignment.Center,
            ) {
                Text(text = letter, style = type.labelBold, color = content)
            }
        }
    }
}
