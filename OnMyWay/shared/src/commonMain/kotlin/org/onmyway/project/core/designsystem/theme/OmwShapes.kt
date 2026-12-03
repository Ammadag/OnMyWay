package org.onmyway.project.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

object OmwShapes {
    val pill = RoundedCornerShape(percent = 50)
    val cardL = RoundedCornerShape(24.dp)       // big cards, request cards
    val card = RoundedCornerShape(20.dp)        // list rows, form cards
    val cardS = RoundedCornerShape(18.dp)       // stat tiles, large buttons (56dp tall)
    val button = RoundedCornerShape(16.dp)      // 48dp buttons, week day tiles
    val small = RoundedCornerShape(12.dp)       // icon tiles, stepper buttons
    val darkHeader = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
    val sheetTop = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val bubbleTheirs = RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)  // TL, TR, BR, BL
    val bubbleMine = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp)
}
