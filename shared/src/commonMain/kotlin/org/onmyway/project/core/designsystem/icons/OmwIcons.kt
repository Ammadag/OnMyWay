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
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 21f)
                curveTo(5.5f, 17f, 8.5f, 15f, 12f, 15f)
                curveTo(15.5f, 15f, 18.5f, 17f, 20f, 21f)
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
                curveTo(18f, 4.7f, 15.3f, 2f, 12f, 2f)
                curveTo(8.7f, 2f, 6f, 4.7f, 6f, 8f)
                curveTo(6f, 15f, 3f, 17f, 3f, 17f)
                lineTo(21f, 17f)
                curveTo(21f, 17f, 18f, 15f, 18f, 8f)
                close()
                moveTo(13.7f, 21f)
                curveTo(13.3f, 21.6f, 12.7f, 22f, 12f, 22f)
                curveTo(11.3f, 22f, 10.7f, 21.6f, 10.3f, 21f)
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
                moveTo(15f, 18f)
                lineTo(9f, 12f)
                lineTo(15f, 6f)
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
                close()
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
                moveTo(12f, 3f)
                lineTo(20f, 6f)
                lineTo(20f, 12f)
                curveTo(20f, 16.5f, 16.6f, 20.4f, 12f, 21f)
                curveTo(7.4f, 20.4f, 4f, 16.5f, 4f, 12f)
                lineTo(4f, 6f)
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
                moveTo(5f, 12f)
                lineTo(10f, 17f)
                lineTo(19f, 7f)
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
                moveTo(12f, 4f)
                curveTo(16.4f, 4f, 20f, 7.6f, 20f, 12f)
                curveTo(20f, 16.4f, 16.4f, 20f, 12f, 20f)
                curveTo(7.6f, 20f, 4f, 16.4f, 4f, 12f)
                curveTo(4f, 7.6f, 7.6f, 4f, 12f, 4f)
                close()
                moveTo(12f, 8f)
                lineTo(12f, 12f)
                lineTo(14.5f, 14f)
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
                moveTo(3f, 6f)
                lineTo(21f, 6f)
                lineTo(21f, 18f)
                lineTo(3f, 18f)
                close()
                moveTo(14f, 11f)
                lineTo(18f, 11f)
                moveTo(14f, 14f)
                lineTo(17f, 14f)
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
                moveTo(4f, 11f)
                lineTo(20f, 11f)
                lineTo(20f, 21f)
                lineTo(4f, 21f)
                close()
                moveTo(8f, 11f)
                lineTo(8f, 7f)
                curveTo(8f, 4.8f, 9.8f, 3f, 12f, 3f)
                curveTo(14.2f, 3f, 16f, 4.8f, 16f, 7f)
                lineTo(16f, 11f)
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
                curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
                lineTo(3f, 5f)
                curveTo(3f, 3.9f, 3.9f, 3f, 5f, 3f)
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
                moveTo(12f, 3f)
                curveTo(17f, 3f, 21f, 7f, 21f, 12f)
                curveTo(21f, 17f, 17f, 21f, 12f, 21f)
                curveTo(7f, 21f, 3f, 17f, 3f, 12f)
                curveTo(3f, 7f, 7f, 3f, 12f, 3f)
                close()
                moveTo(12f, 8f)
                lineTo(12f, 8.5f)
                moveTo(12f, 12f)
                lineTo(12f, 16f)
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
                moveTo(9f, 6f)
                lineTo(15f, 12f)
                lineTo(9f, 18f)
            }
        }
    }

    val Logo: ImageVector by lazy {
        vector("Logo") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(8.5f, 18f)
                lineTo(15f, 18f)
                curveTo(16.9f, 18f, 18.5f, 16.4f, 18.5f, 14.5f)
                curveTo(18.5f, 12.6f, 16.9f, 11f, 15f, 11f)
                lineTo(9f, 11f)
                curveTo(7.1f, 11f, 5.5f, 9.4f, 5.5f, 7.5f)
                curveTo(5.5f, 5.6f, 7.1f, 4f, 9f, 4f)
                lineTo(15.5f, 4f)
            }
        }
    }

    val More: ImageVector by lazy {
        vector("More") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.5f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(12f, 6f)
                lineTo(12f, 6.1f)
                moveTo(12f, 12f)
                lineTo(12f, 12.1f)
                moveTo(12f, 18f)
                lineTo(12f, 18.1f)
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
                moveTo(9f, 2f)
                lineTo(15f, 2f)
                curveTo(16.1f, 2f, 17f, 2.9f, 17f, 4f)
                lineTo(17f, 20f)
                curveTo(17f, 21.1f, 16.1f, 22f, 15f, 22f)
                lineTo(9f, 22f)
                curveTo(7.9f, 22f, 7f, 21.1f, 7f, 20f)
                lineTo(7f, 4f)
                curveTo(7f, 2.9f, 7.9f, 2f, 9f, 2f)
                moveTo(11f, 18f)
                lineTo(13f, 18f)
            }
        }
    }
}
