package org.onmyway.project.core.designsystem.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object OmwIcons {
    private fun vector(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()

    val Home: ImageVector by lazy {
        vector("Home") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(3f, 11f)
                lineTo(12f, 4f)
                lineTo(21f, 11f)
                lineTo(21f, 20f)
                curveTo(21f, 20.55f, 20.55f, 21f, 20f, 21f)
                lineTo(15f, 21f)
                lineTo(15f, 15f)
                lineTo(9f, 15f)
                lineTo(9f, 21f)
                lineTo(4f, 21f)
                curveTo(3.45f, 21f, 3f, 20.55f, 3f, 20f)
                close()
            }
        }
    }

    val Car: ImageVector by lazy {
        vector("Car") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5f, 17f)
                lineTo(19f, 17f)
                lineTo(17.5f, 10.5f)
                curveTo(17.2f, 9.6f, 16.5f, 9f, 15.6f, 9f)
                lineTo(8.4f, 9f)
                curveTo(7.5f, 9f, 6.8f, 9.6f, 6.5f, 10.5f)
                close()
                moveTo(7.5f, 17f)
                lineTo(7.5f, 18f)
                moveTo(16.5f, 17f)
                lineTo(16.5f, 18f)
            }
        }
    }

    val Chats: ImageVector by lazy {
        vector("Chats") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(21f, 12f)
                curveTo(21f, 16.4f, 16.4f, 20f, 12f, 20f)
                curveTo(10.8f, 20f, 9.6f, 19.7f, 8.5f, 19.1f)
                lineTo(4f, 20f)
                lineTo(5f, 15.6f)
                curveTo(4.3f, 14.5f, 3.9f, 13.3f, 3.9f, 12f)
                curveTo(3.9f, 7.6f, 8.5f, 4f, 13f, 4f)
                curveTo(17.4f, 4f, 21f, 7.6f, 21f, 12f)
                close()
            }
        }
    }

    val Person: ImageVector by lazy {
        vector("Person") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 11f)
                curveTo(13.93f, 11f, 15.5f, 9.43f, 15.5f, 7.5f)
                curveTo(15.5f, 5.57f, 13.93f, 4f, 12f, 4f)
                curveTo(10.07f, 4f, 8.5f, 5.57f, 8.5f, 7.5f)
                curveTo(8.5f, 9.43f, 10.07f, 11f, 12f, 11f)
                close()
                moveTo(12f, 14f)
                curveTo(7.58f, 14f, 4f, 16.24f, 4f, 19f)
                lineTo(4f, 20f)
                lineTo(20f, 20f)
                lineTo(20f, 19f)
                curveTo(20f, 16.24f, 16.42f, 14f, 12f, 14f)
                close()
            }
        }
    }

    val Bell: ImageVector by lazy {
        vector("Bell") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(18f, 8f)
                curveTo(18f, 4.69f, 15.31f, 2f, 12f, 2f)
                curveTo(8.69f, 2f, 6f, 4.69f, 6f, 8f)
                curveTo(6f, 15f, 3f, 17f, 3f, 17f)
                lineTo(21f, 17f)
                curveTo(21f, 17f, 18f, 15f, 18f, 8f)
                close()
                moveTo(13.73f, 21f)
                curveTo(13.55f, 21.3f, 13.3f, 21.55f, 13f, 21.73f)
                curveTo(12.7f, 21.9f, 12.35f, 22f, 12f, 22f)
                curveTo(11.65f, 22f, 11.3f, 21.9f, 11f, 21.73f)
                curveTo(10.7f, 21.55f, 10.45f, 21.3f, 10.27f, 21f)
            }
        }
    }

    val Back: ImageVector by lazy {
        vector("Back") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(19f, 12f)
                lineTo(5f, 12f)
                moveTo(12f, 19f)
                lineTo(5f, 12f)
                lineTo(12f, 5f)
            }
        }
    }

    val Close: ImageVector by lazy {
        vector("Close") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(18f, 6f)
                lineTo(6f, 18f)
                moveTo(6f, 6f)
                lineTo(18f, 18f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        vector("Plus") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }
    }

    val Send: ImageVector by lazy {
        vector("Send") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(22f, 2f)
                lineTo(11f, 13f)
                moveTo(22f, 2f)
                lineTo(15f, 22f)
                lineTo(11f, 13f)
                lineTo(2f, 9f)
                lineTo(22f, 2f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        vector("Shield") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 22f)
                curveTo(12f, 22f, 20f, 18f, 20f, 12f)
                lineTo(20f, 5f)
                lineTo(12f, 2f)
                lineTo(4f, 5f)
                lineTo(4f, 12f)
                curveTo(4f, 18f, 12f, 22f, 12f, 22f)
                close()
            }
        }
    }

    val Check: ImageVector by lazy {
        vector("Check") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(20f, 6f)
                lineTo(9f, 17f)
                lineTo(4f, 12f)
            }
        }
    }

    val CheckDouble: ImageVector by lazy {
        vector("CheckDouble") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(18f, 6f)
                lineTo(7f, 17f)
                lineTo(2f, 12f)
                moveTo(22f, 6f)
                lineTo(11f, 17f)
                lineTo(8f, 14f)
            }
        }
    }

    val Clock: ImageVector by lazy {
        vector("Clock") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 22f)
                curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
                curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
                curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
                close()
                moveTo(12f, 6f)
                lineTo(12f, 12f)
                lineTo(16f, 14f)
            }
        }
    }

    val IdCard: ImageVector by lazy {
        vector("IdCard") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 4f)
                lineTo(20f, 4f)
                curveTo(21.1f, 4f, 22f, 4.9f, 22f, 6f)
                lineTo(22f, 18f)
                curveTo(22f, 19.1f, 21.1f, 20f, 20f, 20f)
                lineTo(4f, 20f)
                curveTo(2.9f, 20f, 2f, 19.1f, 2f, 18f)
                lineTo(2f, 6f)
                curveTo(2f, 4.9f, 2.9f, 4f, 4f, 4f)
                close()
                moveTo(8f, 10f)
                curveTo(9.1f, 10f, 10f, 9.1f, 10f, 8f)
                curveTo(10f, 6.9f, 9.1f, 6f, 8f, 6f)
                curveTo(6.9f, 6f, 6f, 6.9f, 6f, 8f)
                curveTo(6f, 9.1f, 6.9f, 10f, 8f, 10f)
                close()
                moveTo(14f, 9f)
                lineTo(18f, 9f)
                moveTo(14f, 13f)
                lineTo(18f, 13f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        vector("Lock") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(19f, 11f)
                lineTo(5f, 11f)
                curveTo(3.9f, 11f, 3f, 11.9f, 3f, 13f)
                lineTo(3f, 20f)
                curveTo(3f, 21.1f, 3.9f, 22f, 5f, 22f)
                lineTo(19f, 22f)
                curveTo(20.1f, 22f, 21f, 21.1f, 21f, 20f)
                lineTo(21f, 13f)
                curveTo(21f, 11.9f, 20.1f, 11f, 19f, 11f)
                close()
                moveTo(7f, 11f)
                lineTo(7f, 7f)
                curveTo(7f, 4.24f, 9.24f, 2f, 12f, 2f)
                curveTo(14.76f, 2f, 17f, 4.24f, 17f, 7f)
                lineTo(17f, 11f)
            }
        }
    }

    val SignOut: ImageVector by lazy {
        vector("SignOut") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9f, 21f)
                lineTo(5f, 21f)
                curveTo(4.45f, 21f, 4f, 20.55f, 4f, 20f)
                lineTo(4f, 4f)
                curveTo(4f, 3.45f, 4.45f, 3f, 5f, 3f)
                lineTo(9f, 3f)
                moveTo(16f, 17f)
                lineTo(21f, 12f)
                lineTo(16f, 7f)
                moveTo(21f, 12f)
                lineTo(9f, 12f)
            }
        }
    }

    val Info: ImageVector by lazy {
        vector("Info") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 22f)
                curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
                curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
                curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
                close()
                moveTo(12f, 16f)
                lineTo(12f, 12f)
                moveTo(12f, 8f)
                lineTo(12.01f, 8f)
            }
        }
    }

    val Chevron: ImageVector by lazy {
        vector("Chevron") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9f, 18f)
                lineTo(15f, 12f)
                lineTo(9f, 6f)
            }
        }
    }

    val Logo: ImageVector by lazy {
        vector("Logo") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 2f)
                lineTo(2f, 7f)
                lineTo(12f, 12f)
                lineTo(22f, 7f)
                close()
                moveTo(2f, 17f)
                lineTo(12f, 22f)
                lineTo(22f, 17f)
            }
        }
    }

    val More: ImageVector by lazy {
        vector("More") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 12f)
                lineTo(12.01f, 12f)
                moveTo(19f, 12f)
                lineTo(19.01f, 12f)
                moveTo(5f, 12f)
                lineTo(5.01f, 12f)
            }
        }
    }

    val Phone: ImageVector by lazy {
        vector("Phone") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(22f, 16.92f)
                lineTo(22f, 19.92f)
                curveTo(22f, 20.47f, 21.55f, 20.92f, 21f, 20.92f)
                curveTo(9.4f, 20.92f, 0f, 11.52f, 0f, 0f)
                curveTo(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                lineTo(4f, -1f)
            }
        }
    }

    val Swap: ImageVector by lazy {
        vector("Swap") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(7f, 10f)
                lineTo(12f, 5f)
                lineTo(17f, 10f)
                moveTo(12f, 5f)
                lineTo(12f, 19f)
            }
        }
    }

    val Location: ImageVector by lazy {
        vector("Location") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 21f)
                curveTo(12f, 21f, 19f, 15f, 19f, 10f)
                curveTo(19f, 6.13f, 15.87f, 3f, 12f, 3f)
                curveTo(8.13f, 3f, 5f, 6.13f, 5f, 10f)
                curveTo(5f, 15f, 12f, 21f, 12f, 21f)
                close()
                moveTo(12f, 12f)
                curveTo(13.1f, 12f, 14f, 11.1f, 14f, 10f)
                curveTo(14f, 8.9f, 13.1f, 8f, 12f, 8f)
                curveTo(10.9f, 8f, 10f, 8.9f, 10f, 10f)
                curveTo(10f, 11.1f, 10.9f, 12f, 12f, 12f)
                close()
            }
        }
    }
}
