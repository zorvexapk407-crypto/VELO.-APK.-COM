package com.example.ui.screens

import android.content.Context
import androidx.core.content.edit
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Post
import com.example.data.PostType
import com.example.data.SoundTrack
import com.example.data.UserProfile
import com.example.data.VeloSoundCatalog
import com.example.ui.components.AnimatedProfileName
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassFollowChip
import com.example.ui.components.PrivateAccountBadge
import com.example.ui.components.VeloAvatar
import com.example.ui.components.VeloGlassCard
import com.example.ui.components.VeloMediaImage
import com.example.ui.components.formatDuration
import com.example.ui.theme.LocalVeloColors
import com.example.viewmodel.VeloUiState

private enum class ExploreTab(val label: String) {
    TOP("Top"),
    USERS("Users"),
    SPARKS("Sparks"),
    VIDEOS("Videos"),
    PHOTOS("Photos"),
    HASHTAGS("Hashtags"),
    SOUNDS("Sounds")
}

private const val PREFS_SEARCH = "velo_search_prefs"
private const val KEY_RECENT = "recent_searches"

@Composable
fun ExploreScreen(
    uiState: VeloUiState,
    currentUserId: String,
    onFollowUser: (UserProfile) -> Unit,
    onOpenAuthor: (String) -> Unit,
    onOpenSparks: () -> Unit,
    onOpenSound: (SoundTrack) -> Unit,
    onComment: (Post) -> Unit,
    onLike: (Post) -> Unit,
    onSeedShowcase: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PREFS_SEARCH, Context.MODE_PRIVATE) }
    var recentSearches by remember {
        mutableStateOf(
            prefs.getString(KEY_RECENT, "")
                ?.split("||")
                ?.filter { it.isNotBlank() }
                ?: emptyList()
        )
    }

    fun saveSearch(term: String) {
        val clean = term.trim()
        if (clean.isEmpty()) return
        val next = (listOf(clean) + recentSearches.filterNot { it.equals(clean, true) }).take(8)
        recentSearches = next
        prefs.edit { putString(KEY_RECENT, next.joinToString("||")) }
    }

    fun clearSearches() {
        recentSearches = emptyList()
        prefs.edit { remove(KEY_RECENT) }
    }

    var query by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(ExploreTab.TOP) }
    val needle = query.trim().lowercase().removePrefix("#").removePrefix("@")

    val matchingCreators = remember(uiState.allProfiles, needle) {
        val base = uiState.allProfiles.distinctBy { it.userId }
        if (needle.isEmpty()) base
        else base.filter {
            it.username.lowercase().contains(needle) ||
                it.displayName.lowercase().contains(needle) ||
                it.bio.lowercase().contains(needle)
        }
    }

    val matchingPosts = remember(uiState.combinedVisiblePosts, needle) {
        if (needle.isEmpty()) uiState.combinedVisiblePosts
        else uiState.combinedVisiblePosts.filter { post ->
            post.caption.lowercase().contains(needle) ||
                post.authorUsername.lowercase().contains(needle) ||
                post.soundTitle.lowercase().contains(needle) ||
                post.hashtags.any { it.lowercase().contains(needle) }
        }
    }

    val trendingSparks = remember(matchingPosts) { matchingPosts.filter { it.type == PostType.SPARK }.sortedByDescending { it.likesCount } }
    val trendingVideos = remember(matchingPosts) { matchingPosts.filter { it.type == PostType.VIDEO }.sortedByDescending { it.likesCount } }
    val trendingPhotos = remember(matchingPosts) { matchingPosts.filter { it.type == PostType.PHOTO }.sortedByDescending { it.likesCount } }

    val hashtagCounts = remember(uiState.combinedVisiblePosts, needle) {
        uiState.combinedVisiblePosts
            .flatMap { it.hashtags }
            .filter { needle.isEmpty() || it.lowercase().contains(needle) }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
    }

    val matchingSounds = remember(needle) {
        if (needle.isEmpty()) VeloSoundCatalog
        else VeloSoundCatalog.filter {
            it.title.lowercase().contains(needle) || it.artist.lowercase().contains(needle)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Explore", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search users, #tags, sounds, posts...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { saveSearch(query) }),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = LocalVeloColors.current.glassBorder
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("explore_search_input")
                )

                // Clearable Recent Searches history
                if (recentSearches.isNotEmpty() && query.isEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.History, contentDescription = null, tint = LocalVeloColors.current.textTertiary, modifier = Modifier.size(16.dp))
                                Text("Recent", style = MaterialTheme.typography.labelMedium, color = LocalVeloColors.current.textTertiary)
                            }
                            TextButton(onClick = { clearSearches() }, modifier = Modifier.testTag("clear_recent_searches")) {
                                Text("Clear", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(recentSearches.distinct(), key = { it }) { term ->
                                Surface(
                                    onClick = { query = term },
                                    shape = RoundedCornerShape(99.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, LocalVeloColors.current.glassBorder)
                                ) {
                                    Text(term, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                                }
                            }
                        }
                    }
                }

                // Filter tabs: Top / Users / Sparks / Videos / Photos / Hashtags / Sounds
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ExploreTab.entries) { tab ->
                        val active = selectedTab == tab
                        Surface(
                            onClick = { selectedTab = tab },
                            shape = RoundedCornerShape(99.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else LocalVeloColors.current.glassBorder),
                            modifier = Modifier.height(44.dp).testTag("explore_tab_${tab.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text(tab.label, style = MaterialTheme.typography.labelLarge, color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        val showUsers = selectedTab == ExploreTab.TOP || selectedTab == ExploreTab.USERS
        val showSparks = selectedTab == ExploreTab.TOP || selectedTab == ExploreTab.SPARKS
        val showVideos = selectedTab == ExploreTab.TOP || selectedTab == ExploreTab.VIDEOS
        val showPhotos = selectedTab == ExploreTab.TOP || selectedTab == ExploreTab.PHOTOS
        val showHashtags = selectedTab == ExploreTab.HASHTAGS
        val showSounds = selectedTab == ExploreTab.TOP || selectedTab == ExploreTab.SOUNDS

        if (showUsers && matchingCreators.isNotEmpty()) {
            item {
                Text("Creators", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(matchingCreators, key = { it.userId }) { creator ->
                        val isMe = creator.userId == currentUserId
                        VeloGlassCard(modifier = Modifier.width(160.dp).clickable { onOpenAuthor(creator.userId) }) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VeloAvatar(creator.avatarKey, creator.displayName, size = 52.dp, ringAccent = !creator.privateAccount)
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    AnimatedProfileName(
                                        profile = creator,
                                        style = MaterialTheme.typography.titleSmall,
                                        badgeSize = 14.dp
                                    )
                                    Text("@${creator.username}", style = MaterialTheme.typography.bodySmall, color = LocalVeloColors.current.textTertiary, maxLines = 1)
                                }
                                if (creator.privateAccount) PrivateAccountBadge()
                                if (!isMe) {
                                    GlassFollowChip(uiState.followedIds.contains(creator.userId), { onFollowUser(creator) })
                                } else {
                                    Text("You", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showSounds && matchingSounds.isNotEmpty()) {
            item {
                ExploreSectionHeader(Icons.Filled.MusicNote, "Trending Sounds", matchingSounds.size, MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    matchingSounds.forEach { sound ->
                        val count = uiState.combinedVisiblePosts.count { it.soundId == sound.id }
                        VeloGlassCard(modifier = Modifier.fillMaxWidth().clickable { onOpenSound(sound) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) { Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sound.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${sound.artist} • $count Sparks", style = MaterialTheme.typography.bodySmall, color = LocalVeloColors.current.textTertiary)
                                }
                                Text("Open", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        if (showHashtags) {
            if (hashtagCounts.isEmpty()) {
                item { EmptyStateCard(Icons.Filled.Tag, "No hashtags found", "Publish posts with #hashtags to populate trending topics.") }
            } else {
                items(hashtagCounts, key = { it.key }) { (tag, count) ->
                    VeloGlassCard(
                        modifier = Modifier.fillMaxWidth().clickable {
                            saveSearch("#$tag")
                            query = "#$tag"
                            selectedTab = ExploreTab.TOP
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Tag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("#$tag", style = MaterialTheme.typography.titleMedium)
                            }
                            Text("$count posts", style = MaterialTheme.typography.labelMedium, color = LocalVeloColors.current.textTertiary)
                        }
                    }
                }
            }
        }

        if (showSparks && trendingSparks.isNotEmpty()) {
            item {
                ExploreSectionHeader(Icons.Filled.Bolt, "Trending Sparks", trendingSparks.size, MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(trendingSparks, key = { it.id }) { post ->
                        Box(
                            modifier = Modifier
                                .width(142.dp)
                                .aspectRatio(9f / 16f)
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.dp, LocalVeloColors.current.glassBorder, RoundedCornerShape(18.dp))
                                .clickable { onOpenSparks() }
                        ) {
                            VeloMediaImage(post.mediaKey, post.caption, Modifier.fillMaxSize())
                            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.background.copy(alpha = 0.85f)))))
                            Column(modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)) {
                                Text("@${post.authorUsername}", style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                Text(post.caption, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.82f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        if (showVideos && trendingVideos.isNotEmpty()) {
            item {
                ExploreSectionHeader(Icons.Filled.Movie, "Trending Videos", trendingVideos.size, LocalVeloColors.current.cyan)
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(trendingVideos, key = { it.id }) { post ->
                        VeloGlassCard(modifier = Modifier.width(268.dp).clickable { onComment(post) }) {
                            Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
                                VeloMediaImage(post.mediaKey, post.caption, Modifier.fillMaxSize())
                                if (post.durationSec > 0L) {
                                    Box(
                                        modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).clip(RoundedCornerShape(8.dp)).background(LocalVeloColors.current.scrim).padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) { Text(formatDuration(post.durationSec), style = MaterialTheme.typography.labelSmall, color = Color.White) }
                                }
                            }
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(post.caption.ifBlank { "Untitled Video" }, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text("@${post.authorUsername}", style = MaterialTheme.typography.bodySmall, color = LocalVeloColors.current.textTertiary)
                            }
                        }
                    }
                }
            }
        }

        if (showPhotos && trendingPhotos.isNotEmpty()) {
            item {
                ExploreSectionHeader(Icons.Filled.PhotoCamera, "Trending Photos", trendingPhotos.size, LocalVeloColors.current.violet)
            }
            items(trendingPhotos.chunked(2)) { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { post ->
                        VeloGlassCard(cornerRadius = 16.dp, modifier = Modifier.weight(1f).clickable { onLike(post) }) {
                            Box(modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f)) {
                                VeloMediaImage(post.mediaKey, post.caption, Modifier.fillMaxSize())
                            }
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("@${post.authorUsername}", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                Text(post.caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        if (matchingPosts.isEmpty() && !showHashtags && !showSounds) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Search,
                    title = if (needle.isEmpty()) "Explore is ready" else "No results for \"$query\"",
                    subtitle = if (needle.isEmpty()) "Load starter Sparks, Videos & Photos to explore everything." else "Try another keyword, #tag, or sound.",
                    ctaLabel = if (needle.isEmpty()) "Load Starter Showcase" else "Clear Search",
                    onCtaClick = if (needle.isEmpty()) onSeedShowcase else { { query = "" } }
                )
            }
        }
    }
}

@Composable
private fun ExploreSectionHeader(icon: ImageVector, title: String, count: Int, accent: Color) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        }
        Text("$count", style = MaterialTheme.typography.labelLarge, color = accent)
    }
}
