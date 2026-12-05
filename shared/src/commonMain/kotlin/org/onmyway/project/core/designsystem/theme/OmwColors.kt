package org.onmyway.project.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class OmwColors(
    // Dark surfaces
    val ink: Color = Color(0xFF10131C),          // dark headers, primary button on light, text
    val inkRaised: Color = Color(0xFF1B2030),    // cards on dark, icon buttons on dark
    val inkSunken: Color = Color(0xFF141824),    // map tiles inside dark cards
    val inkLine: Color = Color(0xFF2A3042),      // borders on dark, empty seat segment
    val inkOutline: Color = Color(0xFF3A4156),   // outline buttons on dark
    val onInk: Color = Color(0xFFFFFFFF),
    val onInkMuted: Color = Color(0xFFA3A9B8),   // secondary text on dark
    val mapStreet: Color = Color(0xFF232938),    // street lines in small maps
    val mapStreetLarge: Color = Color(0xFF1B2030), // street lines in full-width maps
    // Light surfaces
    val background: Color = Color(0xFFEEF0F4),
    val surface: Color = Color(0xFFFFFFFF),
    val line: Color = Color(0xFFE1E4EA),
    val lineStrong: Color = Color(0xFFD5D9E1),
    val dashed: Color = Color(0xFFB9BFCC),
    val text: Color = Color(0xFF10131C),
    val textMuted: Color = Color(0xFF5E6474),
    // Accents
    val lime: Color = Color(0xFFC6F432),         // offers, your ride, primary on dark
    val onLime: Color = Color(0xFF10131C),
    val violet: Color = Color(0xFF2E2A6B),       // requests
    val onViolet: Color = Color(0xFFFFFFFF),
    val violetSoft: Color = Color(0xFFE4E2FA),   // request avatars, info banners
    val violetMid: Color = Color(0xFF8D89D6),    // "in review" progress segment
    val coralSoft: Color = Color(0xFFFFE3D6),    // third avatar tone
    val onCoralSoft: Color = Color(0xFF8A2E0E),
    val danger: Color = Color(0xFFB42318),       // sign out
)

val LocalOmwColors = staticCompositionLocalOf { OmwColors() }
