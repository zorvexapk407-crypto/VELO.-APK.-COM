package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.ChatBubbleTheme
import com.example.data.ChatFontSize
import com.example.data.ChatWallpaperPreset
import com.example.data.DmPrivacy
import com.example.data.InboxPrefs
import com.example.data.UserProfile
import com.example.data.UserSettings
import com.example.ui.components.persistPickedImageOptimized
import com.example.ui.components.persistPickedMediaLocally
import com.example.ui.theme.LocalVeloColors

/**
 * Shared branded Velo chat wallpaper backdrop used in both ChatScreen and InboxSettingsSheet preview.
 */
@Composable
fun VeloChatWallpaperBackground(
    prefs: InboxPrefs,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        if (prefs.wallpaperPreset == ChatWallpaperPreset.CUSTOM && prefs.customWallpaperUri.isNotBlank()) {
            AsyncImage(
                model = Uri.parse(prefs.customWallpaperUri),
                contentDescription = "Chat wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val preset = if (prefs.wallpaperPreset == ChatWallpaperPreset.CUSTOM) {
                ChatWallpaperPreset.VELO_MIDNIGHT
            } else {
                prefs.wallpaperPreset
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(preset.gradientStartHex),
                                Color(preset.gradientMidHex),
                                Color(preset.gradientEndHex)
                            )
                        )
                    )
            )
            // Subtle accent aura orbs
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(preset.accentHex).copy(alpha = 0.22f), Color.Transparent),
                            radius = 650f
                        )
                    )
            )
        }

        // Adjustable dim layer for readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = prefs.wallpaperDim.coerceIn(0.05f, 0.85f)))
        )

        // Branded Velo app name watermark
        if (prefs.showVeloWatermark) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .alpha(0.11f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "VELO",
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 12.sp,
                    color = Color.White
                )
                Text(
                    text = "MESSAGES",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 6.sp,
                    color = Color.White
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxSettingsSheet(
    prefs: InboxPrefs,
    settings: UserSettings,
    blockedCount: Int,
    activeConversationId: String? = null,
    activeRecipient: UserProfile? = null,
    onDismiss: () -> Unit,
    onUpdatePrefs: ((InboxPrefs) -> InboxPrefs) -> Unit,
    onResetWallpaper: () -> Unit,
    onWhoCanDmChange: (DmPrivacy) -> Unit,
    onToggleSetting: (field: String, value: Boolean, label: String) -> Unit,
    onTogglePinConversation: ((String) -> Unit)? = null,
    onToggleMuteConversation: ((String) -> Unit)? = null,
    onTriggerInChatSearch: (() -> Unit)? = null,
    onOpenProfile: ((String) -> Unit)? = null,
    onBlockUser: ((UserProfile) -> Unit)? = null,
    onReportUser: ((UserProfile) -> Unit)? = null,
    onOpenAppSettings: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val saved = persistPickedImageOptimized(context, uri, maxDimension = 1600, jpegQuality = 88)
                ?: persistPickedMediaLocally(context, uri)
            onUpdatePrefs {
                it.copy(
                    wallpaperPreset = ChatWallpaperPreset.CUSTOM,
                    customWallpaperUri = saved
                )
            }
            onToast("Chat wallpaper uploaded & applied!")
        }
    }

    val isPinned = activeConversationId != null && activeConversationId in prefs.pinnedConversationIds
    val isMuted = activeConversationId != null && activeConversationId in prefs.mutedConversationIds

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Wallpaper, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = if (activeRecipient != null) "Chat Menu & Settings" else "Inbox Settings",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Velo Messages • Wallpaper, Theme & Privacy",
                            style = MaterialTheme.typography.labelSmall,
                            color = LocalVeloColors.current.textTertiary
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("inbox_settings_close")) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Inbox Settings")
                }
            }

            // Per-chat quick actions when opened from ChatScreen
            if (activeRecipient != null && activeConversationId != null) {
                SectionCard(title = "THIS CONVERSATION • @${activeRecipient.username}") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickActionPill(
                            icon = Icons.Filled.PushPin,
                            label = if (isPinned) "Unpin" else "Pin",
                            active = isPinned,
                            onClick = {
                                onTogglePinConversation?.invoke(activeConversationId)
                                onToast(if (isPinned) "Conversation unpinned" else "Conversation pinned to top")
                            },
                            modifier = Modifier.weight(1f).testTag("chat_menu_pin")
                        )
                        QuickActionPill(
                            icon = if (isMuted) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                            label = if (isMuted) "Unmute" else "Mute",
                            active = isMuted,
                            onClick = {
                                onToggleMuteConversation?.invoke(activeConversationId)
                                onToast(if (isMuted) "Chat unmuted" else "Chat muted")
                            },
                            modifier = Modifier.weight(1f).testTag("chat_menu_mute")
                        )
                        QuickActionPill(
                            icon = Icons.Filled.Search,
                            label = "Search",
                            active = false,
                            onClick = {
                                onDismiss()
                                onTriggerInChatSearch?.invoke()
                            },
                            modifier = Modifier.weight(1f).testTag("chat_menu_search")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickActionPill(
                            icon = Icons.Filled.Person,
                            label = "Profile",
                            active = false,
                            onClick = {
                                onDismiss()
                                onOpenProfile?.invoke(activeRecipient.userId)
                            },
                            modifier = Modifier.weight(1f).testTag("chat_menu_profile")
                        )
                        QuickActionPill(
                            icon = Icons.Filled.Block,
                            label = "Block",
                            active = false,
                            tintOverride = LocalVeloColors.current.amber,
                            onClick = {
                                onBlockUser?.invoke(activeRecipient)
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f).testTag("chat_menu_block")
                        )
                        QuickActionPill(
                            icon = Icons.Filled.Flag,
                            label = "Report",
                            active = false,
                            tintOverride = LocalVeloColors.current.rose,
                            onClick = {
                                onReportUser?.invoke(activeRecipient)
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f).testTag("chat_menu_report")
                        )
                    }
                }
            }

            // Live Wallpaper Preview
            SectionCard(title = "CHAT WALLPAPER & VELO BRANDING") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, LocalVeloColors.current.glassBorderStrong, RoundedCornerShape(16.dp))
                ) {
                    VeloChatWallpaperBackground(
                        prefs = prefs,
                        modifier = Modifier.fillMaxSize()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp, 14.dp, 14.dp, 4.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f)
                        ) {
                            Text(
                                text = "Salam! Love this Velo theme ✨",
                                fontSize = prefs.fontSize.bodySp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp, 14.dp, 4.dp, 14.dp),
                                color = prefs.bubbleTheme.color
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "Custom wallpaper live!",
                                        fontSize = prefs.fontSize.bodySp,
                                        color = Color.White
                                    )
                                    if (prefs.readReceipts) {
                                        Icon(
                                            Icons.Filled.DoneAll,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.85f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Upload & Reset Wallpaper buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = {
                            wallpaperPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("inbox_upload_wallpaper")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Upload Wallpaper", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            onResetWallpaper()
                            onToast("Reset to Velo Midnight wallpaper")
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, LocalVeloColors.current.glassBorderStrong),
                        modifier = Modifier.height(48.dp).testTag("inbox_reset_wallpaper")
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = "Reset wallpaper", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset")
                    }
                }

                // Built-in branded presets
                Text("Built-in Wallpapers", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ChatWallpaperPreset.builtInPresets, key = { it.wireValue }) { preset ->
                        val selected = prefs.wallpaperPreset == preset
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clickable {
                                    onUpdatePrefs { it.copy(wallpaperPreset = preset) }
                                    onToast("Wallpaper: ${preset.label}")
                                }
                                .testTag("wallpaper_preset_${preset.wireValue}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 68.dp, height = 50.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color(preset.gradientStartHex),
                                                Color(preset.gradientMidHex),
                                                Color(preset.accentHex).copy(alpha = 0.7f)
                                            )
                                        )
                                    )
                                    .border(
                                        if (selected) 2.5.dp else 1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else LocalVeloColors.current.glassBorder,
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                } else if (preset == ChatWallpaperPreset.VELO_MIDNIGHT) {
                                    Text("VELO", fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp, color = Color.White.copy(alpha = 0.7f))
                                }
                            }
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Dim Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Wallpaper Darkness", style = MaterialTheme.typography.bodyMedium)
                    Text("${(prefs.wallpaperDim * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = prefs.wallpaperDim,
                    onValueChange = { dim -> onUpdatePrefs { it.copy(wallpaperDim = dim) } },
                    valueRange = 0.05f..0.85f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("inbox_wallpaper_dim_slider")
                )

                ToggleRow(
                    title = "Show \"VELO\" App Name Watermark",
                    subtitle = "Subtle Velo branding across chat background",
                    checked = prefs.showVeloWatermark,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(showVeloWatermark = checked) } },
                    testTag = "inbox_toggle_watermark"
                )
            }

            // Bubble Theme & Font Size
            SectionCard(title = "BUBBLE COLOR & TEXT SIZE") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(ChatBubbleTheme.entries, key = { it.wireValue }) { theme ->
                        val selected = prefs.bubbleTheme == theme
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clickable {
                                    onUpdatePrefs { it.copy(bubbleTheme = theme) }
                                    onToast("Bubble color: ${theme.label}")
                                }
                                .testTag("bubble_theme_${theme.wireValue}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(theme.color)
                                    .border(
                                        if (selected) 3.dp else 1.dp,
                                        if (selected) Color.White else Color.Transparent,
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                            Text(
                                text = theme.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChatFontSize.entries.forEach { sizeOpt ->
                        val selected = prefs.fontSize == sizeOpt
                        Surface(
                            onClick = { onUpdatePrefs { it.copy(fontSize = sizeOpt) } },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else LocalVeloColors.current.glassBorder),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("chat_font_${sizeOpt.wireValue}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = sizeOpt.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Privacy & Controls
            SectionCard(title = "PRIVACY & SAFETY") {
                Text("Who can message you", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DmPrivacy.entries.forEach { opt ->
                        val selected = settings.dmPrivacy == opt
                        Surface(
                            onClick = { onWhoCanDmChange(opt) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else LocalVeloColors.current.glassBorder),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("inbox_dm_privacy_${opt.wireValue}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = opt.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = LocalVeloColors.current.glassBorder)
                ToggleRow(
                    title = "Active / Online Status",
                    subtitle = "Show green dot when online in Inbox",
                    checked = settings.showActivityStatus,
                    onCheckedChange = { onToggleSetting("showActivityStatus", it, "Active Status") },
                    testTag = "inbox_toggle_activity"
                )
                ToggleRow(
                    title = "Read Receipts",
                    subtitle = "Show double-check seen indicator on messages",
                    checked = prefs.readReceipts,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(readReceipts = checked) } },
                    testTag = "inbox_toggle_receipts"
                )
                ToggleRow(
                    title = "Typing Indicator",
                    subtitle = "Show when composing a reply",
                    checked = prefs.typingIndicator,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(typingIndicator = checked) } },
                    testTag = "inbox_toggle_typing"
                )
            }

            // Notifications & Media
            SectionCard(title = "NOTIFICATIONS & MEDIA") {
                ToggleRow(
                    title = "Direct Message Alerts",
                    subtitle = "Notify on new incoming messages",
                    checked = settings.notifyDms,
                    onCheckedChange = { onToggleSetting("notifyDms", it, "DM Notifications") },
                    testTag = "inbox_toggle_notify_dm"
                )
                ToggleRow(
                    title = "Story Reply Alerts",
                    subtitle = "Notify when someone replies to your story",
                    checked = settings.notifyStoryReplies,
                    onCheckedChange = { onToggleSetting("notifyStoryReplies", it, "Story Reply Alerts") },
                    testTag = "inbox_toggle_story_replies"
                )
                ToggleRow(
                    title = "Mute Chat Notification Sound",
                    subtitle = "Keep alerts silent inside Velo Messages",
                    checked = prefs.muteNotificationSound,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(muteNotificationSound = checked) } },
                    testTag = "inbox_toggle_mute_sound"
                )
                ToggleRow(
                    title = "Auto-Download Chat Media",
                    subtitle = "Automatically cache photos shared in chats",
                    checked = prefs.autoDownloadMedia,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(autoDownloadMedia = checked) } },
                    testTag = "inbox_toggle_auto_dl"
                )
                ToggleRow(
                    title = "Enter Key Sends Message",
                    subtitle = "Send directly from keyboard action button",
                    checked = prefs.enterToSend,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(enterToSend = checked) } },
                    testTag = "inbox_toggle_enter_send"
                )
            }

            // Full App Settings Shortcut
            Surface(
                onClick = {
                    onDismiss()
                    onOpenAppSettings()
                },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, LocalVeloColors.current.glassBorderStrong),
                modifier = Modifier.fillMaxWidth().testTag("inbox_open_full_settings")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Full App Settings & Blocked List", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("$blockedCount blocked user(s) • Backup, Security, Themes & API", style = MaterialTheme.typography.labelSmall, color = LocalVeloColors.current.textTertiary)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.55f))
            .border(1.dp, LocalVeloColors.current.glassBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        content()
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = LocalVeloColors.current.textTertiary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tintOverride: Color? = null
) {
    val contentColor = when {
        tintOverride != null -> tintOverride
        active -> Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else LocalVeloColors.current.glassBorder),
        modifier = modifier.height(52.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = contentColor, fontWeight = FontWeight.SemiBold)
        }
    }
}
