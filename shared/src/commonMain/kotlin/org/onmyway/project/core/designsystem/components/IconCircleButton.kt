package org.onmyway.project.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.onmyway.project.core.designsystem.theme.OmwTheme

@Composable
fun IconCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDark: Boolean = false,
    badge: Boolean = false,
) {
    val colors = OmwTheme.colors

    val bg = if (onDark) colors.inkRaised else colors.surface
    val iconColor = if (onDark) colors.onInk else colors.text
    val borderModifier = if (onDark) Modifier.border(BorderStroke(1.dp, colors.inkLine), CircleShape) else Modifier

    Box(
        modifier = modifier
            .size(44.dp)
            .then(borderModifier)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = iconColor,
        )
        if (badge) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .offset(x = 10.dp, y = (-11).dp)
                    .clip(CircleShape)
                    .background(colors.lime),
            )
        }
    }
}
