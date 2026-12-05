package org.onmyway.project.core.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.onmyway.project.core.designsystem.theme.OmwTheme

data class PostRowUi(
    val postId: String,
    val initials: String,
    val isOffer: Boolean,
    val title: String,
    val subtitle: String,
)

@Composable
fun PostRowCard(
    row: PostRowUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    OmwCard(
        onClick = onClick,
        padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val avatarTone = if (row.isOffer) AvatarTone.Lime else AvatarTone.Violet
            OmwAvatar(initials = row.initials, size = 44.dp, tone = avatarTone)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = row.title, style = type.bodyStrong)
                Spacer(modifier = Modifier.height(3.dp))
                Text(text = row.subtitle, style = type.label, color = colors.textMuted)
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (row.isOffer) OfferPill() else RequestPill()
        }
    }
}
