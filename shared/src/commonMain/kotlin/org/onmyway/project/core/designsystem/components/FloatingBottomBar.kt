package org.onmyway.project.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.onmyway.project.core.designsystem.icons.OmwIcons
import org.onmyway.project.core.designsystem.theme.OmwTheme

enum class TopLevelTab(val label: String, val icon: ImageVector) {
    Today("Today", OmwIcons.Home),
    Rides("Rides", OmwIcons.Car),
    Chats("Chats", OmwIcons.Chats),
    You("You", OmwIcons.Person),
}

@Composable
fun FloatingBottomBar(
    selected: TopLevelTab,
    onSelect: (TopLevelTab) -> Unit,
    modifier: Modifier = Modifier,
    unreadChatsCount: Int = 0,
) {
    val colors = OmwTheme.colors
    val type = OmwTheme.type

    Box(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 14.dp)
            .fillMaxWidth()
            .height(64.dp)
            .shadow(
                elevation = 24.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = colors.ink.copy(alpha = 0.10f),
                spotColor = colors.ink.copy(alpha = 0.10f),
            )
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surface)
            .padding(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TopLevelTab.entries.forEach { tab ->
                val isSelected = tab == selected

                if (isSelected) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.ink)
                            .clickable { onSelect(tab) }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = colors.lime,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tab.label,
                            style = type.labelStrong,
                            color = colors.onInk,
                        )
                        
                        if (tab == TopLevelTab.Chats && unreadChatsCount > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(colors.lime),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (unreadChatsCount > 9) "9+" else unreadChatsCount.toString(),
                                    style = type.labelStrong.copy(fontSize = 10.sp),
                                    color = colors.ink
                                )
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelect(tab) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                modifier = Modifier.size(22.dp).padding(1.dp),
                                tint = colors.textMuted,
                            )
                            if (tab == TopLevelTab.Chats && unreadChatsCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.ink),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (unreadChatsCount > 9) "9+" else unreadChatsCount.toString(),
                                        style = type.labelStrong.copy(fontSize = 9.sp),
                                        color = colors.lime
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
