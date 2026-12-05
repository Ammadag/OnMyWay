package org.onmyway.project.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.onmyway.project.core.designsystem.theme.OmwTheme

enum class AvatarTone { Lime, Violet, Coral, White }

@Composable
fun OmwAvatar(
    initials: String,
    size: Dp,
    tone: AvatarTone,
    modifier: Modifier = Modifier,
    ringColor: Color? = null,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    val (bg, content) = when (tone) {
        AvatarTone.Lime -> colors.lime to colors.onLime
        AvatarTone.Violet -> colors.violetSoft to colors.violet
        AvatarTone.Coral -> colors.coralSoft to colors.onCoralSoft
        AvatarTone.White -> colors.surface to colors.text
    }

    val fontSize = (size.value * 0.33f).coerceAtLeast(11f).sp
    val fontStyle = if (size >= 48.dp) type.titleS else type.labelBold

    val clipModifier = if (ringColor != null) {
        modifier.border(2.dp, ringColor, CircleShape)
    } else {
        modifier
    }

    Box(
        modifier = clipModifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            style = fontStyle.copy(fontSize = fontSize),
            color = content,
        )
    }
}

@Composable
fun AvatarStack(
    avatars: List<Pair<String, AvatarTone>>,
    size: Dp = 30.dp,
    ringColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier) {
        avatars.forEachIndexed { index, (initials, tone) ->
            val offset = if (index > 0) (-8 * index).dp else 0.dp
            OmwAvatar(
                initials = initials,
                size = size,
                tone = tone,
                ringColor = ringColor,
                modifier = Modifier.offset(x = offset),
            )
        }
    }
}
