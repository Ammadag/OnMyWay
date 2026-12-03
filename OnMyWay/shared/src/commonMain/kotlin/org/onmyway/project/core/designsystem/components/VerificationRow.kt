package org.onmyway.project.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import org.onmyway.project.core.designsystem.icons.OmwIcons
import org.onmyway.project.core.designsystem.theme.OmwShapes
import org.onmyway.project.core.designsystem.theme.OmwTheme

enum class VerificationRowStatus { Done, InReview, Todo }

@Composable
fun VerificationRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    status: VerificationRowStatus = VerificationRowStatus.Todo,
    onAdd: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    val tileBg = when (status) {
        VerificationRowStatus.Done -> colors.ink
        VerificationRowStatus.InReview -> colors.violetSoft
        VerificationRowStatus.Todo -> colors.background
    }

    val tileIconColor = when (status) {
        VerificationRowStatus.Done -> colors.lime
        VerificationRowStatus.InReview -> colors.violet
        VerificationRowStatus.Todo -> colors.text
    }

    val tileIcon = when (status) {
        VerificationRowStatus.Done -> OmwIcons.Check
        VerificationRowStatus.InReview -> OmwIcons.Clock
        VerificationRowStatus.Todo -> icon
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.background),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(OmwShapes.small)
                    .background(tileBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = tileIcon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = tileIconColor,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = type.bodyStrong, color = colors.text)
                if (!subtitle.isNullOrBlank()) {
                    Text(text = subtitle, style = type.label, color = colors.textMuted)
                }
            }

            when (status) {
                VerificationRowStatus.Done -> {
                    Text(text = "Verified", style = type.labelStrong, color = colors.textMuted)
                }
                VerificationRowStatus.InReview -> {
                    Text(text = "In review", style = type.labelStrong, color = colors.violet)
                }
                VerificationRowStatus.Todo -> {
                    if (onAdd != null) {
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(OmwShapes.pill)
                                .background(colors.ink)
                                .clickable { onAdd() }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(text = "Add", style = type.labelStrong, color = colors.onInk)
                        }
                    }
                }
            }
        }
    }
}
