package org.onmyway.project.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

object OmwTheme {
    val colors: OmwColors @Composable get() = LocalOmwColors.current
    val type: OmwTypography @Composable get() = LocalOmwTypography.current
}

@Composable
fun OnMyWayTheme(content: @Composable () -> Unit) {
    val colors = OmwColors()
    val type = rememberOmwTypography()
    CompositionLocalProvider(LocalOmwColors provides colors, LocalOmwTypography provides type) {
        MaterialTheme(
            colorScheme = lightColorScheme(
                primary = colors.ink, onPrimary = colors.onInk,
                secondary = colors.lime, onSecondary = colors.onLime,
                tertiary = colors.violet, onTertiary = colors.onViolet,
                background = colors.background, onBackground = colors.text,
                surface = colors.surface, onSurface = colors.text,
                surfaceVariant = colors.background, onSurfaceVariant = colors.textMuted,
                outline = colors.line, error = colors.danger,
            ),
            typography = Typography(
                bodyLarge = type.bodyL, bodyMedium = type.body, bodySmall = type.label,
                titleLarge = type.titleL, titleMedium = type.titleS, labelLarge = type.button,
            ),
            content = content,
        )
    }
}
