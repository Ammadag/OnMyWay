package org.onmyway.project.feature.chat.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import org.onmyway.project.core.designsystem.components.OmwButton
import org.onmyway.project.core.designsystem.components.OmwButtonStyle
import org.onmyway.project.core.designsystem.theme.OmwTheme
import org.onmyway.project.domain.model.ReportReason

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportBlockSheet(
    onDismiss: () -> Unit,
    onReport: (ReportReason, String?) -> Unit,
    onBlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedReason by remember { mutableStateOf(ReportReason.HARASSMENT) }
    var details by remember { mutableStateOf("") }
    var showBlockConfirm by remember { mutableStateOf(false) }

    val reasons = listOf(
        ReportReason.UNSAFE_DRIVING to "Unsafe driving",
        ReportReason.HARASSMENT to "Harassment or inappropriate behavior",
        ReportReason.NO_SHOW to "No show",
        ReportReason.FAKE_PROFILE to "Fake profile",
        ReportReason.PAYMENT_PRESSURE to "Payment or money pressure",
        ReportReason.OTHER to "Other issue",
    )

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
            Text(text = "Report or Block Member", style = type.titleL, color = colors.text)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Help keep our commute community safe and respectful.",
                style = type.body,
                color = colors.textMuted,
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(text = "Reason for report", style = type.labelStrong, color = colors.text)
            Spacer(modifier = Modifier.height(8.dp))

            reasons.forEach { (reason, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { selectedReason = reason }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = selectedReason == reason,
                        onClick = { selectedReason = reason },
                        colors = RadioButtonDefaults.colors(selectedColor = colors.ink),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = label, style = type.body, color = colors.text)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(text = "Additional details (optional)", style = type.labelStrong, color = colors.text)
            Spacer(modifier = Modifier.height(6.dp))

            OutlinedTextField(
                value = details,
                onValueChange = { if (it.length <= 1000) details = it },
                modifier = Modifier.fillMaxWidth().height(100.dp),
                placeholder = { Text("Provide details to help our team review...", style = type.body, color = colors.textMuted) },
                textStyle = type.body.copy(color = colors.text),
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OmwButton(
                    text = "Submit Report",
                    onClick = { onReport(selectedReason, details) },
                    modifier = Modifier.weight(1f),
                )
                OmwButton(
                    text = "Block",
                    onClick = { showBlockConfirm = true },
                    style = OmwButtonStyle.Secondary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (showBlockConfirm) {
        AlertDialog(
            onDismissRequest = { showBlockConfirm = false },
            title = { Text(text = "Block Member?", style = type.titleS, color = colors.text) },
            text = {
                Text(
                    text = "Are you sure you want to block this member? You will no longer see their posts or messages.",
                    style = type.body,
                    color = colors.textMuted,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBlockConfirm = false
                        onBlock()
                    }
                ) {
                    Text(text = "Block", color = colors.text)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockConfirm = false }) {
                    Text(text = "Cancel", color = colors.text)
                }
            },
            containerColor = colors.surface,
        )
    }
}
