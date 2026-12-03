package org.onmyway.project.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import org.onmyway.project.core.designsystem.theme.OmwTheme

@Composable
fun SeatMeter(
    total: Int,
    taken: Int,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors

    Row(
        modifier = modifier.width(132.dp).height(10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val count = total.coerceAtLeast(1)
        repeat(count) { index ->
            val isTaken = index < taken
            val color = if (isTaken) colors.lime else colors.inkLine

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(color),
            )
        }
    }
}
