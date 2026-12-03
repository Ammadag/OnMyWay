package org.onmyway.project.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import org.onmyway.project.core.designsystem.theme.OmwTheme

enum class RouteMapStyle { Compact, Full }

@Composable
fun RouteMapArt(
    modifier: Modifier = Modifier,
    style: RouteMapStyle = RouteMapStyle.Compact,
    showPickupArea: Boolean = false,
) {
    val colors = OmwTheme.colors

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .clearAndSetSemantics {},
    ) {
        val w = size.width
        val h = size.height

        val bgColor = if (style == RouteMapStyle.Compact) colors.inkSunken else colors.ink
        drawRect(color = bgColor)

        val streetColor = if (style == RouteMapStyle.Compact) colors.mapStreet else colors.mapStreetLarge
        val streetStroke = if (style == RouteMapStyle.Compact) 10.dp.toPx() else 16.dp.toPx()

        drawLine(streetColor, Offset(0f, 0.28f * h), Offset(w, 0.28f * h), strokeWidth = streetStroke)
        drawLine(streetColor, Offset(0f, 0.74f * h), Offset(w, 0.74f * h), strokeWidth = streetStroke)
        drawLine(streetColor, Offset(0.22f * w, 0f), Offset(0.22f * w, h), strokeWidth = streetStroke)
        drawLine(streetColor, Offset(0.70f * w, 0f), Offset(0.70f * w, h), strokeWidth = streetStroke)

        if (style == RouteMapStyle.Full) {
            drawLine(
                streetColor,
                Offset(0f, 0.54f * h),
                Offset(w, 0.43f * h),
                strokeWidth = 26.dp.toPx(),
            )
        }

        val routePath = Path().apply {
            moveTo(0.11f * w, 0.76f * h)
            cubicTo(
                0.28f * w, 0.74f * h,
                0.31f * w, 0.46f * h,
                0.50f * w, 0.44f * h,
            )
            cubicTo(
                0.70f * w, 0.42f * h,
                0.80f * w, 0.28f * h,
                0.89f * w, 0.22f * h,
            )
        }
        val routeStroke = if (style == RouteMapStyle.Full) 5.dp.toPx() else 4.dp.toPx()
        drawPath(
            path = routePath,
            color = colors.lime,
            style = Stroke(width = routeStroke, cap = StrokeCap.Round),
        )

        val startPt = Offset(0.11f * w, 0.76f * h)
        if (style == RouteMapStyle.Compact) {
            drawCircle(colors.ink, radius = 8.dp.toPx(), center = startPt)
            drawCircle(colors.lime, radius = 8.dp.toPx(), center = startPt, style = Stroke(width = 3.dp.toPx()))
        } else if (showPickupArea) {
            drawCircle(colors.lime.copy(alpha = 0.10f), radius = 50.dp.toPx(), center = startPt)
            drawCircle(
                colors.lime.copy(alpha = 0.60f),
                radius = 50.dp.toPx(),
                center = startPt,
                style = Stroke(
                    width = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)),
                ),
            )
        }

        val endPt = Offset(0.89f * w, 0.22f * h)
        val sqSize = if (style == RouteMapStyle.Full) 22.dp.toPx() else 16.dp.toPx()
        val corner = if (style == RouteMapStyle.Full) 6.dp.toPx() else 4.dp.toPx()
        drawRoundRect(
            color = colors.onInk,
            topLeft = Offset(endPt.x - sqSize / 2, endPt.y - sqSize / 2),
            size = Size(sqSize, sqSize),
            cornerRadius = CornerRadius(corner, corner),
        )
    }
}
