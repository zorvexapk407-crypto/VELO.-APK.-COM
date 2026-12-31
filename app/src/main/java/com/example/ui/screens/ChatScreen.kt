package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatMessage
import com.example.data.InboxPrefs
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.AnimatedProfileName
import com.example.ui.components.VeloAvatar
import com.example.ui.components.VeloMediaImage
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.persistPickedImageOptimized
import com.example.ui.components.persistPickedMediaLocally
import com.example.ui.theme.LocalVeloColors

private val ChatQuickEmojis = listOf("❤️", "😂", "🔥", "😮", "👏", "💯", "✨", "🙌", "😍", "⚡")

@Composable
fun ChatScreen(
    recipient: UserProfile,
    currentUserId: String,
    conversationId: String,
    showActivityStatus: Boolean,
    inboxPrefs: InboxPrefs,
    messagesState: UiState<List<ChatMessage>>,
    externalSearchTrigger: Int = 0,
    onBack: () -> Unit,
    onSendMessage: (text: String, mediaKey: String, mediaType: String) -> Unit,
    onDeleteMessage: (conversationId: String, messageId: String) -> Unit,
    onOpenAuthor: (String) -> Unit,
    onOpenChatSettings: () -> Unit,
    onToast: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    var showEmojiBar by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedMessageId by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(externalSearchTrigger) {
        if (externalSearchTrigger > 0) showSearchBar = true
    }

    val allMessages = (messagesState as? UiState.Success)?.data ?: emptyList()
    val messages = remember(allMessages, searchQuery) {
        if (searchQuery.isBlank()) allMessages
        else allMessages.filter { it.text.contains(searchQuery, ignoreCase = true) }
    }

    val isPinned = conversationId in inboxPrefs.pinnedConversationIds
    val isMuted = conversationId in inboxPrefs.mutedConversationIds
    val bubbleColor = inboxPrefs.bubbleTheme.color

    LaunchedEffect(messages.size, searchQuery) {
        if (messages.isNotEmpty() && searchQuery.isBlank()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
            val isVideo = mime.startsWith("video/")
            val type = if (isVideo) "video" else "photo"
            val persisted = if (isVideo) {
                persistPickedMediaLocally(context, uri)
            } else {
                persistPickedImageOptimized(context, uri, maxDimension = 1440, jpegQuality = 88)
                    ?: persistPickedMediaLocally(context, uri)
            }
            onSendMessage(draft.trim(), persisted, type)
            draft = ""
        }
    }

    val performSend: () -> Unit = {
        val text = draft.trim()
        if (text.isNotEmpty()) {
            onSendMessage(text, "", "text")
            draft = ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.dp, LocalVeloColors.current.glassBorder)
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Inbox")
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .clickable { onOpenAuthor(recipient.userId) }
            ) {
                Box(modifier = Modifier.size(40.dp)) {
                    VeloAvatar(recipient.avatarKey, recipient.displayName, size = 40.dp, ringAccent = recipient.isVerifiedActive)
                    if (showActivityStatus && recipient.onlineStatus) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(LocalVeloColors.current.emerald)
                                .border(2.dp, MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                        )
                    }
                }
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AnimatedProfileName(
                            profile = recipient,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            badgeSize = 15.dp
                        )
                        if (isPinned) {
                            Icon(Icons.Filled.PushPin, contentDescription = "Pinned", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                        }
                        if (isMuted) {
                            Icon(Icons.Filled.NotificationsOff, contentDescription = "Muted", tint = LocalVeloColors.current.textTertiary, modifier = Modifier.size(13.dp))
                        }
                    }
                    Text(
                        text = when {
                            inboxPrefs.typingIndicator && draft.isNotBlank() -> "Composing..."
                            showActivityStatus && recipient.onlineStatus -> "Active now • @${recipient.username}"
                            else -> "@${recipient.username}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            inboxPrefs.typingIndicator && draft.isNotBlank() -> bubbleColor
                            showActivityStatus && recipient.onlineStatus -> LocalVeloColors.current.emerald
                            else -> LocalVeloColors.current.textTertiary
                        }
                    )
                }
            }
            IconButton(
                onClick = {
                    showSearchBar = !showSearchBar
                    if (!showSearchBar) searchQuery = ""
                },
                modifier = Modifier.testTag("chat_search_toggle")
            ) {
                Icon(Icons.Filled.Search, contentDescription = "Search in chat")
            }
            IconButton(
                onClick = onOpenChatSettings,
                modifier = Modifier.testTag("chat_settings_button")
            ) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Chat menu and wallpaper settings")
            }
        }

        // Expandable In-Chat Search Bar
        AnimatedVisibility(visible = showSearchBar) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search messages (${messages.size})") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("chat_search_input")
                )
                IconButton(onClick = {
                    searchQuery = ""
                    showSearchBar = false
                }) {
                    Icon(Icons.Filled.Close, contentDescription = "Close search")
                }
            }
        }

        // Wallpapered Messages Stage
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            VeloChatWallpaperBackground(
                prefs = inboxPrefs,
                modifier = Modifier.fillMaxSize()
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(top = 56.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.Black.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                            ) {
                                Text(
                                    text = if (searchQuery.isNotBlank()) "No messages match \"$searchQuery\"" else "Say hello to @${recipient.username}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        val isMine = msg.senderId == currentUserId
                        val isSelected = selectedMessageId == msg.id
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(
                                        topStart = 18.dp,
                                        topEnd = 18.dp,
                                        bottomStart = if (isMine) 18.dp else 4.dp,
                                        bottomEnd = if (isMine) 4.dp else 18.dp
                                    ),
                                    color = if (isMine) bubbleColor else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                                    border = if (isMine) null else BorderStroke(1.dp, LocalVeloColors.current.glassBorderStrong),
                                    modifier = Modifier
                                        .widthIn(max = 278.dp)
                                        .clickable {
                                            selectedMessageId = if (isSelected) null else msg.id
                                        }
                                        .testTag("chat_msg_${msg.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (msg.mediaType == "story_reply") {
                                            Text(
                                                "Replied to story",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isMine) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.primary
                                            )
                                        } else if (msg.mediaType == "post_share") {
                                            Text(
                                                "Shared a post",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isMine) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (msg.mediaKey.isNotBlank()) {
                                            VeloMediaImage(
                                                mediaKey = msg.mediaKey,
                                                contentDescription = "Chat attachment",
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(156.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                            )
                                        }
                                        if (msg.text.isNotBlank()) {
                                            Text(
                                                text = msg.text,
                                                fontSize = inboxPrefs.fontSize.bodySp,
                                                lineHeight = (inboxPrefs.fontSize.bodySp.value + 4f).sp,
                                                color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = formatRelativeTime(msg.createdAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isMine) Color.White.copy(alpha = 0.72f) else LocalVeloColors.current.textTertiary
                                            )
                                            if (isMine && inboxPrefs.readReceipts) {
                                                Icon(
                                                    Icons.Filled.DoneAll,
                                                    contentDescription = "Sent",
                                                    tint = Color.White.copy(alpha = 0.82f),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Tap-to-expand quick message actions (Copy / Delete / Quick Emoji reply)
                            AnimatedVisibility(visible = isSelected) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, LocalVeloColors.current.glassBorderStrong),
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        if (msg.text.isNotBlank()) {
                                            IconButton(
                                                onClick = {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                    cm.setPrimaryClip(ClipData.newPlainText("Velo message", msg.text))
                                                    onToast("Message copied")
                                                    selectedMessageId = null
                                                },
                                                modifier = Modifier.testTag("chat_copy_${msg.id}")
                                            ) {
                                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy message", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        listOf("❤️", "😂", "🔥").forEach { emoji ->
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        onSendMessage(emoji, "", "text")
                                                        selectedMessageId = null
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(emoji, fontSize = 16.sp)
                                            }
                                        }
                                        if (isMine) {
                                            IconButton(
                                                onClick = {
                                                    onDeleteMessage(conversationId, msg.id)
                                                    selectedMessageId = null
                                                },
                                                modifier = Modifier.testTag("chat_delete_${msg.id}")
                                            ) {
                                                Icon(
                                                    Icons.Filled.Delete,
                                                    contentDescription = "Delete message",
                                                    tint = LocalVeloColors.current.rose,
                                                    modifier = Modifier.size(18.dp)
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
        }

        if (showEmojiBar) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ChatQuickEmojis) { emoji ->
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { draft += emoji },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, fontSize = 20.sp)
                    }
                }
            }
        }

        // Composer Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.dp, LocalVeloColors.current.glassBorder)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = { mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                modifier = Modifier.testTag("chat_attach_media")
            ) {
                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Attach photo or video", tint = bubbleColor)
            }
            IconButton(
                onClick = { showEmojiBar = !showEmojiBar },
                modifier = Modifier.testTag("chat_emoji_toggle")
            ) {
                Icon(Icons.Filled.Mood, contentDescription = "Emoji picker", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(1000) },
                placeholder = { Text("Message...") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    imeAction = if (inboxPrefs.enterToSend) ImeAction.Send else ImeAction.Default
                ),
                keyboardActions = KeyboardActions(
                    onSend = { if (inboxPrefs.enterToSend) performSend() }
                ),
                shape = RoundedCornerShape(99.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = bubbleColor,
                    unfocusedBorderColor = LocalVeloColors.current.glassBorder
                ),
                modifier = Modifier.weight(1f).testTag("chat_message_input")
            )
            IconButton(
                onClick = performSend,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(bubbleColor)
                    .testTag("chat_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}
