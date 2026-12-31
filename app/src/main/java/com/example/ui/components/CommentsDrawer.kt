package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GifBox
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.data.Comment
import com.example.data.CommentPrivacy
import com.example.data.CommentReaction
import com.example.data.Post
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.theme.LocalVeloColors

private enum class CommentSort(val label: String) { TOP("Top"), NEWEST("Newest") }

private val QuickEmojiBar = listOf("❤️", "😂", "🔥", "😮", "✨", "🙌", "💯", "👏")
private val StickerCatalog = listOf(
    "sticker_glow" to "✨ PURE GLOW",
    "sticker_fire" to "🔥 ON FIRE",
    "sticker_velo" to "⚡ VELO VIBES",
    "sticker_clap" to "🙌 RESPECT",
    "sticker_chef" to "🤌 MASTERPIECE",
    "sticker_loop" to "🔁 ON REPEAT"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VeloCommentsDrawer(
    post: Post,
    currentUserId: String,
    isFollowingAuthor: Boolean,
    commentsState: UiState<List<Comment>>,
    myReactions: Map<String, String>,
    profilesById: Map<String, UserProfile> = emptyMap(),
    onDismiss: () -> Unit,
    onAddComment: (text: String, parentId: String, replyToUser: String, stickerTag: String, onDone: () -> Unit) -> Unit,
    onEditComment: (commentId: String, newText: String, onDone: () -> Unit) -> Unit,
    onPinComment: (commentId: String, pinned: Boolean) -> Unit,
    onDeleteComment: (commentId: String) -> Unit,
    onReact: (Comment, CommentReaction) -> Unit,
    onReport: (commentId: String, reason: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var sortMode by remember { mutableStateOf(CommentSort.TOP) }
    var draft by remember { mutableStateOf("") }
    var showStickerPicker by remember { mutableStateOf(false) }
    var replyingTo by remember { mutableStateOf<Comment?>(null) }
    var editingComment by remember { mutableStateOf<Comment?>(null) }
    var reportingComment by remember { mutableStateOf<Comment?>(null) }
    val expandedThreads = remember { mutableStateMapOf<String, Boolean>() }

    val isPostOwner = post.authorId == currentUserId
    val authorCommentPrivacy = CommentPrivacy.fromWire(post.authorWhoCanComment)
    val commentsLockedReason = when {
        isPostOwner -> null
        !post.allowComments -> "Comments are turned off for this ${post.type.label.lowercase()}."
        authorCommentPrivacy == CommentPrivacy.NOBODY -> "@${post.authorUsername} has turned off comments."
        authorCommentPrivacy == CommentPrivacy.FOLLOWERS && !isFollowingAuthor ->
            "Follow @${post.authorUsername} to join this conversation."
        else -> null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 22.dp)
        ) {
            val allComments = (commentsState as? UiState.Success)?.data ?: emptyList()

            // Header with total count + Top/Newest sort pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Comments (${allComments.size})",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${post.type.label} by @${post.authorUsername}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    CommentSort.entries.forEach { mode ->
                        val active = sortMode == mode
                        Surface(
                            onClick = { sortMode = mode },
                            shape = RoundedCornerShape(99.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.testTag("comment_sort_${mode.name.lowercase()}")
                        ) {
                            Text(
                                mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close comments")
                    }
                }
            }

            HorizontalDivider(color = LocalVeloColors.current.glassBorder, modifier = Modifier.padding(vertical = 8.dp))

            // Threaded comments list
            when (commentsState) {
                UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                is UiState.Error -> {
                    Text(commentsState.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
                }
                is UiState.Success -> {
                    val topLevel = remember(allComments, sortMode) {
                        val roots = allComments.filter { it.parentCommentId.isBlank() }
                        when (sortMode) {
                            CommentSort.TOP -> roots.sortedWith(
                                compareByDescending<Comment> { it.pinned }
                                    .thenByDescending { it.totalReactions }
                                    .thenByDescending { it.createdAt?.seconds ?: 0L }
                            )
                            CommentSort.NEWEST -> roots.sortedWith(
                                compareByDescending<Comment> { it.pinned }
                                    .thenByDescending { it.createdAt?.seconds ?: 0L }
                            )
                        }
                    }
                    val repliesByParent = remember(allComments) {
                        allComments.filter { it.parentCommentId.isNotBlank() }
                            .groupBy { it.parentCommentId }
                            .mapValues { (_, list) -> list.sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE } }
                    }

                    if (topLevel.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "No comments yet — be the first to react.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().height(290.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(topLevel, key = { it.id }) { comment ->
                                val replies = repliesByParent[comment.id] ?: emptyList()
                                val expanded = expandedThreads[comment.id] == true
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CommentItemRow(
                                        comment = comment,
                                        authorProfile = profilesById[comment.authorId],
                                        isReply = false,
                                        isPostOwner = isPostOwner,
                                        currentUserId = currentUserId,
                                        myReactionWire = myReactions[comment.id],
                                        onReply = {
                                            replyingTo = comment
                                            draft = "@${comment.authorUsername} "
                                        },
                                        onReact = { onReact(comment, it) },
                                        onPinToggle = { onPinComment(comment.id, !comment.pinned) },
                                        onEdit = { editingComment = comment },
                                        onDelete = { onDeleteComment(comment.id) },
                                        onReport = { reportingComment = comment }
                                    )
                                    if (replies.isNotEmpty()) {
                                        Text(
                                            text = if (expanded) "Hide replies" else "View ${replies.size} ${if (replies.size == 1) "reply" else "replies"}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .padding(start = 42.dp)
                                                .clickable { expandedThreads[comment.id] = !expanded }
                                                .padding(vertical = 4.dp)
                                        )
                                        AnimatedVisibility(visible = expanded) {
                                            Column(
                                                modifier = Modifier.padding(start = 34.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                replies.forEach { reply ->
                                                    CommentItemRow(
                                                        comment = reply,
                                                        authorProfile = profilesById[reply.authorId],
                                                        isReply = true,
                                                        isPostOwner = isPostOwner,
                                                        currentUserId = currentUserId,
                                                        myReactionWire = myReactions[reply.id],
                                                        onReply = {
                                                            replyingTo = comment
                                                            draft = "@${reply.authorUsername} "
                                                        },
                                                        onReact = { onReact(reply, it) },
                                                        onPinToggle = {},
                                                        onEdit = { editingComment = reply },
                                                        onDelete = { onDeleteComment(reply.id) },
                                                        onReport = { reportingComment = reply }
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

            HorizontalDivider(color = LocalVeloColors.current.glassBorder, modifier = Modifier.padding(vertical = 8.dp))

            if (commentsLockedReason != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = LocalVeloColors.current.amber, modifier = Modifier.size(18.dp))
                    Text(commentsLockedReason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                val replyTarget = replyingTo
                if (replyTarget != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Replying to @${replyTarget.authorUsername}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            "Cancel",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable {
                                replyingTo = null
                                draft = ""
                            }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }

                // Quick Emoji Bar
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    items(QuickEmojiBar) { emoji ->
                        Surface(
                            onClick = { draft = (draft + emoji).take(400) },
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(emoji, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                    }
                }

                // Optional GIF / Sticker picker tray
                AnimatedVisibility(visible = showStickerPicker) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        StickerCatalog.forEach { (key, label) ->
                            Surface(
                                onClick = {
                                    val parent = replyingTo
                                    onAddComment(label, parent?.id ?: "", parent?.authorUsername ?: "", key) {
                                        showStickerPicker = false
                                        replyingTo = null
                                        draft = ""
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = { showStickerPicker = !showStickerPicker },
                        modifier = Modifier.testTag("toggle_sticker_picker")
                    ) {
                        Icon(
                            Icons.Filled.GifBox,
                            contentDescription = "Stickers & GIFs",
                            tint = if (showStickerPicker) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it.take(400) },
                        placeholder = { Text(if (replyingTo != null) "Write a reply..." else "Add a comment...") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = LocalVeloColors.current.glassBorder
                        ),
                        modifier = Modifier.weight(1f).testTag("comment_input")
                    )
                    IconButton(
                        onClick = {
                            val clean = draft.trim()
                            if (clean.isNotEmpty()) {
                                val parent = replyingTo
                                onAddComment(clean, parent?.id ?: "", parent?.authorUsername ?: "", "") {
                                    draft = ""
                                    if (parent != null) expandedThreads[parent.id] = true
                                    replyingTo = null
                                }
                            }
                        },
                        enabled = draft.isNotBlank(),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .testTag("send_comment_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    // Edit Comment Dialog
    val editing = editingComment
    if (editing != null) {
        var editedText by remember(editing.id) { mutableStateOf(editing.text) }
        AlertDialog(
            onDismissRequest = { editingComment = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Edit Comment") },
            text = {
                OutlinedTextField(
                    value = editedText,
                    onValueChange = { editedText = it.take(400) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEditComment(editing.id, editedText) { editingComment = null }
                    },
                    enabled = editedText.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingComment = null }) { Text("Cancel") }
            }
        )
    }

    // Report Comment Dialog
    val reporting = reportingComment
    if (reporting != null) {
        AlertDialog(
            onDismissRequest = { reportingComment = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Report Comment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Spam or scam", "Harassment or hate", "Inappropriate content").forEach { reason ->
                        Surface(
                            onClick = {
                                onReport(reporting.id, reason)
                                reportingComment = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(reason, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { reportingComment = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun CommentItemRow(
    comment: Comment,
    authorProfile: UserProfile?,
    isReply: Boolean,
    isPostOwner: Boolean,
    currentUserId: String,
    myReactionWire: String?,
    onReply: () -> Unit,
    onReact: (CommentReaction) -> Unit,
    onPinToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onReport: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val isMine = comment.authorId == currentUserId

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (comment.pinned) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (isReply) 0.55f else 0.72f)
            )
            .border(
                1.dp,
                if (comment.pinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                else LocalVeloColors.current.glassBorder,
                RoundedCornerShape(14.dp)
            )
            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isReply) 26.dp else 32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    comment.authorDisplayName.take(1).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AnimatedProfileName(
                        name = "@${comment.authorUsername}",
                        animationStyle = authorProfile?.activeAnimation ?: com.example.data.NameAnimationStyle.NONE,
                        isVerified = authorProfile?.isVerifiedActive == true,
                        verifiedCountry = authorProfile?.countryEnum ?: com.example.data.VerifiedCountry.GLOBAL,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        badgeSize = 14.dp,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(formatRelativeTime(comment.createdAt), style = MaterialTheme.typography.labelSmall, color = LocalVeloColors.current.textTertiary)
                    if (comment.pinned) {
                        Text("PINNED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    if (comment.edited) {
                        Text("(edited)", style = MaterialTheme.typography.labelSmall, color = LocalVeloColors.current.textTertiary)
                    }
                }
                if (comment.stickerTag.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    ) {
                        Text(
                            comment.text,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    Text(comment.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Comment actions", modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    if (isPostOwner && !isReply) {
                        DropdownMenuItem(
                            text = { Text(if (comment.pinned) "Unpin" else "Pin comment") },
                            leadingIcon = { Icon(Icons.Filled.PushPin, contentDescription = null) },
                            onClick = { menuExpanded = false; onPinToggle() }
                        )
                    }
                    if (isMine) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                            onClick = { menuExpanded = false; onEdit() }
                        )
                    }
                    if (isMine || isPostOwner) {
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                            onClick = { menuExpanded = false; onDelete() }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Report") },
                        leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null) },
                        onClick = { menuExpanded = false; onReport() }
                    )
                }
            }
        }

        // Reaction bar + Reply action
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CommentReaction.entries.forEach { reaction ->
                    val count = comment.countFor(reaction)
                    val selected = myReactionWire == reaction.wireValue
                    Surface(
                        onClick = { onReact(reaction) },
                        shape = RoundedCornerShape(99.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f) else Color.Transparent,
                        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(reaction.emoji, style = MaterialTheme.typography.labelMedium)
                            if (count > 0L) {
                                Text(
                                    count.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            Text(
                text = "Reply",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable(onClick = onReply)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
