package org.onmyway.project.core.designsystem.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.onmyway.project.core.designsystem.theme.OmwTheme

@Composable
fun MessageMeta(
    text: String,
    mine: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    Text(
        text = text,
        style = type.caption,
        color = colors.textMuted,
        modifier = modifier.padding(top = 4.dp),
    )
}
