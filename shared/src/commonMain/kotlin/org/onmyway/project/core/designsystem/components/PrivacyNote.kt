package org.onmyway.project.core.designsystem.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import org.onmyway.project.core.designsystem.theme.OmwTheme

@Composable
fun PrivacyNote(
    text: String,
    modifier: Modifier = Modifier,
    onDark: Boolean = false,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    val color = if (onDark) colors.onInkMuted else colors.textMuted

    Text(
        text = text,
        style = type.label.copy(lineHeight = 18.sp),
        color = color,
        modifier = modifier,
    )
}
