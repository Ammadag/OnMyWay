package org.onmyway.project.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import onmyway.shared.generated.resources.Res
import onmyway.shared.generated.resources.inter_bold
import onmyway.shared.generated.resources.inter_medium
import onmyway.shared.generated.resources.inter_regular
import onmyway.shared.generated.resources.inter_semibold
import onmyway.shared.generated.resources.sora_bold
import onmyway.shared.generated.resources.sora_semibold
import org.jetbrains.compose.resources.Font

@Immutable
data class OmwTypography(
    val display: TextStyle,      // Sora Bold 36/39, -0.035em   (Welcome headline)
    val timeHero: TextStyle,     // Sora Bold 34/34, -0.03em    ("8:05")
    val titleL: TextStyle,       // Sora Bold 26/32, -0.02em    (screen titles on dark)
    val titleM: TextStyle,       // Sora Bold 24/29, -0.025em   (detail title, form title)
    val titleS: TextStyle,       // Sora SemiBold 17/22         (section headers)
    val titleXS: TextStyle,      // Sora SemiBold 19/24         (offer summary)
    val numeral: TextStyle,      // Sora SemiBold 17/22         (times, counts in cards)
    val numeralL: TextStyle,     // Sora Bold 20/24             (stats, seat stepper)
    val brand: TextStyle,        // Sora Bold 20, -0.02em       (wordmark)
    val bodyL: TextStyle,        // Inter Regular 15/22
    val body: TextStyle,         // Inter Regular 14/20
    val bodyStrong: TextStyle,   // Inter SemiBold 14/20
    val bodyStrongL: TextStyle,  // Inter SemiBold 16/22
    val label: TextStyle,        // Inter Regular 12/16
    val labelStrong: TextStyle,  // Inter SemiBold 12/16
    val labelBold: TextStyle,    // Inter Bold 12/16           (pills)
    val overline: TextStyle,     // Inter SemiBold 12/16, +0.04em, UPPERCASE text
    val fieldLabel: TextStyle,   // Inter SemiBold 11/14
    val caption: TextStyle,      // Inter Regular 11/14
    val button: TextStyle,       // Inter Bold 15/20
    val buttonS: TextStyle,      // Inter SemiBold 14/20
)

val LocalOmwTypography = staticCompositionLocalOf<OmwTypography> { error("OmwTypography not provided") }

@Composable
fun rememberOmwTypography(): OmwTypography {
    val sora = FontFamily(Font(Res.font.sora_semibold, FontWeight.SemiBold), Font(Res.font.sora_bold, FontWeight.Bold))
    val inter = FontFamily(
        Font(Res.font.inter_regular, FontWeight.Normal), Font(Res.font.inter_medium, FontWeight.Medium),
        Font(Res.font.inter_semibold, FontWeight.SemiBold), Font(Res.font.inter_bold, FontWeight.Bold),
    )
    fun s(f: FontFamily, w: FontWeight, size: Int, line: Int, track: Double = 0.0) =
        TextStyle(fontFamily = f, fontWeight = w, fontSize = size.sp, lineHeight = line.sp, letterSpacing = track.em)
    return OmwTypography(
        display = s(sora, FontWeight.Bold, 36, 39, -0.035),
        timeHero = s(sora, FontWeight.Bold, 34, 34, -0.03),
        titleL = s(sora, FontWeight.Bold, 26, 32, -0.02),
        titleM = s(sora, FontWeight.Bold, 24, 29, -0.025),
        titleS = s(sora, FontWeight.SemiBold, 17, 22),
        titleXS = s(sora, FontWeight.SemiBold, 19, 24),
        numeral = s(sora, FontWeight.SemiBold, 17, 22),
        numeralL = s(sora, FontWeight.Bold, 20, 24),
        brand = s(sora, FontWeight.Bold, 20, 24, -0.02),
        bodyL = s(inter, FontWeight.Normal, 15, 22),
        body = s(inter, FontWeight.Normal, 14, 20),
        bodyStrong = s(inter, FontWeight.SemiBold, 14, 20),
        bodyStrongL = s(inter, FontWeight.SemiBold, 16, 22),
        label = s(inter, FontWeight.Normal, 12, 16),
        labelStrong = s(inter, FontWeight.SemiBold, 12, 16),
        labelBold = s(inter, FontWeight.Bold, 12, 16),
        overline = s(inter, FontWeight.SemiBold, 12, 16, 0.04),
        fieldLabel = s(inter, FontWeight.SemiBold, 11, 14),
        caption = s(inter, FontWeight.Normal, 11, 14),
        button = s(inter, FontWeight.Bold, 15, 20),
        buttonS = s(inter, FontWeight.SemiBold, 14, 20),
    )
}
