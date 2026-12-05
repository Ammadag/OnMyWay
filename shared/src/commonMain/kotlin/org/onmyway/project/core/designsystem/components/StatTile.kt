package org.onmyway.project.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import org.onmyway.project.core.designsystem.theme.OmwShapes
import org.onmyway.project.core.designsystem.theme.OmwTheme

@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onDark: Boolean = false,
    big: Boolean = false,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    val bg = if (onDark) colors.inkRaised else colors.surface
    val valueColor = if (onDark) colors.onInk else colors.text
    val labelColor = if (onDark) colors.onInkMuted else colors.textMuted

    val valueStyle = if (big) type.numeralL else type.numeral
    val labelStyle = if (big) type.label else type.caption

    Column(
        modifier = modifier
            .clip(OmwShapes.cardS)
            .background(bg)
            .padding(12.dp),
    ) {
        Text(text = value, style = valueStyle, color = valueColor)
        Text(text = label, style = labelStyle, color = labelColor)
    }
}
