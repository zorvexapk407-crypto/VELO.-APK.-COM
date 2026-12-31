package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.NameAnimationStyle
import com.example.data.Post
import com.example.data.PostType
import com.example.data.UserProfile
import com.example.data.VerifiedCountry
import com.example.ui.components.AnimatedProfileName
import com.example.ui.components.GlassFollowChip
import com.example.ui.components.PostTypePill
import com.example.ui.components.VeloAvatar
import com.example.ui.components.VeloFilteredMedia
import com.example.ui.components.formatDuration
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.LocalVeloColors
import kotlinx.coroutines.delay

fun formatCompactCount(count: Long): String = when {
    count >= 1_000_000L -> String.format("%.1fM", count / 1_000_000.0).replace(".0M", "M")
    count >= 1_000L -> String.format("%.1fK", count / 1_000.0).replace(".0K", "K")
    else -> count.coerceAtLeast(0L).toString()
}

/**
 * Full-screen Instagram/TikTok-style vertical swipeable viewer for profile videos, Sparks & photos
 * (also used when Admin taps a user's video inside Admin Panel to watch & inspect it!).
 */
@Composable
fun ProfilePostViewerScreen(
    posts: List<Post>,
    initialIndex: Int,
    profilesById: Map<String, UserProfile>,
    currentUserId: String,
    followedIds: Set<String>,
    likedPostIds: Set<String>,
    savedPostIds: Set<String>,
    repostedPostIds: Set<String>,
    titleLabel: String = "Posts",
    onClose: () -> Unit,
    onPostViewed: (String) -> Unit,
    onLike: (Post) -> Unit,
    onComment: (Post) -> Unit,
    onRepost: (Post) -> Unit,
    onSave: (String) -> Unit,
    onShare: (Post) -> Unit,
    onManagePost: ((Post) -> Unit)? = null,
    onFollowAuthor: (String, String) -> Unit,
    onOpenAuthor: (String) -> Unit
) {
    BackHandler { onClose() }

    if (posts.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Text("No posts to display", color = Color.White)
        }
        return
    }

    val safeStart = initialIndex.coerceIn(0, posts.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeStart, pageCount = { posts.size })

    // Record real view whenever a user settles on a post
    LaunchedEffect(pagerState.currentPage, posts) {
        val currentPost = posts.getOrNull(pagerState.currentPage)
        if (currentPost != null) {
            onPostViewed(currentPost.id)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF05050A))
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val post = posts[page]
            val authorProfile = profilesById[post.authorId]
            val isMine = post.authorId == currentUserId
            val isActive = pagerState.currentPage == page

            ViewerPostPage(
                post = post,
                authorProfile = authorProfile,
                isActive = isActive,
                isMine = isMine,
                isFollowing = followedIds.contains(post.authorId),
                isLiked = likedPostIds.contains(post.id),
                isSaved = savedPostIds.contains(post.id),
                isReposted = repostedPostIds.contains(post.id),
                onLike = { onLike(post) },
                onComment = { onComment(post) },
                onRepost = { onRepost(post) },
                onSave = { onSave(post.id) },
                onShare = { onShare(post) },
                onManage = if (isMine && onManagePost != null) ({ onManagePost(post) }) else null,
                onFollow = { onFollowAuthor(post.authorId, post.authorUsername) },
                onOpenAuthor = { onOpenAuthor(post.authorId) }
            )
        }

        // Top translucent header bar with back button + ordered counter (e.g. "2 / 9")
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                onClick = onClose,
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.58f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                modifier = Modifier.testTag("viewer_close_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.padding(10.dp).size(22.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(99.dp),
                color = Color.Black.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
            ) {
                Text(
                    text = "$titleLabel • ${pagerState.currentPage + 1}/${posts.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }

            val currentPost = posts.getOrNull(pagerState.currentPage)
            if (currentPost != null && currentPost.authorId == currentUserId && onManagePost != null) {
                Surface(
                    onClick = { onManagePost(currentPost) },
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.58f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Manage post",
                        tint = Color.White,
                        modifier = Modifier.padding(10.dp).size(22.dp)
                    )
                }
            } else {
                Spacer(Modifier.size(42.dp))
            }
        }
    }
}

@Composable
private fun ViewerPostPage(
    post: Post,
    authorProfile: UserProfile?,
    isActive: Boolean,
    isMine: Boolean,
    isFollowing: Boolean,
    isLiked: Boolean,
    isSaved: Boolean,
    isReposted: Boolean,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onRepost: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onManage: (() -> Unit)?,
    onFollow: () -> Unit,
    onOpenAuthor: () -> Unit
) {
    var paused by remember { mutableStateOf(false) }
    var showHeartBurst by remember { mutableStateOf(false) }

    val motion = rememberInfiniteTransition(label = "viewer_motion")
    val zoom by motion.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.055f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Reverse),
        label = "viewer_zoom"
    )
    val playProgress by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(((post.durationSec.coerceAtLeast(8L)) * 1000L).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "viewer_progress"
    )

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(650)
            showHeartBurst = false
        }
    }

    val isVideoLike = post.type == PostType.SPARK || post.type == PostType.VIDEO

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(post.id) {
                detectTapGestures(
                    onDoubleTap = {
                        showHeartBurst = true
                        if (!isLiked) onLike()
                    },
                    onTap = {
                        if (isVideoLike) paused = !paused
                    }
                )
            }
    ) {
        VeloFilteredMedia(
            mediaKey = post.mediaKey,
            edit = post.editOptions,
            contentDescription = post.caption,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = if (isActive && !paused && isVideoLike) zoom else 1f
                    scaleX = s
                    scaleY = s
                }
        )

        // Readability gradients top & bottom
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.50f),
                        0.28f to Color.Transparent,
                        0.56f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.90f)
                    )
                )
        )

        if (isVideoLike && paused) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f))
                    .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Paused", tint = Color.White, modifier = Modifier.size(36.dp))
            }
        }

        AnimatedVisibility(
            visible = showHeartBurst,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(Icons.Filled.Favorite, contentDescription = null, tint = LocalVeloColors.current.rose, modifier = Modifier.size(96.dp))
        }

        // Bottom metadata & right vertical rail
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 16.dp, end = 12.dp, bottom = 20.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PostTypePill(post.type)
                    if (post.pinnedOnProfile) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.85f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Filled.PushPin, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                            Text("PINNED", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                    // Live view count badge
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(99.dp))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Visibility, contentDescription = "Views", tint = Color(0xFF38BDF8), modifier = Modifier.size(13.dp))
                        Text(
                            text = "${formatCompactCount(post.viewsCount)} views",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Creator row with animated name & country flag crown verified badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.clickable(onClick = onOpenAuthor)
                ) {
                    VeloAvatar(
                        avatarKey = post.authorAvatarKey,
                        displayName = post.authorDisplayName,
                        size = 42.dp,
                        ringAccent = true
                    )
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        AnimatedProfileName(
                            name = "@${post.authorUsername}",
                            animationStyle = authorProfile?.activeAnimation ?: NameAnimationStyle.NONE,
                            isVerified = authorProfile?.isVerifiedActive == true,
                            verifiedCountry = authorProfile?.countryEnum ?: VerifiedCountry.GLOBAL,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            badgeSize = 18.dp
                        )
                        Text(
                            text = buildString {
                                append(formatRelativeTime(post.createdAt))
                                if (post.durationSec > 0L) append(" • ${formatDuration(post.durationSec)}")
                                append(" • ${post.mediaQuality}")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                    if (!isMine) {
                        GlassFollowChip(isFollowing = isFollowing, onClick = onFollow)
                    }
                }

                if (post.caption.isNotBlank()) {
                    Text(
                        text = post.caption,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (post.hashtags.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        post.hashtags.take(4).forEach { tag ->
                            Text("#$tag", style = MaterialTheme.typography.labelMedium, color = Color(0xFF38BDF8))
                        }
                    }
                }

                if (post.locationTag.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                        Text(post.locationTag, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                    }
                }

                if (post.soundTitle.isNotBlank() && isVideoLike) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                        Text(post.soundTitle, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (isVideoLike && isActive && !paused) {
                    LinearProgressIndicator(
                        progress = { playProgress },
                        color = Color(0xFF38BDF8),
                        trackColor = Color.White.copy(alpha = 0.25f),
                        modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(99.dp))
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ViewerRailButton(
                    icon = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    tint = if (isLiked) LocalVeloColors.current.rose else Color.White,
                    label = formatCompactCount(post.likesCount),
                    onClick = onLike
                )
                ViewerRailButton(
                    icon = Icons.Filled.ChatBubble,
                    tint = Color.White,
                    label = formatCompactCount(post.commentsCount),
                    onClick = onComment
                )
                ViewerRailButton(
                    icon = Icons.Filled.Repeat,
                    tint = if (isReposted) LocalVeloColors.current.cyan else Color.White,
                    label = if (post.repostsCount > 0L) formatCompactCount(post.repostsCount) else "Repost",
                    onClick = onRepost
                )
                ViewerRailButton(
                    icon = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    tint = if (isSaved) MaterialTheme.colorScheme.primary else Color.White,
                    label = if (isSaved) "Saved" else "Save",
                    onClick = onSave
                )
                ViewerRailButton(
                    icon = Icons.Filled.Share,
                    tint = Color.White,
                    label = if (post.sharesCount > 0L) formatCompactCount(post.sharesCount) else "Share",
                    onClick = onShare
                )
                if (onManage != null) {
                    ViewerRailButton(
                        icon = Icons.Filled.MoreVert,
                        tint = Color.White,
                        label = "Edit",
                        onClick = onManage
                    )
                }
            }
        }
    }
}

@Composable
private fun ViewerRailButton(
    icon: ImageVector,
    tint: Color,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.48f))
                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(3.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold)
    }
}
