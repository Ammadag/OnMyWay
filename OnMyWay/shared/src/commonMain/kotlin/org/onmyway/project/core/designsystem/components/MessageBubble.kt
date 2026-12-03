package org.onmyway.project.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.onmyway.project.core.designsystem.theme.OmwShapes
import org.onmyway.project.core.designsystem.theme.OmwTheme

@Composable
fun MessageBubble(
    text: String,
    mine: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    val bg = if (mine) colors.ink else colors.surface
    val content = if (mine) colors.onInk else colors.text
    val shape = if (mine) OmwShapes.bubbleMine else OmwShapes.bubbleTheirs

    Box(
        modifier = modifier
            .widthIn(max = 272.dp)
            .clip(shape)
            .background(bg)
            .padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Text(
            text = text,
            style = type.body.copy(lineHeight = 20.sp),
            color = content,
        )
    }
}
