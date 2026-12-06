package org.onmyway.project.core.designsystem.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.onmyway.project.core.designsystem.theme.OmwTheme
import org.onmyway.project.feature.chat.presentation.MessageTick
import org.onmyway.project.core.designsystem.icons.OmwIcons

@Composable
fun MessageMeta(
    time: String,
    mine: Boolean,
    tick: MessageTick,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    Row(
        modifier = modifier.padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!mine) {
            Text(text = time, style = type.caption, color = colors.textMuted)
        } else {
            val textToDisplay = when (tick) {
                MessageTick.PENDING -> "$time · Sending…"
                MessageTick.FAILED -> "$time · Not sent – tap to retry"
                MessageTick.BLOCKED -> "$time · You can't message this member"
                else -> time
            }
            Text(text = textToDisplay, style = type.caption, color = colors.textMuted)
            
            if (tick == MessageTick.PENDING) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(imageVector = OmwIcons.Clock, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(12.dp))
            } else if (tick == MessageTick.SENT) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(imageVector = OmwIcons.Check, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(12.dp))
            } else if (tick == MessageTick.READ) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(imageVector = OmwIcons.CheckDouble, contentDescription = null, tint = colors.violet, modifier = Modifier.size(12.dp))
            }
        }
    }
}
