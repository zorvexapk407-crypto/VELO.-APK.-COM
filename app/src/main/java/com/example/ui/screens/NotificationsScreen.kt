package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppNotification
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassFollowChip
import com.example.ui.components.VeloGlassCard
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.LocalVeloColors

private enum class NotifTab(val label: String) {
    ALL("All"),
    LIKES("Likes"),
    COMMENTS("Comments"),
    MENTIONS("Mentions"),
    FOLLOWERS("Followers")
}

@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    followedIds: Set<String>,
    onBack: () -> Unit,
    onMarkAllRead: () -> Unit,
    onFollowBack: (String, String) -> Unit,
    onOpenAuthor: (String) -> Unit,
    onOpenPost: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedTab by remember { mutableStateOf(NotifTab.ALL) }

    val filtered = remember(notifications, selectedTab) {
        when (selectedTab) {
            NotifTab.ALL -> notifications
            NotifTab.LIKES -> notifications.filter { it.type == "like" }
            NotifTab.COMMENTS -> notifications.filter { it.type == "comment" || it.type == "reply" }
            NotifTab.MENTIONS -> notifications.filter { it.type == "mention" || it.type == "duet" }
            NotifTab.FOLLOWERS -> notifications.filter { it.type == "follow" }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("notifications_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text("Activity", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                }
                TextButton(onClick = onMarkAllRead, modifier = Modifier.testTag("mark_all_read_button")) {
                    Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Read all", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(NotifTab.entries) { tab ->
                    val active = selectedTab == tab
                    Surface(
                        onClick = { selectedTab = tab },
                        shape = RoundedCornerShape(99.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else LocalVeloColors.current.glassBorder),
                        modifier = Modifier.height(44.dp).testTag("notif_tab_${tab.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                            Text(tab.label, style = MaterialTheme.typography.labelLarge, color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Notifications,
                    title = "All caught up",
                    subtitle = "Likes, replies, mentions, Duets, and new followers will appear here in real time."
                )
            }
        } else {
            items(filtered, key = { it.id }) { notif ->
                val (icon, tint) = when (notif.type) {
                    "like" -> Icons.Filled.Favorite to LocalVeloColors.current.rose
                    "comment", "reply" -> Icons.Filled.ChatBubble to MaterialTheme.colorScheme.primary
                    "mention" -> Icons.Filled.AlternateEmail to LocalVeloColors.current.cyan
                    "follow" -> Icons.Filled.PersonAdd to LocalVeloColors.current.emerald
                    "duet" -> Icons.Filled.People to LocalVeloColors.current.violet
                    else -> Icons.Filled.Repeat to MaterialTheme.colorScheme.primary
                }
                VeloGlassCard(
                    borderColor = if (!notif.read) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else LocalVeloColors.current.glassBorder,
                    modifier = Modifier.fillMaxWidth().clickable {
                        if (notif.postId.isNotBlank()) onOpenPost(notif.postId)
                        else onOpenAuthor(notif.actorId)
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(tint.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("@${notif.actorUsername}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(formatRelativeTime(notif.createdAt), style = MaterialTheme.typography.labelSmall, color = LocalVeloColors.current.textTertiary)
                                if (!notif.read) {
                                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                                }
                            }
                            Text(notif.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (notif.type == "follow") {
                            GlassFollowChip(
                                isFollowing = followedIds.contains(notif.actorId),
                                onClick = { onFollowBack(notif.actorId, notif.actorUsername) }
                            )
                        }
                    }
                }
            }
        }
    }
}
