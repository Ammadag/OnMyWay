package org.onmyway.project.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.onmyway.project.core.designsystem.theme.OmwShapes
import org.onmyway.project.core.designsystem.theme.OmwTheme

enum class WeekDayStatus { Done, Today, Upcoming, None }

data class WeekDayUi(val dayShort: String, val status: WeekDayStatus, val statusText: String)

@Composable
fun WeekStrip(
    days: List<WeekDayUi>,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        days.take(5).forEach { dayUi ->
            val isToday = dayUi.status == WeekDayStatus.Today
            val isUpcoming = dayUi.status == WeekDayStatus.Upcoming
            val dashedColor = colors.dashed

            val bg = when {
                isToday -> colors.ink
                else -> colors.surface
            }

            val dayColor = when {
                isToday -> colors.onInkMuted
                else -> colors.textMuted
            }

            val statusColor = when {
                isToday -> colors.lime
                else -> colors.text
            }

            val borderModifier = if (isUpcoming) {
                Modifier.drawBehind {
                    drawRoundRect(
                        color = dashedColor,
                        style = Stroke(
                            width = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)),
                        ),
                    )
                }
            } else Modifier

            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .then(borderModifier)
                    .background(bg, shape = OmwShapes.button)
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(text = dayUi.dayShort, style = type.label, color = dayColor)
                Text(
                    text = dayUi.statusText,
                    style = type.labelBold.copy(fontSize = 13.sp),
                    color = statusColor,
                )
            }
        }
    }
}
