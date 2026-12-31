package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Post
import com.example.data.PostType
import com.example.data.UserProfile
import com.example.ui.components.AnimatedProfileName
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassFollowChip
import com.example.ui.components.PrivateAccountBadge
import com.example.ui.components.VeloAvatar
import com.example.ui.components.VeloRegionBadgeCrest
import com.example.ui.components.VeloFilteredMedia
import com.example.ui.components.VeloGlassCard
import com.example.ui.components.VeloMediaImage
import com.example.ui.theme.LocalVeloColors
import com.example.viewmodel.ProfileContentTab
import com.example.viewmodel.VeloUiState

@Composable
fun ProfileScreen(
    uiState: VeloUiState,
    currentUserId: String,
    isBusy: Boolean,
    viewingUserId: String? = null,
    onBack: (() -> Unit)? = null,
    onOpenSettings: () -> Unit,
    onFollowTarget: (UserProfile) -> Unit,
    onMessageTarget: (UserProfile) -> Unit,
    onBlockTarget: (UserProfile) -> Unit,
    onSaveEditProfileFull: (
        displayName: String,
        username: String,
        bio: String,
        avatarKey: String,
        coverKey: String,
        pronouns: String,
        category: String,
        website: String,
        location: String,
        dateOfBirth: String,
        gender: String,
        socialYoutube: String,
        socialInstagram: String,
        socialTiktok: String,
        socialX: String,
        onDone: () -> Unit
    ) -> Unit,
    onComment: (Post) -> Unit,
    onManagePost: ((Post) -> Unit)? = null,
    onOpenPostViewer: (title: String, posts: List<Post>, initialIndex: Int) -> Unit = { _, _, _ -> },
    onOpenCreate: () -> Unit,
    isAdmin: Boolean = false,
    onOpenVerification: () -> Unit = {},
    onOpenAdminPanel: () -> Unit = {}
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val isOwnProfile = viewingUserId == null || viewingUserId == currentUserId
    val targetProfile = remember(uiState, viewingUserId, isOwnProfile) {
        if (isOwnProfile) {
            uiState.profile ?: UserProfile(
                userId = currentUserId,
                username = "velo_creator",
                displayName = "Velo Creator",
                bio = "Creating Sparks, Videos & Photos on Velo."
            )
        } else {
            uiState.allProfiles.firstOrNull { it.userId == viewingUserId }
                ?: UserProfile(userId = viewingUserId ?: "", username = "creator", displayName = "Creator")
        }
    }

    val isFollowing = !isOwnProfile && uiState.followedIds.contains(targetProfile.userId)
    val lockedForViewer = !isOwnProfile && targetProfile.privateAccount && !isFollowing

    var selectedTab by remember { mutableStateOf(ProfileContentTab.SPARKS) }
    var selectedCollectionId by remember { mutableStateOf<String?>(null) }
    var showEditSheet by remember { mutableStateOf(false) }

    val availableTabs = if (isOwnProfile) ProfileContentTab.entries
    else listOf(ProfileContentTab.SPARKS, ProfileContentTab.VIDEOS, ProfileContentTab.PHOTOS)

    val authoredPosts = remember(uiState, targetProfile.userId, isOwnProfile) {
        val list = if (isOwnProfile) uiState.myPosts
        else uiState.publicPosts.filter { it.authorId == targetProfile.userId }
        list.sortedWith(
            compareByDescending<Post> { it.pinnedOnProfile }
                .thenByDescending { it.createdAt?.seconds ?: 0L }
                .thenByDescending { it.id }
        )
    }

    val totalProfileViews = remember(authoredPosts) {
        authoredPosts.sumOf { it.viewsCount }
    }

    val visibleItems = remember(authoredPosts, uiState.savedPosts, uiState.repostedPosts, uiState.savedCollections, selectedTab, selectedCollectionId) {
        val raw = when (selectedTab) {
            ProfileContentTab.SPARKS -> authoredPosts.filter { it.type == PostType.SPARK }
            ProfileContentTab.VIDEOS -> authoredPosts.filter { it.type == PostType.VIDEO }
            ProfileContentTab.PHOTOS -> authoredPosts.filter { it.type == PostType.PHOTO }
            ProfileContentTab.SAVED -> {
                if (selectedCollectionId == null) {
                    uiState.savedPosts
                } else {
                    val col = uiState.savedCollections.firstOrNull { it.id == selectedCollectionId }
                    if (col == null) uiState.savedPosts
                    else uiState.combinedVisiblePosts.filter { col.postIds.contains(it.id) }
                }
            }
            ProfileContentTab.REPOSTS -> uiState.repostedPosts
        }
        if (selectedTab == ProfileContentTab.SAVED || selectedTab == ProfileContentTab.REPOSTS) {
            raw.sortedByDescending { it.createdAt?.seconds ?: 0L }
        } else {
            raw
        }
    }

    val socialChips = remember(targetProfile) {
        listOfNotNull(
            targetProfile.socialYoutube.takeIf { it.isNotBlank() }?.let { "YT: $it" },
            targetProfile.socialInstagram.takeIf { it.isNotBlank() }?.let { "IG: $it" },
            targetProfile.socialTiktok.takeIf { it.isNotBlank() }?.let { "TT: $it" },
            targetProfile.socialX.takeIf { it.isNotBlank() }?.let { "X: $it" }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (onBack != null) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                    Text(
                        text = "@${targetProfile.username}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                if (isOwnProfile) {
                    IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("open_settings_button")) {
                        Icon(
                            Icons.Outlined.Settings,
                            contentDescription = "Open Settings",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                } else {
                    IconButton(onClick = { onBlockTarget(targetProfile) }, modifier = Modifier.testTag("block_user_button")) {
                        Icon(Icons.Filled.Block, contentDescription = "Block user", tint = LocalVeloColors.current.rose)
                    }
                }
            }
        }

        // Digital neon glassmorphic profile hero card with animated avatar halo & stats
        item {
            val haloTransition = rememberInfiniteTransition(label = "profile_halo")
            val haloAngle by haloTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
                label = "halo_angle"
            )
            val accentStart = if (targetProfile.isVerifiedActive) Color(targetProfile.countryEnum.primaryHex) else MaterialTheme.colorScheme.primary
            val accentEnd = if (targetProfile.isVerifiedActive) Color(targetProfile.countryEnum.secondaryHex) else LocalVeloColors.current.cyan

            VeloGlassCard(
                cornerRadius = 26.dp,
                borderColor = accentEnd.copy(alpha = 0.45f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                ) {
                    VeloMediaImage(
                        mediaKey = targetProfile.coverKey.ifBlank { "img_photo_midnight_horizon" },
                        contentDescription = "Profile cover",
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        accentStart.copy(alpha = 0.14f),
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f)
                                    )
                                )
                            )
                    )
                    // Subtle digital status chip in top-right of cover
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = Color.Black.copy(alpha = 0.56f),
                        border = BorderStroke(1.dp, accentEnd.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (targetProfile.isVerifiedActive) Color(0xFF34D399) else Color(0xFF38BDF8))
                            )
                            Text(
                                text = if (targetProfile.isVerifiedActive) "${targetProfile.countryEnum.flagEmoji} VERIFIED" else "VELO ID",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Animated rotating neon halo around avatar
                        Box(
                            modifier = Modifier.size(84.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .rotate(haloAngle)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.sweepGradient(
                                            listOf(accentStart, accentEnd, Color(0xFFE879F9), accentStart)
                                        )
                                    )
                            )
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                VeloAvatar(
                                    avatarKey = targetProfile.avatarKey,
                                    displayName = targetProfile.displayName,
                                    size = 72.dp,
                                    ringAccent = false
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f))
                                .border(1.dp, LocalVeloColors.current.glassBorder, RoundedCornerShape(16.dp))
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatColumn(formatCompactCount(authoredPosts.size.toLong()), "Posts")
                            StatColumn(formatCompactCount(targetProfile.followersCount), "Followers")
                            StatColumn(formatCompactCount(targetProfile.followingCount), "Following")
                            StatColumn(formatCompactCount(totalProfileViews), "Views")
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AnimatedProfileName(
                                profile = targetProfile,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                badgeSize = 20.dp,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (targetProfile.pronouns.isNotBlank()) {
                                Text(
                                    text = targetProfile.pronouns,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LocalVeloColors.current.textTertiary
                                )
                            }
                            if (targetProfile.privateAccount) PrivateAccountBadge()
                        }
                        if (targetProfile.isVerifiedActive) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color(targetProfile.countryEnum.primaryHex).copy(alpha = 0.14f),
                                border = BorderStroke(
                                    1.dp,
                                    Color(targetProfile.countryEnum.secondaryHex).copy(alpha = 0.45f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    VeloRegionBadgeCrest(
                                        country = targetProfile.countryEnum,
                                        size = 76.dp
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Velo Verified • ${targetProfile.countryEnum.label}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${targetProfile.countryEnum.flagEmoji} Official Region Crest • ${targetProfile.planEnum?.label ?: "Active"} • Ad-Free",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        if (targetProfile.category.isNotBlank()) {
                            Text(
                                text = targetProfile.category,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (targetProfile.bio.isNotBlank()) {
                            Text(
                                text = targetProfile.bio,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (targetProfile.location.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = LocalVeloColors.current.textTertiary, modifier = Modifier.size(14.dp))
                                    Text(targetProfile.location, style = MaterialTheme.typography.labelSmall, color = LocalVeloColors.current.textTertiary)
                                }
                            }
                            if (targetProfile.website.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Filled.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                    Text(targetProfile.website, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        if (socialChips.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                                items(socialChips) { chip ->
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, LocalVeloColors.current.glassBorder)
                                    ) {
                                        Text(chip, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                    }
                                }
                            }
                        }
                    }

                    if (isOwnProfile) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showEditSheet = true },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, LocalVeloColors.current.glassBorderStrong),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("edit_profile_button")
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Edit Profile", style = MaterialTheme.typography.labelLarge)
                                }
                                Button(
                                    onClick = onOpenVerification,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0EA5E9)),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("open_verification_button")
                                ) {
                                    Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (targetProfile.isVerifiedActive) "Verified Hub" else "Get Verified",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                            if (isAdmin) {
                                Button(
                                    onClick = onOpenAdminPanel,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFF59E0B),
                                        contentColor = Color(0xFF0A0A0F)
                                    ),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_admin_panel_button")
                                ) {
                                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Open Admin Panel", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassFollowChip(
                                isFollowing = isFollowing,
                                onClick = { onFollowTarget(targetProfile) },
                                modifier = Modifier.weight(1f),
                                testTag = "profile_follow_button"
                            )
                            OutlinedButton(
                                onClick = { onMessageTarget(targetProfile) },
                                shape = RoundedCornerShape(99.dp),
                                border = BorderStroke(1.dp, LocalVeloColors.current.glassBorderStrong),
                                modifier = Modifier.weight(1f).height(44.dp).testTag("profile_message_button")
                            ) {
                                Icon(Icons.Filled.ChatBubble, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Message", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // Separated tabs: Sparks, Videos, Photos, Saved, Reposts
        item {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(1.dp, LocalVeloColors.current.glassBorder, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(availableTabs, key = { it.name }) { tab ->
                    val active = selectedTab == tab
                    Surface(
                        onClick = { selectedTab = tab },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("profile_tab_${tab.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 13.dp)
                        ) {
                            Icon(
                                imageVector = when (tab) {
                                    ProfileContentTab.SPARKS -> Icons.Filled.Bolt
                                    ProfileContentTab.VIDEOS -> Icons.Filled.Movie
                                    ProfileContentTab.PHOTOS -> Icons.Filled.PhotoCamera
                                    ProfileContentTab.SAVED -> Icons.Filled.Bookmark
                                    ProfileContentTab.REPOSTS -> Icons.Filled.Repeat
                                },
                                contentDescription = tab.label,
                                tint = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        if (isOwnProfile && selectedTab == ProfileContentTab.SAVED && uiState.savedCollections.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Surface(
                            onClick = { selectedCollectionId = null },
                            shape = RoundedCornerShape(99.dp),
                            color = if (selectedCollectionId == null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text(
                                    "All Saved",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selectedCollectionId == null) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    items(uiState.savedCollections, key = { it.id }) { col ->
                        val active = selectedCollectionId == col.id
                        Surface(
                            onClick = { selectedCollectionId = col.id },
                            shape = RoundedCornerShape(99.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else LocalVeloColors.current.glassBorder),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text(
                                    "${col.name} (${col.postIds.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        if (lockedForViewer) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Lock,
                    title = "This account is Private",
                    subtitle = "Follow @${targetProfile.username} to request access to their Sparks, Videos, and Photos."
                )
            }
        } else if (visibleItems.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = when (selectedTab) {
                        ProfileContentTab.SPARKS -> Icons.Filled.Bolt
                        ProfileContentTab.VIDEOS -> Icons.Filled.Movie
                        ProfileContentTab.PHOTOS -> Icons.Filled.PhotoCamera
                        ProfileContentTab.SAVED -> Icons.Filled.Bookmark
                        ProfileContentTab.REPOSTS -> Icons.Filled.Repeat
                    },
                    title = "No ${selectedTab.label} yet",
                    subtitle = when (selectedTab) {
                        ProfileContentTab.SAVED -> "Bookmark any Spark, Video, or Photo to keep it here or inside a collection."
                        ProfileContentTab.REPOSTS -> "Tap Repost on any post to share it onto your profile."
                        else -> "Published ${selectedTab.label.lowercase()} will appear in this dedicated tab."
                    },
                    ctaLabel = if (isOwnProfile && selectedTab != ProfileContentTab.SAVED && selectedTab != ProfileContentTab.REPOSTS) "Create ${selectedTab.label.removeSuffix("s")}" else null,
                    onCtaClick = if (isOwnProfile && selectedTab != ProfileContentTab.SAVED && selectedTab != ProfileContentTab.REPOSTS) onOpenCreate else null
                )
            }
        } else {
            // Ordered 3-column Instagram-style grid with live view count badges
            val aspect = when (selectedTab) {
                ProfileContentTab.SPARKS, ProfileContentTab.VIDEOS -> 0.72f
                else -> 1f
            }
            val viewerTitle = "@${targetProfile.username} • ${selectedTab.label}"
            val rows = visibleItems.chunked(3)
            items(rows.size) { rowIndex ->
                val row = rows[rowIndex]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    row.forEachIndexed { colIndex, post ->
                        val globalIndex = rowIndex * 3 + colIndex
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(aspect)
                                .clip(RoundedCornerShape(8.dp))
                                .border(
                                    0.7.dp,
                                    if (post.pinnedOnProfile) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                    else LocalVeloColors.current.glassBorder,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    onOpenPostViewer(viewerTitle, visibleItems, globalIndex)
                                }
                                .testTag("profile_grid_item_${post.id}")
                        ) {
                            VeloFilteredMedia(
                                post.mediaKey,
                                post.editOptions,
                                post.caption,
                                Modifier.fillMaxSize(),
                                showOverlays = false
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0f to Color.Black.copy(alpha = 0.25f),
                                            0.5f to Color.Transparent,
                                            1f to Color.Black.copy(alpha = 0.78f)
                                        )
                                    )
                            )

                            // Top-left pin or repost badge
                            if (selectedTab == ProfileContentTab.REPOSTS) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(5.dp)
                                        .clip(CircleShape)
                                        .background(LocalVeloColors.current.cyan.copy(alpha = 0.9f))
                                        .padding(4.dp)
                                ) {
                                    Icon(Icons.Filled.Repeat, contentDescription = "Reposted", tint = Color.Black, modifier = Modifier.size(11.dp))
                                }
                            } else if (post.pinnedOnProfile) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(5.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                        .padding(4.dp)
                                ) {
                                    Icon(Icons.Filled.PushPin, contentDescription = "Pinned", tint = Color.White, modifier = Modifier.size(11.dp))
                                }
                            }

                            // Top-right media type indicator (Reels / Spark / Video icon)
                            Icon(
                                imageVector = when (post.type) {
                                    PostType.SPARK -> Icons.Filled.Bolt
                                    PostType.VIDEO -> Icons.Filled.Movie
                                    PostType.PHOTO -> Icons.Filled.PhotoCamera
                                },
                                contentDescription = post.type.label,
                                tint = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(15.dp)
                            )

                            // Bottom-left view count overlay (Instagram Reels style: ▶ 1.2K)
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = if (post.type == PostType.PHOTO) Icons.Filled.Visibility else Icons.Filled.PlayArrow,
                                    contentDescription = "Views",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = formatCompactCount(post.viewsCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    repeat(3 - row.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (showEditSheet) {
        EditProfileSheet(
            profile = targetProfile,
            isBusy = isBusy,
            onDismiss = { showEditSheet = false },
            onSave = { dn, un, bio, av, cov, pr, cat, web, loc, dob, gen, yt, ig, tt, x ->
                onSaveEditProfileFull(dn, un, bio, av, cov, pr, cat, web, loc, dob, gen, yt, ig, tt, x) {
                    showEditSheet = false
                }
            }
        )
    }
}

@Composable
private fun StatColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = LocalVeloColors.current.textTertiary)
    }
}
