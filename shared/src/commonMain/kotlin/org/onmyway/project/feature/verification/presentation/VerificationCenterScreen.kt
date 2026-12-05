package org.onmyway.project.feature.verification.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.onmyway.project.core.designsystem.components.DarkHeader
import org.onmyway.project.core.designsystem.components.IconCircleButton
import org.onmyway.project.core.designsystem.components.OmwCard
import org.onmyway.project.core.designsystem.components.PrivacyNote
import org.onmyway.project.core.designsystem.icons.OmwIcons
import org.onmyway.project.core.designsystem.theme.OmwTheme

@Composable
fun VerificationCenterScreen(
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        DarkHeader {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconCircleButton(
                    icon = OmwIcons.Back,
                    contentDescription = "Back",
                    onClick = onBack,
                    onDark = true,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "Verification", style = type.titleM, color = colors.onInk)
        }

        Spacer(modifier = Modifier.height(20.dp))

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            OmwCard {
                PrivacyNote(text = "Document upload is coming soon.")
            }
        }
    }
}
