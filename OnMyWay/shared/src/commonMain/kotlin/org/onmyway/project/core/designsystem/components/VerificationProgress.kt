package org.onmyway.project.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import org.onmyway.project.core.designsystem.theme.OmwTheme

enum class StepState { Done, InReview, Todo }

@Composable
fun VerificationProgress(
    steps: List<StepState>,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors

    Row(
        modifier = modifier.fillMaxWidth().height(8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        steps.take(4).forEach { state ->
            val color = when (state) {
                StepState.Done -> colors.ink
                StepState.InReview -> colors.violetMid
                StepState.Todo -> colors.line
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color),
            )
        }
    }
}
