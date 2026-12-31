package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Post
import com.example.data.PostType
import com.example.data.SavedCollection
import com.example.data.UserProfile
import com.example.ui.theme.LocalVeloColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostShareSheet(
    post: Post,
    isReposted: Boolean,
    creators: List<UserProfile>,
    currentUserId: String,
    onDismiss: () -> Unit,
    onCopyLink: () -> Unit,
    onSendToDm: (UserProfile) -> Unit,
    onDownload: () -> Unit,
    onRepost: () -> Unit,
    onRepostToStory: () -> Unit,
    onOpenDuet: () -> Unit,
    onOpenCollections: () -> Unit,
    onNotInterested: () -> Unit,
    onReport: (String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showReportDialog by remember { mutableStateOf(false) }

    val sendableFriends = remember(creators, currentUserId) {
        creators.filter { it.userId != currentUserId }.take(8)
    }
    val canDuet = post.allowDuet && (post.type == PostType.SPARK || post.type == PostType.VIDEO)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Share & Actions", style = MaterialTheme.typography.titleLarge)
                    Text("@${post.authorUsername} • ${post.type.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close share") }
            }

            if (sendableFriends.isNotEmpty()) {
                Text("Send to DM", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(sendableFriends, key = { it.userId }) { friend ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(64.dp)
                                .clickable {
                                    onSendToDm(friend)
                                    onDismiss()
                                }
                        ) {
                            VeloAvatar(friend.avatarKey, friend.displayName, size = 48.dp, ringAccent = true)
                            Spacer(Modifier.height(4.dp))
                            Text(friend.displayName.substringBefore(" "), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            HorizontalDivider(color = LocalVeloColors.current.glassBorder)

            // Primary action grid
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                ShareTile(
                    icon = Icons.Filled.ContentCopy,
                    label = "Copy Link",
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Velo Link", "https://velo.app/${post.type.wireValue}/${post.id}"))
                        onCopyLink()
                        onDismiss()
                    }
                )
                ShareTile(
                    icon = Icons.Filled.Repeat,
                    label = if (isReposted) "Reposted" else "Repost",
                    accent = if (isReposted) LocalVeloColors.current.emerald else MaterialTheme.colorScheme.onSurface,
                    onClick = { onRepost(); onDismiss() }
                )
                ShareTile(
                    icon = Icons.Filled.Download,
                    label = "Save Media",
                    accent = LocalVeloColors.current.cyan,
                    onClick = { onDownload(); onDismiss() }
                )
                ShareTile(
                    icon = Icons.Filled.BookmarkAdd,
                    label = "Collection",
                    accent = LocalVeloColors.current.violet,
                    onClick = { onDismiss(); onOpenCollections() }
                )
            }

            // Duet / Remix CTA when enabled on Spark or Video
            if (canDuet) {
                Button(
                    onClick = { onDismiss(); onOpenDuet() },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("open_duet_studio_button")
                ) {
                    Icon(Icons.Filled.People, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Duet / Remix this ${post.type.label}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }

            ShareActionRow(Icons.Filled.AutoAwesome, "Repost to Story", MaterialTheme.colorScheme.primary) {
                onRepostToStory(); onDismiss()
            }
            ShareActionRow(Icons.Filled.VisibilityOff, "Not Interested", MaterialTheme.colorScheme.onSurfaceVariant) {
                onNotInterested(); onDismiss()
            }
            ShareActionRow(Icons.Filled.Flag, "Report ${post.type.label}", LocalVeloColors.current.rose) {
                showReportDialog = true
            }
        }
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Report ${post.type.label}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Spam or misleading", "Harassment or abuse", "Copyright / stolen audio", "Inappropriate media").forEach { reason ->
                        Surface(
                            onClick = {
                                onReport(reason)
                                showReportDialog = false
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(reason, modifier = Modifier.padding(14.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostManageSheet(
    post: Post,
    onDismiss: () -> Unit,
    onSaveChanges: (caption: String, allowComments: Boolean, hideLikeCount: Boolean, pinned: Boolean, allowDuet: Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var caption by remember(post.id) { mutableStateOf(post.caption) }
    var allowComments by remember(post.id) { mutableStateOf(post.allowComments) }
    var hideLikes by remember(post.id) { mutableStateOf(post.hideLikeCount) }
    var pinned by remember(post.id) { mutableStateOf(post.pinnedOnProfile) }
    var allowDuet by remember(post.id) { mutableStateOf(post.allowDuet) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Manage ${post.type.label}", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it.take(500) },
                label = { Text("Caption & #hashtags") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            ManageToggle("Allow Comments", allowComments) { allowComments = it }
            ManageToggle("Hide Like Count", hideLikes) { hideLikes = it }
            ManageToggle("Pin to Profile", pinned) { pinned = it }
            if (post.type != PostType.PHOTO) {
                ManageToggle("Allow Duet / Remix", allowDuet) { allowDuet = it }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { onDelete(); onDismiss() },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, LocalVeloColors.current.rose.copy(alpha = 0.55f)),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, tint = LocalVeloColors.current.rose, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete", color = LocalVeloColors.current.rose)
                }
                Button(
                    onClick = { onSaveChanges(caption, allowComments, hideLikes, pinned, allowDuet) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Save Changes")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaveCollectionsSheet(
    postId: String,
    collections: List<SavedCollection>,
    onDismiss: () -> Unit,
    onCreateCollection: (String) -> Unit,
    onToggleInCollection: (SavedCollection) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newName by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Save to Collection", style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(40) },
                    placeholder = { Text("New collection name...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onCreateCollection(newName.trim())
                            newName = ""
                        }
                    },
                    enabled = newName.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Create collection")
                }
            }
            if (collections.isEmpty()) {
                Text("No collections yet — create one above!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                collections.forEach { col ->
                    val inside = col.postIds.contains(postId)
                    Surface(
                        onClick = { onToggleInCollection(col) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (inside) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, if (inside) MaterialTheme.colorScheme.primary else LocalVeloColors.current.glassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(col.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${col.postIds.size} saved", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (inside) Icon(Icons.Filled.Check, contentDescription = "Saved here", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareTile(icon: ImageVector, label: String, accent: Color, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick).padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun ShareActionRow(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

@Composable
private fun ManageToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
