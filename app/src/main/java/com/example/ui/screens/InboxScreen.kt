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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Conversation
import com.example.data.DmPrivacy
import com.example.data.InboxPrefs
import com.example.data.UserProfile
import com.example.data.UserSettings
import com.example.ui.components.AnimatedProfileName
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VeloAvatar
import com.example.ui.components.VeloGlassCard
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.LocalVeloColors

private enum class InboxFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    PINNED("Pinned")
}

@Composable
fun InboxScreen(
    currentUserId: String,
    settings: UserSettings,
    inboxPrefs: InboxPrefs,
    conversations: List<Conversation>,
    allProfiles: List<UserProfile>,
    followedIds: Set<String>,
    blockedIds: Set<String>,
    onBack: () -> Unit,
    onOpenChat: (UserProfile) -> Unit,
    onOpenInboxSettings: () -> Unit,
    onTogglePinConversation: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    BackHandler(onBack = onBack)
    var query by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(InboxFilter.ALL) }

    val availableUsers = remember(allProfiles, currentUserId, blockedIds, followedIds, settings.dmPrivacy, query) {
        allProfiles
            .filter { it.userId != currentUserId && !blockedIds.contains(it.userId) }
            .filter {
                if (query.isBlank()) true
                else it.username.contains(query, ignoreCase = true) ||
                    it.displayName.contains(query, ignoreCase = true)
            }
            .take(20)
    }

    val unreadCount = remember(conversations, currentUserId) {
        conversations.count { currentUserId in it.unreadBy }
    }
    val pinnedCount = remember(conversations, inboxPrefs.pinnedConversationIds) {
        conversations.count { it.id in inboxPrefs.pinnedConversationIds }
    }

    val filteredConversations = remember(conversations, query, currentUserId, activeFilter, inboxPrefs.pinnedConversationIds) {
        conversations
            .filter { conv ->
                when (activeFilter) {
                    InboxFilter.ALL -> true
                    InboxFilter.UNREAD -> currentUserId in conv.unreadBy
                    InboxFilter.PINNED -> conv.id in inboxPrefs.pinnedConversationIds
                }
            }
            .filter { conv ->
                if (query.isBlank()) true
                else conv.otherUsername(currentUserId).contains(query, ignoreCase = true) ||
                    conv.otherName(currentUserId).contains(query, ignoreCase = true) ||
                    conv.lastMessageText.contains(query, ignoreCase = true)
            }
            .sortedByDescending { it.id in inboxPrefs.pinnedConversationIds }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("inbox_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text(
                            text = "Messages",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Velo Inbox • ${settings.dmPrivacy.label} • ${inboxPrefs.wallpaperPreset.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenInboxSettings,
                        modifier = Modifier.testTag("inbox_wallpaper_button")
                    ) {
                        Icon(
                            Icons.Filled.Wallpaper,
                            contentDescription = "Chat Wallpaper",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onOpenInboxSettings,
                        modifier = Modifier.testTag("inbox_settings_button")
                    ) {
                        Icon(
                            Icons.Filled.Tune,
                            contentDescription = "Inbox Settings Menu",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        // Quick Wallpaper & Theme Banner
        item {
            Surface(
                onClick = onOpenInboxSettings,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, LocalVeloColors.current.glassBorderStrong),
                modifier = Modifier.fillMaxWidth().testTag("inbox_theme_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(inboxPrefs.bubbleTheme.color.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Wallpaper,
                            contentDescription = null,
                            tint = inboxPrefs.bubbleTheme.color,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Chat Wallpaper & Inbox Menu",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Upload wallpaper, Velo watermark, bubble colors & privacy",
                            style = MaterialTheme.typography.labelSmall,
                            color = LocalVeloColors.current.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "Customize",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (settings.dmPrivacy == DmPrivacy.NOBODY) {
            item {
                VeloGlassCard(borderColor = LocalVeloColors.current.amber.copy(alpha = 0.55f)) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = LocalVeloColors.current.amber)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Direct Messages are turned off", style = MaterialTheme.typography.titleSmall)
                            Text("Update Privacy settings to receive or start chats.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Surface(
                            onClick = onOpenSettings,
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text("Settings", style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search users or conversations...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = LocalVeloColors.current.glassBorder
                ),
                modifier = Modifier.fillMaxWidth().testTag("inbox_search_input")
            )
        }

        // Filter Chips: All / Unread / Pinned
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InboxFilter.entries.forEach { tab ->
                    val active = activeFilter == tab
                    val count = when (tab) {
                        InboxFilter.ALL -> conversations.size
                        InboxFilter.UNREAD -> unreadCount
                        InboxFilter.PINNED -> pinnedCount
                    }
                    Surface(
                        onClick = { activeFilter = tab },
                        shape = RoundedCornerShape(99.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else LocalVeloColors.current.glassBorder),
                        modifier = Modifier.height(40.dp).testTag("inbox_filter_${tab.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (count > 0) "${tab.label} ($count)" else tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Start a new chat row
        if (availableUsers.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (query.isBlank()) "START A CHAT" else "PEOPLE",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(availableUsers.distinctBy { it.userId }, key = { it.userId }) { user ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .clickable { onOpenChat(user) }
                                    .testTag("inbox_user_${user.userId}")
                            ) {
                                Box(modifier = Modifier.size(56.dp)) {
                                    VeloAvatar(user.avatarKey, user.displayName, size = 56.dp, ringAccent = user.isVerifiedActive)
                                    if (settings.showActivityStatus && user.onlineStatus) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(LocalVeloColors.current.emerald)
                                                .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
                                        )
                                    }
                                }
                                Text(
                                    text = user.username.take(10),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        if (filteredConversations.isEmpty()) {
            item {
                Spacer(Modifier.height(12.dp))
                EmptyStateCard(
                    icon = Icons.Filled.ChatBubble,
                    title = when (activeFilter) {
                        InboxFilter.UNREAD -> "All caught up"
                        InboxFilter.PINNED -> "No pinned chats"
                        InboxFilter.ALL -> "No conversations yet"
                    },
                    subtitle = when (activeFilter) {
                        InboxFilter.PINNED -> "Tap the pin icon on any chat to keep it at the top."
                        else -> "Tap any creator above or reply to a Story to start a real-time chat."
                    }
                )
            }
        } else {
            items(filteredConversations, key = { it.id }) { conv ->
                val otherId = conv.otherUserId(currentUserId)
                val otherProfile = allProfiles.firstOrNull { it.userId == otherId }
                    ?: UserProfile(
                        userId = otherId,
                        username = conv.otherUsername(currentUserId),
                        displayName = conv.otherName(currentUserId),
                        avatarKey = conv.otherAvatar(currentUserId)
                    )
                val unread = currentUserId in conv.unreadBy
                val isPinned = conv.id in inboxPrefs.pinnedConversationIds
                val isMuted = conv.id in inboxPrefs.mutedConversationIds
                VeloGlassCard(
                    borderColor = when {
                        unread -> inboxPrefs.bubbleTheme.color.copy(alpha = 0.7f)
                        isPinned -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        else -> LocalVeloColors.current.glassBorder
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenChat(otherProfile) }
                        .testTag("inbox_conv_${conv.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(modifier = Modifier.size(50.dp)) {
                            VeloAvatar(otherProfile.avatarKey, otherProfile.displayName, size = 50.dp, ringAccent = unread || otherProfile.isVerifiedActive)
                            if (settings.showActivityStatus && otherProfile.onlineStatus) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(13.dp)
                                        .clip(CircleShape)
                                        .background(LocalVeloColors.current.emerald)
                                        .border(2.dp, MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    AnimatedProfileName(
                                        profile = otherProfile,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (unread) FontWeight.Bold else FontWeight.Medium,
                                        badgeSize = 14.dp
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isMuted) {
                                        Icon(
                                            Icons.Filled.NotificationsOff,
                                            contentDescription = "Muted",
                                            tint = LocalVeloColors.current.textTertiary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = formatRelativeTime(conv.updatedAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LocalVeloColors.current.textTertiary
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = conv.lastMessageText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (unread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (unread) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(inboxPrefs.bubbleTheme.color)
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { onTogglePinConversation(conv.id) },
                            modifier = Modifier.testTag("inbox_pin_${conv.id}")
                        ) {
                            Icon(
                                Icons.Filled.PushPin,
                                contentDescription = if (isPinned) "Unpin conversation" else "Pin conversation",
                                tint = if (isPinned) MaterialTheme.colorScheme.primary else LocalVeloColors.current.textTertiary.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
