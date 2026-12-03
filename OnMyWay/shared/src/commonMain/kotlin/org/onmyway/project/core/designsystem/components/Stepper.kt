package org.onmyway.project.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import org.onmyway.project.core.designsystem.theme.OmwShapes
import org.onmyway.project.core.designsystem.theme.OmwTheme

@Composable
fun Stepper(
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    min: Int,
    max: Int,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val canDec = value > min
        val canInc = value < max

        Box(
            modifier = Modifier
                .width(44.dp)
                .height(36.dp)
                .clip(OmwShapes.small)
                .background(colors.background.copy(alpha = if (canDec) 1f else 0.5f))
                .clickable(enabled = canDec, onClick = onDecrement),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = "−", style = type.titleS, color = colors.text.copy(alpha = if (canDec) 1f else 0.4f))
        }

        Text(text = "$value", style = type.numeralL, color = colors.text)

        Box(
            modifier = Modifier
                .width(44.dp)
                .height(36.dp)
                .clip(OmwShapes.small)
                .background(colors.ink.copy(alpha = if (canInc) 1f else 0.5f))
                .clickable(enabled = canInc, onClick = onIncrement),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = "+", style = type.titleS, color = colors.lime.copy(alpha = if (canInc) 1f else 0.4f))
        }
    }
}
