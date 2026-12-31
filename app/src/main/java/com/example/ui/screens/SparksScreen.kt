package com.example.ui.screens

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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Post
import com.example.data.SoundTrack
import com.example.data.UserProfile
import com.example.data.resolveSoundTrack
import com.example.ui.components.AnimatedProfileName
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassFollowChip
import com.example.ui.components.PrivateAccountBadge
import com.example.ui.components.VeloAvatar
import com.example.ui.components.VeloMediaImage
import com.example.ui.components.formatDuration
import com.example.ui.theme.LocalVeloColors
import com.example.viewmodel.VeloUiState
import kotlinx.coroutines.delay

@Composable
fun SparksScreen(
    uiState: VeloUiState,
    currentUserId: String,
    onLike: (Post) -> Unit,
    onSave: (String) -> Unit,
    onRepost: (Post) -> Unit,
    onShare: (Post) -> Unit,
    onManagePost: (Post) -> Unit,
    onComment: (Post) -> Unit,
    onFollowAuthor: (String, String) -> Unit,
    onOpenAuthor: (String) -> Unit,
    onOpenSound: (SoundTrack) -> Unit,
    onOpenOriginalPost: (String) -> Unit,
    onOpenCreate: () -> Unit,
    onSeedShowcase: () -> Unit,
    onPostViewed: (String) -> Unit = {}
) {
    val allSparks = uiState.sparksFeed
    var selectedTab by remember { mutableStateOf(com.example.viewmodel.SparksFeedTab.FOR_YOU) }
    val sparks = remember(allSparks, selectedTab, uiState.followedIds) {
        when (selectedTab) {
            com.example.viewmodel.SparksFeedTab.FOR_YOU -> allSparks
            com.example.viewmodel.SparksFeedTab.FOLLOWING -> allSparks.filter { uiState.followedIds.contains(it.authorId) }
        }
    }
    var isMuted by remember { mutableStateOf(false) }
    val dataSaver = uiState.settings.dataSaver

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (sparks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (selectedTab == com.example.viewmodel.SparksFeedTab.FOLLOWING) {
                    EmptyStateCard(
                        icon = Icons.Filled.Bolt,
                        title = "No Sparks from Following",
                        subtitle = if (uiState.followedIds.isEmpty()) {
                            "Follow creators to see their latest 9:16 Sparks right here."
                        } else {
                            "Creators you follow haven't posted Sparks yet. Explore For You or create one!"
                        },
                        ctaLabel = "Switch to For You",
                        onCtaClick = { selectedTab = com.example.viewmodel.SparksFeedTab.FOR_YOU },
                        ctaTestTag = "sparks_following_empty_cta"
                    )
                } else {
                    EmptyStateCard(
                        icon = Icons.Filled.Bolt,
                        title = "No Sparks yet",
                        subtitle = "Sparks are vertical 9:16 stories built for quick motion. Create a Spark or load starter content.",
                        ctaLabel = "Load Starter Sparks",
                        onCtaClick = onSeedShowcase,
                        ctaTestTag = "sparks_seed_button"
                    )
                }
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { sparks.size })

            LaunchedEffect(pagerState.currentPage, sparks) {
                sparks.getOrNull(pagerState.currentPage)?.let { current ->
                    onPostViewed(current.id)
                }
            }

            VerticalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("sparks_vertical_pager")
            ) { page ->
                val post = sparks[page]
                val isLiked = uiState.likedPostIds.contains(post.id)
                val isSaved = uiState.savedPostIds.contains(post.id)
                val isReposted = uiState.repostedPostIds.contains(post.id)
                val isFollowing = uiState.followedIds.contains(post.authorId)
                val isMine = post.authorId == currentUserId

                SparkPage(
                    post = post,
                    isActive = pagerState.currentPage == page,
                    isMine = isMine,
                    isFollowing = isFollowing,
                    isLiked = isLiked,
                    isSaved = isSaved,
                    isReposted = isReposted,
                    isMuted = isMuted,
                    dataSaver = dataSaver,
                    autoplayVideos = uiState.settings.autoplayVideos,
                    reduceMotion = uiState.settings.reduceMotion,
                    showCaptions = uiState.settings.captionsDefault,
                    hideLikeCountsGlobal = uiState.settings.hideLikeCountsDefault,
                    onToggleMute = { isMuted = !isMuted },
                    onLike = { onLike(post) },
                    onSave = { onSave(post.id) },
                    onRepost = { onRepost(post) },
                    onShare = { onShare(post) },
                    onManage = { onManagePost(post) },
                    onComment = { onComment(post) },
                    onFollow = { onFollowAuthor(post.authorId, post.authorUsername) },
                    onOpenAuthor = { onOpenAuthor(post.authorId) },
                    onOpenSound = { onOpenSound(resolveSoundTrack(post.soundId, post.soundTitle)) },
                    authorProfile = uiState.profileById[post.authorId],
                    onOpenOriginalPost = { onOpenOriginalPost(post.duetOfPostId) }
                )
            }
        }

        // Floating top tabs: For You / Following + Mute toggle
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(LocalVeloColors.current.scrim)
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(99.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                com.example.viewmodel.SparksFeedTab.entries.forEach { tab ->
                    val active = selectedTab == tab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (active) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { selectedTab = tab }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("sparks_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) Color.White else Color.White.copy(alpha = 0.78f)
                        )
                    }
                }
            }

            IconButton(
                onClick = { isMuted = !isMuted },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(LocalVeloColors.current.scrim)
                    .testTag("sparks_mute_toggle")
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isMuted) "Unmute Spark" else "Mute Spark",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun SparkPage(
    post: Post,
    isActive: Boolean,
    isMine: Boolean,
    isFollowing: Boolean,
    isLiked: Boolean,
    isSaved: Boolean,
    isReposted: Boolean,
    isMuted: Boolean,
    dataSaver: Boolean,
    autoplayVideos: Boolean,
    reduceMotion: Boolean,
    showCaptions: Boolean,
    hideLikeCountsGlobal: Boolean,
    onToggleMute: () -> Unit,
    onLike: () -> Unit,
    onSave: () -> Unit,
    onRepost: () -> Unit,
    onShare: () -> Unit,
    onManage: () -> Unit,
    onComment: () -> Unit,
    onFollow: () -> Unit,
    onOpenAuthor: () -> Unit,
    onOpenSound: () -> Unit,
    onOpenOriginalPost: () -> Unit,
    authorProfile: UserProfile? = null
) {
    var manualPlaying by remember(post.id, dataSaver, autoplayVideos) { mutableStateOf(!dataSaver && autoplayVideos) }
    var showHeartBurst by remember { mutableStateOf(false) }

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(750)
            showHeartBurst = false
        }
    }

    val motion = rememberInfiniteTransition(label = "spark_motion")
    val zoom by motion.animateFloat(
        initialValue = 1.0f,
        targetValue = if (reduceMotion) 1.0f else 1.07f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
        label = "spark_zoom"
    )
    val discAngle by motion.animateFloat(
        initialValue = 0f,
        targetValue = if (reduceMotion) 0f else 360f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Restart),
        label = "spark_disc_spin"
    )
    val playProgress by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(((post.durationSec.takeIf { it > 0 } ?: 18L) * 1000L).toInt().coerceIn(5000, 30000), easing = LinearEasing),
            RepeatMode.Restart
        ),
        label = "spark_progress"
    )
    val effectivelyPlaying = isActive && manualPlaying
    val soundTrack = remember(post.soundId, post.soundTitle) {
        resolveSoundTrack(post.soundId, post.soundTitle)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(post.id, isLiked) {
                detectTapGestures(
                    onDoubleTap = {
                        showHeartBurst = true
                        if (!isLiked) onLike()
                    },
                    onTap = {
                        manualPlaying = !manualPlaying
                    }
                )
            }
    ) {
        com.example.ui.components.VeloFilteredMedia(
            mediaKey = post.mediaKey,
            edit = post.editOptions,
            contentDescription = post.caption.ifBlank { "Spark video" },
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val scale = if (effectivelyPlaying && !reduceMotion) zoom else 1.0f
                    scaleX = scale
                    scaleY = scale
                }
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                            Color.Transparent,
                            Color.Transparent,
                            MaterialTheme.colorScheme.background.copy(alpha = 0.9f)
                        )
                    )
                )
        )

        // Secondary badges below floating For You / Following tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 70.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (dataSaver) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(LocalVeloColors.current.amber.copy(alpha = 0.22f))
                            .border(1.dp, LocalVeloColors.current.amber.copy(alpha = 0.55f), RoundedCornerShape(99.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.DataSaverOn, contentDescription = "Data Saver active", tint = LocalVeloColors.current.amber, modifier = Modifier.size(14.dp))
                        Text("Saver • Tap to play", style = MaterialTheme.typography.labelSmall, color = LocalVeloColors.current.amber)
                    }
                }
                if (showCaptions) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(LocalVeloColors.current.scrim)
                            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(99.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("CC", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (isMine) {
                IconButton(
                    onClick = onManage,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(LocalVeloColors.current.scrim)
                        .testTag("spark_manage_${post.id}")
                ) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Manage Spark", tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
        }

        AnimatedVisibility(
            visible = !manualPlaying,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(LocalVeloColors.current.scrim)
                    .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (dataSaver) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = if (dataSaver) "Tap to preview Spark" else "Paused",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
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
                modifier = Modifier.size(96.dp)
            )
        }

        // Bottom metadata & right vertical action rail
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, bottom = 104.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (post.hasDuetOrigin) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.85f))
                            .clickable(onClick = onOpenOriginalPost)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Repeat, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                        Text(
                            text = "Duet with @${post.duetOfUsername}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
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
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AnimatedProfileName(
                                name = "@${post.authorUsername}",
                                animationStyle = authorProfile?.activeAnimation ?: com.example.data.NameAnimationStyle.NONE,
                                isVerified = authorProfile?.isVerifiedActive == true,
                                verifiedCountry = authorProfile?.countryEnum ?: com.example.data.VerifiedCountry.GLOBAL,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                badgeSize = 18.dp
                            )
                            if (post.authorPrivate) PrivateAccountBadge()
                        }
                        Text(
                            text = buildString {
                                append("▶ ${formatCompactCount(post.viewsCount)} views")
                                if (post.durationSec > 0L) append(" • ${formatDuration(post.durationSec)}")
                                append(" • ${if (dataSaver) "SD preview" else post.mediaQuality}")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.84f)
                        )
                    }
                    if (!isMine) {
                        GlassFollowChip(isFollowing = isFollowing, onClick = onFollow, testTag = "spark_follow_${post.id}")
                    }
                }
                if (post.caption.isNotBlank()) {
                    Text(
                        text = post.caption,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (post.hashtags.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        post.hashtags.take(4).forEach { tag ->
                            Text("#$tag", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                // Clickable Sound pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(LocalVeloColors.current.scrim)
                        .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(99.dp))
                        .clickable(onClick = onOpenSound)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("spark_sound_label_${post.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                    Text(
                        text = "${soundTrack.title} • ${soundTrack.artist}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (effectivelyPlaying) {
                    Spacer(Modifier.height(2.dp))
                    LinearProgressIndicator(
                        progress = { playProgress },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.White.copy(alpha = 0.25f),
                        modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(99.dp))
                    )
                }
            }

            // Right rail actions + rotating audio disc
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SparkRailAction(
                    icon = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    tint = if (isLiked) LocalVeloColors.current.rose else Color.White,
                    label = if (post.hideLikeCount || hideLikeCountsGlobal) "Like" else post.likesCount.toString(),
                    contentDescription = if (isLiked) "Unlike Spark" else "Like Spark",
                    onClick = onLike,
                    testTag = "spark_like_${post.id}"
                )
                SparkRailAction(
                    icon = Icons.Filled.ChatBubble,
                    tint = if (post.allowComments) Color.White else Color.White.copy(alpha = 0.55f),
                    label = if (post.allowComments) post.commentsCount.toString() else "Off",
                    contentDescription = "Comments",
                    onClick = onComment,
                    testTag = "spark_comment_${post.id}"
                )
                SparkRailAction(
                    icon = Icons.Filled.Repeat,
                    tint = if (isReposted) LocalVeloColors.current.cyan else Color.White,
                    label = if (post.repostsCount > 0L) post.repostsCount.toString() else "Repost",
                    contentDescription = if (isReposted) "Remove repost" else "Repost Spark",
                    onClick = onRepost,
                    testTag = "spark_repost_${post.id}"
                )
                SparkRailAction(
                    icon = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    tint = if (isSaved) MaterialTheme.colorScheme.primary else Color.White,
                    label = if (isSaved) "Saved" else "Save",
                    contentDescription = "Save Spark",
                    onClick = onSave,
                    testTag = "spark_save_${post.id}"
                )
                SparkRailAction(
                    icon = Icons.Outlined.Share,
                    tint = Color.White,
                    label = if (post.sharesCount > 0L) post.sharesCount.toString() else "Share",
                    contentDescription = "Share or Duet Spark",
                    onClick = onShare,
                    testTag = "spark_share_${post.id}"
                )
                // Rotating vinyl disc opening the Sound page
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(onClick = onOpenSound)
                        .testTag("spark_sound_disc_${post.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .graphicsLayer { rotationZ = if (effectivelyPlaying && !isMuted) discAngle else 0f }
                            .clip(CircleShape)
                            .background(
                                Brush.sweepGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.surfaceContainerLowest,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                        MaterialTheme.colorScheme.surfaceContainerLowest,
                                        LocalVeloColors.current.cyan.copy(alpha = 0.55f),
                                        MaterialTheme.colorScheme.surfaceContainerLowest
                                    )
                                )
                            )
                            .border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SparkRailAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .clip(CircleShape)
                .background(LocalVeloColors.current.scrim)
                .testTag(testTag)
        ) {
            Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(22.dp))
        }
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}
