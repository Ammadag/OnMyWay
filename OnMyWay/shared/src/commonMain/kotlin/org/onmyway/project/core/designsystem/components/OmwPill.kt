package org.onmyway.project.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.onmyway.project.core.designsystem.theme.OmwShapes
import org.onmyway.project.core.designsystem.theme.OmwTheme

enum class PillTone { Lime, Violet, Ink, Neutral, VioletSoft }

@Composable
fun OmwPill(text: String, tone: PillTone, modifier: Modifier = Modifier) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    val (bg, content) = when (tone) {
        PillTone.Lime -> colors.lime to colors.onLime
        PillTone.Violet -> colors.violet to colors.onViolet
        PillTone.Ink -> colors.ink to colors.onInk
        PillTone.Neutral -> colors.background to colors.text
        PillTone.VioletSoft -> colors.violetSoft to colors.violet
    }

    val textStyle = if (tone == PillTone.Neutral) {
        type.label.copy(fontWeight = FontWeight.Medium)
    } else {
        type.labelBold
    }

    Box(
        modifier = modifier
            .background(bg, shape = OmwShapes.pill)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = textStyle, color = content)
    }
}

@Composable
fun OfferPill(modifier: Modifier = Modifier) = OmwPill("Offer", PillTone.Lime, modifier)

@Composable
fun RequestPill(modifier: Modifier = Modifier) = OmwPill("Request", PillTone.Violet, modifier)
