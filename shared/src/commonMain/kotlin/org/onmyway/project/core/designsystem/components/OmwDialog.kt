package org.onmyway.project.core.designsystem.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import org.onmyway.project.core.designsystem.icons.OmwIcons
import org.onmyway.project.core.designsystem.theme.OmwShapes
import org.onmyway.project.core.designsystem.theme.OmwTheme

enum class DialogTone { Success, Error, Confirm }

/**
 * App-wide alert: success confirmations, errors and "are you sure?" questions.
 * [dismissText] adds a second (cancel) button.
 */
@Composable
fun OmwDialog(
    tone: DialogTone,
    title: String,
    message: String?,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissText: String? = null,
    busy: Boolean = false,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type
    val (badgeBg, badgeFg, icon) = when (tone) {
        DialogTone.Success -> Triple(colors.lime, colors.onLime, OmwIcons.Check)
        DialogTone.Error -> Triple(colors.coralSoft, colors.danger, OmwIcons.Info)
        DialogTone.Confirm -> Triple(colors.violetSoft, colors.violet, OmwIcons.Shield)
    }

    Dialog(onDismissRequest = { if (!busy) onDismiss() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(OmwShapes.cardL)
                .background(colors.surface)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(56.dp).clip(CircleShape).background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = badgeFg, modifier = Modifier.size(28.dp))
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = title, style = type.titleS, color = colors.text, textAlign = TextAlign.Center)
            if (!message.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = message, style = type.body, color = colors.textMuted, textAlign = TextAlign.Center)
            }
            Spacer(modifier = Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (dismissText != null) {
                    OmwButton(
                        text = dismissText,
                        style = OmwButtonStyle.Secondary,
                        onClick = onDismiss,
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                    )
                }
                OmwButton(
                    text = if (busy) "Please wait…" else confirmText,
                    style = if (tone == DialogTone.Success) OmwButtonStyle.Accent else OmwButtonStyle.Primary,
                    onClick = onConfirm,
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
