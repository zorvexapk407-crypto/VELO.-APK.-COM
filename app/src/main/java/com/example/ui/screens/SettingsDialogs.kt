package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BlockedUser
import com.example.data.ProblemReport
import com.example.data.UserProfile
import com.example.data.UserSettings
import com.example.ui.theme.LocalVeloColors
import com.example.viewmodel.VeloUiState
import org.json.JSONArray
import org.json.JSONObject

fun shareUserDataExport(context: android.content.Context, uiState: VeloUiState) {
    val root = JSONObject().apply {
        put("app", "Velo")
        put("exportedAt", System.currentTimeMillis())
        put("profile", JSONObject().apply {
            val p = uiState.profile
            put("userId", p?.userId ?: "")
            put("username", p?.username ?: "")
            put("displayName", p?.displayName ?: "")
            put("bio", p?.bio ?: "")
            put("category", p?.category ?: "")
            put("location", p?.location ?: "")
            put("website", p?.website ?: "")
            put("followersCount", p?.followersCount ?: 0L)
            put("followingCount", p?.followingCount ?: 0L)
        })
        put("settings", JSONObject().apply {
            val s = uiState.settings
            put("themeMode", s.themeMode)
            put("languageCode", s.languageCode)
            put("dataSaver", s.dataSaver)
            put("hdUpload", s.hdUpload)
            put("whoCanDm", s.whoCanDm)
            put("whoCanComment", s.whoCanComment)
            put("whoCanViewStories", s.whoCanViewStories)
            put("mutedWords", JSONArray(s.mutedWords))
        })
        put("postsCount", uiState.myPosts.size)
        put("storiesCount", uiState.myStories.size)
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/json"
        putExtra(Intent.EXTRA_SUBJECT, "Velo Account Data Export")
        putExtra(Intent.EXTRA_TEXT, root.toString(2))
    }
    context.startActivity(Intent.createChooser(intent, "Export Velo Data JSON"))
}

@Composable
fun BlockedUsersDialog(
    blockedUsers: List<BlockedUser>,
    onUnblock: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Blocked Users (${blockedUsers.size})") },
        text = {
            if (blockedUsers.isEmpty()) {
                Text("You haven't blocked anyone yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(blockedUsers, key = { it.targetUserId }) { user ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.targetDisplayName, fontWeight = FontWeight.SemiBold)
                                Text("@${user.targetUsername}", style = MaterialTheme.typography.labelSmall, color = LocalVeloColors.current.textTertiary)
                            }
                            OutlinedButton(onClick = { onUnblock(user.targetUserId, user.targetUsername) }) {
                                Text("Unblock")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
fun RestrictedUsersDialog(
    profiles: List<UserProfile>,
    currentUserId: String,
    restrictedIds: List<String>,
    onToggleRestrict: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val others = remember(profiles, currentUserId) { profiles.filter { it.userId != currentUserId }.take(20) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Restricted Accounts (${restrictedIds.size})") },
        text = {
            if (others.isEmpty()) {
                Text("No other accounts available right now.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(others, key = { it.userId }) { user ->
                        val restricted = user.userId in restrictedIds
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.displayName, fontWeight = FontWeight.SemiBold)
                                Text("@${user.username}", style = MaterialTheme.typography.labelSmall, color = LocalVeloColors.current.textTertiary)
                            }
                            FilterChip(
                                selected = restricted,
                                onClick = { onToggleRestrict(user.userId, "@${user.username}") },
                                label = { Text(if (restricted) "Restricted" else "Restrict") }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
fun MutedWordsDialog(
    mutedWords: List<String>,
    onAddWord: (String) -> Unit,
    onRemoveWord: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Muted Words Filter") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Posts containing these words are automatically hidden from your feeds.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it.take(32) },
                        label = { Text("Add word") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        if (draft.isNotBlank()) {
                            onAddWord(draft)
                            draft = ""
                        }
                    }) { Text("Add") }
                }
                mutedWords.forEach { word ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(word, style = MaterialTheme.typography.bodyMedium)
                        IconButton(onClick = { onRemoveWord(word) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove $word")
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
fun ReportProblemDialog(
    reports: List<ProblemReport>,
    onSubmit: (String, String, () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val categories = listOf("Bug", "Performance", "Privacy", "Feature")
    var category by remember { mutableStateOf("Bug") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Report a Problem") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(600) },
                    label = { Text("What went wrong?") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                if (reports.isNotEmpty()) {
                    Text("Previous reports: ${reports.size}", style = MaterialTheme.typography.labelSmall, color = LocalVeloColors.current.textTertiary)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(category, description) { description = ""; onDismiss() } },
                enabled = description.isNotBlank()
            ) { Text("Submit") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun TermsPrivacyDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Terms & Privacy") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Velo protects your personal account settings, direct messages, blocked list, and reports with strict owner-only Cloud Firestore security rules.", style = MaterialTheme.typography.bodySmall)
                Text("• Your Sparks, Videos, and Photos obey your Private Account and audience settings.", style = MaterialTheme.typography.bodySmall)
                Text("• Stories automatically expire after 24 hours.", style = MaterialTheme.typography.bodySmall)
                Text("• Export your profile and settings JSON anytime from Account Center.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun CreatorDashboardDialog(uiState: VeloUiState, onDismiss: () -> Unit) {
    val totalViewsEstimate = uiState.myPosts.size * 124L + uiState.totalMyLikes * 12L + uiState.totalMyComments * 8L
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Creator Dashboard") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DashRow("Total Posts", uiState.myPosts.size.toString())
                DashRow("Active Stories", uiState.myStories.size.toString())
                DashRow("Followers", (uiState.profile?.followersCount ?: 0L).toString())
                DashRow("Total Likes", uiState.totalMyLikes.toString())
                DashRow("Total Comments", uiState.totalMyComments.toString())
                DashRow("Shares & Reposts", uiState.totalMyShares.toString())
                DashRow("Estimated Reach", totalViewsEstimate.toString())
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun DashRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun BackendServerDialog(
    config: com.example.data.ResolvedBackendConfig,
    status: com.example.data.BackendStatus,
    onSave: (com.example.data.BackendMode, String) -> Unit,
    onTest: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    var mode by remember(config) { mutableStateOf(config.mode) }
    var urlInput by remember(config) {
        mutableStateOf(config.baseUrl ?: com.example.data.DEFAULT_LOCAL_API_URL)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Backend & Self-Hosted API") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val statusLabel = when (status) {
                    is com.example.data.BackendStatus.CloudOnly -> "Active: Cloud (Firestore)"
                    is com.example.data.BackendStatus.LocalConnected -> "Connected: ${status.baseUrl}"
                    is com.example.data.BackendStatus.FallbackActive -> "Fallback active (Firestore) • ${status.reason}"
                }
                Text(
                    text = "$statusLabel\nSource: ${config.source}",
                    style = MaterialTheme.typography.bodySmall,
                    color = when (status) {
                        is com.example.data.BackendStatus.LocalConnected -> LocalVeloColors.current.emerald
                        is com.example.data.BackendStatus.FallbackActive -> LocalVeloColors.current.amber
                        else -> MaterialTheme.colorScheme.primary
                    }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.example.data.BackendMode.entries.forEach { option ->
                        FilterChip(
                            selected = mode == option,
                            onClick = { mode = option },
                            label = { Text(if (option == com.example.data.BackendMode.CLOUD) "Cloud" else "Local API") }
                        )
                    }
                }
                if (mode == com.example.data.BackendMode.LOCAL) {
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("API Base URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = urlInput == com.example.data.DEFAULT_LOCAL_API_URL,
                            onClick = { urlInput = com.example.data.DEFAULT_LOCAL_API_URL },
                            label = { Text("localhost:4000") }
                        )
                        FilterChip(
                            selected = urlInput == com.example.data.EMULATOR_LOCAL_API_URL,
                            onClick = { urlInput = com.example.data.EMULATOR_LOCAL_API_URL },
                            label = { Text("10.0.2.2:4000") }
                        )
                    }
                    Text(
                        text = "Tests GET /health and saves settings via PUT /api/settings/u1. Also uses /api/feed, /api/posts, /api/upload, /api/posts/:id/like, /api/posts/:id/comments, and /api/follows. Falls back to Firestore if unreachable.",
                        style = MaterialTheme.typography.labelSmall,
                        color = LocalVeloColors.current.textTertiary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onTest) { Text("Test Connection") }
                    TextButton(onClick = onReset) { Text("Reset to Env") }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(mode, urlInput)
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

