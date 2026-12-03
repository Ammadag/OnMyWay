package org.onmyway.project.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import org.onmyway.project.core.designsystem.theme.OmwShapes
import org.onmyway.project.core.designsystem.theme.OmwTheme

enum class OmwButtonStyle { Primary, Accent, Secondary, OnDarkOutline, Soft }

@Composable
fun OmwButton(
    text: String,
    style: OmwButtonStyle = OmwButtonStyle.Primary,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    large: Boolean = false,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    val containerColor = when (style) {
        OmwButtonStyle.Primary -> colors.ink
        OmwButtonStyle.Accent -> colors.lime
        OmwButtonStyle.Secondary -> colors.surface
        OmwButtonStyle.OnDarkOutline -> Color.Transparent
        OmwButtonStyle.Soft -> colors.background
    }

    val contentColor = when (style) {
        OmwButtonStyle.Primary -> colors.onInk
        OmwButtonStyle.Accent -> colors.onLime
        OmwButtonStyle.Secondary -> colors.text
        OmwButtonStyle.OnDarkOutline -> colors.onInk
        OmwButtonStyle.Soft -> colors.text
    }

    val border = when (style) {
        OmwButtonStyle.Secondary -> BorderStroke(1.dp, colors.lineStrong)
        OmwButtonStyle.OnDarkOutline -> BorderStroke(1.dp, colors.inkOutline)
        else -> null
    }

    val height = if (large) 56.dp else 48.dp
    val shape = if (large) OmwShapes.cardS else OmwShapes.button
    val textStyle = if (large) type.button else type.buttonS

    Button(
        onClick = onClick,
        modifier = modifier.height(height),
        enabled = enabled,
        shape = shape,
        border = border,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.5f),
            disabledContentColor = contentColor.copy(alpha = 0.5f),
        ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp).padding(end = 8.dp),
                    tint = contentColor,
                )
            }
            Text(text = text, style = textStyle)
        }
    }
}
