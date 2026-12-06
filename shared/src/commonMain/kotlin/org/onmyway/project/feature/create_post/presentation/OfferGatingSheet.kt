package org.onmyway.project.feature.create_post.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import org.onmyway.project.core.designsystem.components.OmwButton
import org.onmyway.project.core.designsystem.components.OmwButtonStyle
import org.onmyway.project.core.designsystem.icons.OmwIcons
import org.onmyway.project.core.designsystem.theme.OmwTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfferGatingSheet(
    state: CreatePostUiState,
    onDismiss: () -> Unit,
    onGoToVerification: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val allSubmittedOrApproved = (state.cnicVerified || state.cnicInReview) &&
        (state.licenceVerified || state.licenceInReview) &&
        (state.carVerified || state.carInReview) &&
        !state.canOffer

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text(text = "Before you offer rides", style = type.titleL, color = colors.text)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "For riders' safety we verify every car owner.",
                style = type.body,
                color = colors.textMuted,
            )

            Spacer(modifier = Modifier.height(16.dp))

            GatingItem("CNIC", state.cnicVerified, state.cnicInReview)
            Spacer(modifier = Modifier.height(8.dp))
            GatingItem("Driving licence", state.licenceVerified, state.licenceInReview)
            Spacer(modifier = Modifier.height(8.dp))
            GatingItem("Car", state.carVerified, state.carInReview)

            Spacer(modifier = Modifier.height(20.dp))

            if (allSubmittedOrApproved) {
                Text(
                    text = "Under review — usually within a day. You can post ride requests meanwhile.",
                    style = type.body,
                    color = colors.textMuted,
                )
                Spacer(modifier = Modifier.height(16.dp))
                OmwButton(
                    text = "OK",
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OmwButton(
                        text = "Go to verification",
                        onClick = onGoToVerification,
                        modifier = Modifier.weight(1f),
                    )
                    OmwButton(
                        text = "Not now",
                        style = OmwButtonStyle.Secondary,
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun GatingItem(title: String, verified: Boolean, inReview: Boolean) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    val icon = if (verified) OmwIcons.Check else if (inReview) OmwIcons.Clock else OmwIcons.Close
    val bg = if (verified) colors.ink else if (inReview) colors.violetSoft else colors.background
    val iconTint = if (verified) colors.lime else if (inReview) colors.violet else colors.textMuted
    val statusText = if (verified) "Verified" else if (inReview) "Under review" else "Todo"

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(bg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = title, style = type.bodyStrong, color = colors.text, modifier = Modifier.weight(1f))
        Text(text = statusText, style = type.label, color = colors.textMuted)
    }
}
