package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Story
import com.example.ui.components.VeloAvatar
import com.example.ui.components.VeloFilteredMedia
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.LocalVeloColors
import com.example.viewmodel.StoryAuthorGroup
import kotlinx.coroutines.delay

@Composable
fun StoryViewerScreen(
    groups: List<StoryAuthorGroup>,
    initialGroupIndex: Int,
    currentUserId: String,
    likedStoryIds: Set<String>,
    onClose: () -> Unit,
    onToggleLike: (Story) -> Unit,
    onReply: (Story, String, () -> Unit) -> Unit,
    onDeleteStory: (String) -> Unit,
    onOpenAuthor: (String) -> Unit
) {
    BackHandler(onBack = onClose)

    if (groups.isEmpty()) {
        LaunchedEffect(Unit) { onClose() }
        return
    }

    var groupIdx by remember(initialGroupIndex) {
        mutableIntStateOf(initialGroupIndex.coerceIn(0, groups.lastIndex))
    }
    var storyIdx by remember(groupIdx) { mutableIntStateOf(0) }
    val group = groups.getOrNull(groupIdx) ?: groups.first()
    val story = group.stories.getOrNull(storyIdx) ?: group.stories.first()
    val isMine = story.authorId == currentUserId
    val isLiked = likedStoryIds.contains(story.id)

    var replyText by remember { mutableStateOf("") }
    var paused by remember { mutableStateOf(false) }
    var showHeartBurst by remember { mutableStateOf(false) }
    val progress = remember(groupIdx, storyIdx) { Animatable(0f) }

    val advanceNext: () -> Unit = {
        if (storyIdx < group.stories.lastIndex) {
            storyIdx += 1
        } else if (groupIdx < groups.lastIndex) {
            groupIdx += 1
            storyIdx = 0
        } else {
            onClose()
        }
    }

    val advancePrev: () -> Unit = {
        if (storyIdx > 0) {
            storyIdx -= 1
        } else if (groupIdx > 0) {
            groupIdx -= 1
            storyIdx = groups[groupIdx].stories.lastIndex
        }
    }

    LaunchedEffect(groupIdx, storyIdx, paused, replyText.isNotEmpty()) {
        if (!paused && replyText.isEmpty()) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = ((1f - progress.value) * 5500f).toInt().coerceAtLeast(300), easing = LinearEasing)
            )
            advanceNext()
        }
    }

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(650)
            showHeartBurst = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(groupIdx, storyIdx) {
                detectTapGestures(
                    onDoubleTap = {
                        showHeartBurst = true
                        if (!isLiked) onToggleLike(story)
                    },
                    onTap = { offset ->
                        if (offset.x < size.width * 0.35f) advancePrev()
                        else advanceNext()
                    },
                    onLongPress = { paused = !paused }
                )
            }
            .testTag("story_viewer_screen")
    ) {
        VeloFilteredMedia(
            mediaKey = story.mediaKey,
            edit = story.editOptions,
            contentDescription = story.caption.ifBlank { "Story" },
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.65f),
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.78f)
                        )
                    )
                )
        )

        // Top progress bars + author bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                group.stories.forEachIndexed { idx, _ ->
                    val value = when {
                        idx < storyIdx -> 1f
                        idx == storyIdx -> progress.value
                        else -> 0f
                    }
                    LinearProgressIndicator(
                        progress = { value },
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.32f),
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(99.dp))
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.clickable {
                        onClose()
                        onOpenAuthor(story.authorId)
                    }
                ) {
                    VeloAvatar(
                        avatarKey = story.authorAvatarKey,
                        displayName = story.authorDisplayName,
                        size = 38.dp,
                        ringAccent = true
                    )
                    Column {
                        Text(
                            text = "@${story.authorUsername}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${formatRelativeTime(story.createdAt)} • 24h",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (isMine) {
                        IconButton(onClick = {
                            onDeleteStory(story.id)
                            advanceNext()
                        }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete story", tint = Color.White)
                        }
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("story_viewer_close")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close story", tint = Color.White)
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showHeartBurst,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                Icons.Filled.Favorite,
                contentDescription = null,
                tint = LocalVeloColors.current.rose,
                modifier = Modifier.size(92.dp)
            )
        }

        // Bottom caption, reply input & like button
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (story.caption.isNotBlank()) {
                Text(
                    text = story.caption,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isMine) {
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it.take(300) },
                        placeholder = { Text("Reply to @${story.authorUsername}...", color = Color.White.copy(alpha = 0.7f)) },
                        singleLine = true,
                        shape = RoundedCornerShape(99.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.45f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color.Black.copy(alpha = 0.45f),
                            unfocusedContainerColor = Color.Black.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.weight(1f).testTag("story_reply_input")
                    )
                    if (replyText.isNotBlank()) {
                        IconButton(
                            onClick = {
                                val msg = replyText
                                onReply(story, msg) { replyText = "" }
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .testTag("story_reply_send")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send reply", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }
                IconButton(
                    onClick = { onToggleLike(story) },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.48f))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                        .testTag("story_like_button")
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isLiked) "Unlike story" else "Like story",
                        tint = if (isLiked) LocalVeloColors.current.rose else Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                if (story.likesCount > 0L) {
                    Text(
                        text = story.likesCount.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
