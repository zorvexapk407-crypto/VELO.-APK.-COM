package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Post
import com.example.data.PostType
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FeedPostActions
import com.example.data.VeloAd
import com.example.data.UserProfile
import com.example.ui.components.AnimatedProfileName
import com.example.ui.components.GlassFollowChip
import com.example.ui.components.PostTypePill
import com.example.ui.components.PrivateAccountBadge
import com.example.ui.components.ShimmerPostSkeleton
import com.example.ui.components.VeloAvatar
import com.example.ui.components.VeloGlassCard
import com.example.ui.components.VeloMediaImage
import com.example.ui.components.formatDuration
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.LocalVeloColors
import com.example.viewmodel.HomeFeedTab
import com.example.viewmodel.HomeFilter
import com.example.viewmodel.VeloUiState
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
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
    onOpenOriginalPost: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenInbox: () -> Unit,
    onOpenCreateStory: () -> Unit,
    onOpenStoryGroup: (Int) -> Unit,
    onNavigateExplore: () -> Unit,
    onNavigateSparks: () -> Unit,
    onSeedShowcase: () -> Unit,
    feedAds: List<VeloAd> = emptyList(),
    myAdLikes: Set<String> = emptySet(),
    onAdView: (String) -> Unit = {},
    onAdClick: (String) -> Unit = {},
    onAdLike: (String) -> Unit = {},
    onOpenVerification: () -> Unit = {},
    onOpenPostViewer: (title: String, posts: List<Post>, initialIndex: Int) -> Unit = { _, _, _ -> }
) {
    var selectedTab by remember { mutableStateOf(HomeFeedTab.FOR_YOU) }
    var selectedFilter by remember { mutableStateOf(HomeFilter.ALL) }
    val unreadDmCount = remember(uiState.conversations, currentUserId) {
        uiState.unreadDmCount(currentUserId)
    }

    val filteredPosts = remember(uiState, selectedTab, selectedFilter) {
        val source = when (selectedTab) {
            HomeFeedTab.FOR_YOU -> uiState.homeFeedPosts
            // STRICTLY posts from users in the follows collection for the current user
            HomeFeedTab.FOLLOWING -> uiState.homeFeedPosts.filter { uiState.followedIds.contains(it.authorId) }
        }
        when (selectedFilter) {
            HomeFilter.ALL -> source
            HomeFilter.PHOTOS -> source.filter { it.type == PostType.PHOTO }
            HomeFilter.VIDEOS -> source.filter { it.type == PostType.VIDEO }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Velo",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (uiState.settings.dataSaver) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(LocalVeloColors.current.amber.copy(alpha = 0.16f))
                                    .border(1.dp, LocalVeloColors.current.amber.copy(alpha = 0.4f), RoundedCornerShape(99.dp))
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.DataSaverOn, contentDescription = "Data Saver active", tint = LocalVeloColors.current.amber, modifier = Modifier.size(14.dp))
                                Text("Saver", style = MaterialTheme.typography.labelSmall, color = LocalVeloColors.current.amber)
                            }
                        }
                        // Activity / Notifications bell with unread badge
                        Box {
                            IconButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier.testTag("home_notifications_button")
                            ) {
                                Icon(
                                    imageVector = if (uiState.unreadNotificationsCount > 0) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                                    contentDescription = "Notifications",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                            if (uiState.unreadNotificationsCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = (-6).dp, y = 6.dp)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(LocalVeloColors.current.rose),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = uiState.unreadNotificationsCount.coerceAtMost(9).toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        // Inbox / Direct Messages button with unread badge
                        Box {
                            IconButton(
                                onClick = onOpenInbox,
                                modifier = Modifier.testTag("home_inbox_button")
                            ) {
                                Icon(
                                    imageVector = if (unreadDmCount > 0) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = "Direct Messages Inbox",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            if (unreadDmCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = (-6).dp, y = 6.dp)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = unreadDmCount.coerceAtMost(9).toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Surface(
                            onClick = onNavigateSparks,
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("home_jump_sparks")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text("Sparks", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                }

                // Instagram/Facebook-style horizontal Stories Bar
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("home_stories_bar")
                ) {
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clickable(onClick = onOpenCreateStory)
                                .testTag("story_create_bubble")
                        ) {
                            Box(modifier = Modifier.size(64.dp)) {
                                VeloAvatar(
                                    avatarKey = uiState.profile?.avatarKey ?: "img_spark_kinetic_studio",
                                    displayName = uiState.profile?.displayName ?: "You",
                                    size = 64.dp,
                                    ringAccent = false
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                        .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Add Story", tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                            Text(
                                text = "Your Story",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                    itemsIndexed(uiState.storyGroups, key = { _, g -> g.authorId }) { idx, group ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clickable { onOpenStoryGroup(idx) }
                                .testTag("story_bubble_${group.authorId}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primary,
                                                LocalVeloColors.current.cyan,
                                                LocalVeloColors.current.violet
                                            )
                                        )
                                    )
                                    .padding(2.5.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.background)
                                    .padding(2.dp)
                            ) {
                                VeloAvatar(
                                    avatarKey = group.authorAvatarKey,
                                    displayName = group.authorDisplayName,
                                    size = 58.dp,
                                    ringAccent = false
                                )
                            }
                            Text(
                                text = if (group.authorId == currentUserId) "My Story" else group.authorUsername.take(10),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Segmented For You / Following toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .border(1.dp, LocalVeloColors.current.glassBorder, RoundedCornerShape(16.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HomeFeedTab.entries.forEach { tab ->
                        val active = selectedTab == tab
                        Surface(
                            onClick = { selectedTab = tab },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("home_tab_${tab.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Filter pills: All / Photos / Videos (Sparks stay strictly separated!)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomeFilter.entries.forEach { filter ->
                        val active = selectedFilter == filter
                        Surface(
                            onClick = { selectedFilter = filter },
                            shape = RoundedCornerShape(99.dp),
                            color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.onSurface else LocalVeloColors.current.glassBorder
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_filter_${filter.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 18.dp)
                            ) {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        if (uiState.errorMessage != null) {
            item {
                VeloGlassCard(borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.5f)) {
                    Text(
                        text = uiState.errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        if (uiState.isLoading) {
            items(2) { ShimmerPostSkeleton() }
        } else if (filteredPosts.isEmpty()) {
            item {
                if (selectedTab == HomeFeedTab.FOLLOWING && uiState.followedIds.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Filled.Group,
                        title = "No one followed yet",
                        subtitle = "Your Following feed only shows Photos and Videos from creators you follow.",
                        ctaLabel = "Discover Creators",
                        onCtaClick = onNavigateExplore,
                        ctaTestTag = "following_empty_explore_cta"
                    )
                } else if (selectedTab == HomeFeedTab.FOLLOWING) {
                    EmptyStateCard(
                        icon = Icons.Filled.Explore,
                        title = "Nothing new from followed creators",
                        subtitle = "Try switching filters or discover more Videos and Photos in Explore.",
                        ctaLabel = "Browse Explore",
                        onCtaClick = onNavigateExplore
                    )
                } else {
                    EmptyStateCard(
                        icon = Icons.Outlined.AutoAwesome,
                        title = "Your feed is quiet",
                        subtitle = "Publish your first Photo or Video, or load Velo's starter showcase pack right into your feed.",
                        ctaLabel = "Load Starter Showcase",
                        onCtaClick = onSeedShowcase,
                        ctaTestTag = "seed_showcase_button"
                    )
                }
            }
        } else {
            items(filteredPosts.size, key = { filteredPosts[it].id }) { idx ->
                val post = filteredPosts[idx]
                HomeFeedPostCard(
                    post = post,
                    authorProfile = uiState.profileById[post.authorId],
                    isMine = post.authorId == currentUserId,
                    isFollowing = uiState.followedIds.contains(post.authorId),
                    isLiked = uiState.likedPostIds.contains(post.id),
                    isSaved = uiState.savedPostIds.contains(post.id),
                    isReposted = uiState.repostedPostIds.contains(post.id),
                    dataSaver = uiState.settings.dataSaver,
                    hideLikeCountsGlobal = uiState.settings.hideLikeCountsDefault,
                    onLike = { onLike(post) },
                    onSave = { onSave(post.id) },
                    onRepost = { onRepost(post) },
                    onShare = { onShare(post) },
                    onManage = { onManagePost(post) },
                    onComment = { onComment(post) },
                    onFollow = { onFollowAuthor(post.authorId, post.authorUsername) },
                    onOpenAuthor = { onOpenAuthor(post.authorId) },
                    onOpenOriginalPost = { onOpenOriginalPost(post.duetOfPostId) },
                    onOpenViewer = { onOpenPostViewer("Home Feed", filteredPosts, idx) }
                )
                if (feedAds.isNotEmpty() && (idx + 1) % 3 == 0) {
                    val ad = feedAds[((idx + 1) / 3 - 1) % feedAds.size]
                    Spacer(Modifier.height(14.dp))
                    VeloFeedAdCard(
                        ad = ad,
                        isLiked = myAdLikes.contains(ad.id),
                        onRecordView = onAdView,
                        onClickCta = onAdClick,
                        onToggleLike = onAdLike,
                        onOpenVerification = onOpenVerification
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeFeedPostCard(
    post: Post,
    authorProfile: UserProfile?,
    isMine: Boolean,
    isFollowing: Boolean,
    isLiked: Boolean,
    isSaved: Boolean,
    isReposted: Boolean,
    dataSaver: Boolean,
    hideLikeCountsGlobal: Boolean,
    onLike: () -> Unit,
    onSave: () -> Unit,
    onRepost: () -> Unit,
    onShare: () -> Unit,
    onManage: () -> Unit,
    onComment: () -> Unit,
    onFollow: () -> Unit,
    onOpenAuthor: () -> Unit,
    onOpenOriginalPost: () -> Unit,
    onOpenViewer: () -> Unit = {}
) {
    val isVideo = post.type == PostType.VIDEO
    var showHeartBurst by remember { mutableStateOf(false) }

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(750)
            showHeartBurst = false
        }
    }

    VeloGlassCard(modifier = Modifier.fillMaxWidth()) {
        // Author header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenAuthor)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                VeloAvatar(
                    avatarKey = post.authorAvatarKey,
                    displayName = post.authorDisplayName,
                    size = 40.dp,
                    ringAccent = isVideo
                )
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AnimatedProfileName(
                            profile = authorProfile,
                            fallbackName = post.authorDisplayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            badgeSize = 17.dp,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (post.authorPrivate) PrivateAccountBadge()
                        if (post.pinnedOnProfile) {
                            Icon(
                                Icons.Filled.PushPin,
                                contentDescription = "Pinned post",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = "@${post.authorUsername} • ${formatRelativeTime(post.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalVeloColors.current.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!isMine) {
                GlassFollowChip(isFollowing = isFollowing, onClick = onFollow)
            } else {
                IconButton(onClick = onManage, modifier = Modifier.testTag("manage_post_${post.id}")) {
                    Icon(
                        Icons.Filled.MoreVert,
                        contentDescription = "Manage post",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Media canvas with double-tap to Like + floating heart burst
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .aspectRatio(if (isVideo) 16f / 9f else 4f / 3f)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .pointerInput(post.id, isLiked) {
                    detectTapGestures(
                        onTap = { onOpenViewer() },
                        onDoubleTap = {
                            showHeartBurst = true
                            if (!isLiked) onLike()
                        }
                    )
                }
        ) {
            com.example.ui.components.VeloFilteredMedia(
                mediaKey = post.mediaKey,
                edit = post.editOptions,
                contentDescription = post.caption.ifBlank { post.type.label },
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Transparent, MaterialTheme.colorScheme.background.copy(alpha = 0.65f))
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PostTypePill(post.type)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(LocalVeloColors.current.scrim)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (dataSaver && isVideo) "SD • Saver" else post.mediaQuality,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (isVideo) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(LocalVeloColors.current.scrim)
                        .border(1.5.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (dataSaver) Icons.Filled.DataSaverOn else Icons.Filled.PlayArrow,
                        contentDescription = if (dataSaver) "Autoplay paused by Data Saver" else "Play video",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                if (post.durationSec > 0L) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(LocalVeloColors.current.scrim)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = formatDuration(post.durationSec),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }

            // Live view count badge (matches Profile & Sparks)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(LocalVeloColors.current.scrim)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Views",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "${formatCompactCount(post.viewsCount)} views",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showHeartBurst,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Icon(
                    Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = LocalVeloColors.current.rose,
                    modifier = Modifier.size(84.dp)
                )
            }
        }

        // Caption, Duet badge, hashtags
        Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp)) {
            if (post.hasDuetOrigin) {
                Row(
                    modifier = Modifier
                        .padding(bottom = 6.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .clickable(onClick = onOpenOriginalPost)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.Repeat, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                    Text(
                        text = "Duet with @${post.duetOfUsername}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            if (post.caption.isNotBlank()) {
                Text(
                    text = post.caption,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (post.locationTag.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = LocalVeloColors.current.textTertiary, modifier = Modifier.size(13.dp))
                    Text(post.locationTag, style = MaterialTheme.typography.labelSmall, color = LocalVeloColors.current.textTertiary)
                }
            }
            if (post.hashtags.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    post.hashtags.take(4).forEach { tag ->
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        FeedPostActions(
            post = post,
            isLiked = isLiked,
            isSaved = isSaved,
            onLike = onLike,
            onComment = onComment,
            onSave = onSave,
            hideLikeCount = post.hideLikeCount || hideLikeCountsGlobal,
            isReposted = isReposted,
            onRepost = onRepost,
            onShare = onShare,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
        )
    }
}
