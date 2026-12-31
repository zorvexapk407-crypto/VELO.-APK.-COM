package com.example.ui.components

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Post
import com.example.data.PostType
import com.example.ui.theme.LocalVeloColors
import com.google.firebase.Timestamp

data class StudioPresetMedia(
    val key: String,
    val label: String,
    val suggestedType: PostType,
    @DrawableRes val resId: Int
)

val VeloStudioPresets = listOf(
    StudioPresetMedia("img_spark_neon_city", "Neon Rain", PostType.SPARK, R.drawable.img_spark_neon_city),
    StudioPresetMedia("img_spark_kinetic_studio", "Indigo Prism", PostType.SPARK, R.drawable.img_spark_kinetic_studio),
    StudioPresetMedia("img_video_synth_stage", "Synth Stage", PostType.VIDEO, R.drawable.img_video_synth_stage),
    StudioPresetMedia("img_photo_midnight_horizon", "Observatory", PostType.PHOTO, R.drawable.img_photo_midnight_horizon)
)

@DrawableRes
fun resolveBundledDrawable(key: String): Int? = when (key) {
    "img_spark_neon_city" -> R.drawable.img_spark_neon_city
    "img_spark_kinetic_studio" -> R.drawable.img_spark_kinetic_studio
    "img_video_synth_stage" -> R.drawable.img_video_synth_stage
    "img_photo_midnight_horizon" -> R.drawable.img_photo_midnight_horizon
    else -> null
}

@Composable
fun VeloMediaImage(
    mediaKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val bundledRes = resolveBundledDrawable(mediaKey)
    val model: Any = when {
        bundledRes != null -> bundledRes
        mediaKey.startsWith("content://") || mediaKey.startsWith("file://") ||
            mediaKey.startsWith("http://") || mediaKey.startsWith("https://") -> Uri.parse(mediaKey)
        else -> R.drawable.img_photo_midnight_horizon
    }
    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun VeloGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderColor: Color = LocalVeloColors.current.glassBorder,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Column(content = content)
    }
}

@Composable
fun VeloAvatar(
    avatarKey: String,
    displayName: String,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
    ringAccent: Boolean = false
) {
    val ringModifier = if (ringAccent) {
        Modifier.border(
            width = 2.dp,
            brush = Brush.linearGradient(
                listOf(MaterialTheme.colorScheme.primary, LocalVeloColors.current.cyan)
            ),
            shape = CircleShape
        ).padding(2.dp)
    } else {
        Modifier.border(1.dp, LocalVeloColors.current.glassBorder, CircleShape)
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(ringModifier)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        VeloMediaImage(
            mediaKey = avatarKey,
            contentDescription = "$displayName avatar",
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun PostTypePill(type: PostType, modifier: Modifier = Modifier) {
    val extra = LocalVeloColors.current
    val (bg, fg, icon) = when (type) {
        PostType.SPARK -> Triple(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f), MaterialTheme.colorScheme.primary, Icons.Filled.Bolt)
        PostType.VIDEO -> Triple(extra.cyan.copy(alpha = 0.18f), extra.cyan, Icons.Filled.Movie)
        PostType.PHOTO -> Triple(extra.violet.copy(alpha = 0.18f), extra.violet, Icons.Filled.PhotoCamera)
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(99.dp))
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.45f), RoundedCornerShape(99.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(12.dp))
        Text(text = type.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = fg, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun PrivateAccountBadge(modifier: Modifier = Modifier) {
    val extra = LocalVeloColors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(99.dp))
            .background(extra.amber.copy(alpha = 0.14f))
            .border(1.dp, extra.amber.copy(alpha = 0.45f), RoundedCornerShape(99.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(Icons.Filled.Lock, contentDescription = "Private Account", tint = extra.amber, modifier = Modifier.size(12.dp))
        Text("Private", style = MaterialTheme.typography.labelSmall, color = extra.amber, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun ShimmerPostSkeleton(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlight = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val brush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(shift - 300f, 0f),
        end = Offset(shift, 220f)
    )
    VeloGlassCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(brush))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.width(120.dp).height(12.dp).clip(RoundedCornerShape(6.dp)).background(brush))
                    Box(modifier = Modifier.width(80.dp).height(10.dp).clip(RoundedCornerShape(6.dp)).background(brush))
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(14.dp)).background(brush))
            Box(modifier = Modifier.fillMaxWidth(0.75f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(brush))
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    ctaLabel: String? = null,
    onCtaClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    ctaTestTag: String = "empty_state_cta"
) {
    VeloGlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
            }
            Text(text = title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            if (ctaLabel != null && onCtaClick != null) {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onCtaClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag(ctaTestTag)
                ) {
                    Text(ctaLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun FeedPostActions(
    post: Post,
    isLiked: Boolean,
    isSaved: Boolean,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    hideLikeCount: Boolean = false,
    isReposted: Boolean = false,
    onRepost: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null
) {
    val likeColor by animateColorAsState(
        targetValue = if (isLiked) LocalVeloColors.current.rose else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "like_color"
    )
    val saveColor by animateColorAsState(
        targetValue = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "save_color"
    )
    val repostColor by animateColorAsState(
        targetValue = if (isReposted) LocalVeloColors.current.cyan else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "repost_color"
    )
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onLike, modifier = Modifier.testTag("like_post_${post.id}")) {
                Icon(
                    imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isLiked) "Unlike" else "Like",
                    tint = likeColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = if (hideLikeCount) "Like" else post.likesCount.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = onComment, modifier = Modifier.testTag("comment_post_${post.id}")) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = if (post.allowComments) "Comments" else "Comments disabled",
                    tint = if (post.allowComments) MaterialTheme.colorScheme.onSurfaceVariant else LocalVeloColors.current.textTertiary,
                    modifier = Modifier.size(21.dp)
                )
            }
            Text(
                text = if (post.allowComments) post.commentsCount.toString() else "Off",
                style = MaterialTheme.typography.labelLarge,
                color = if (post.allowComments) MaterialTheme.colorScheme.onSurface else LocalVeloColors.current.textTertiary
            )
            if (onRepost != null) {
                Spacer(Modifier.width(4.dp))
                IconButton(onClick = onRepost, modifier = Modifier.testTag("repost_post_${post.id}")) {
                    Icon(
                        imageVector = Icons.Filled.Repeat,
                        contentDescription = if (isReposted) "Remove repost" else "Repost",
                        tint = repostColor,
                        modifier = Modifier.size(21.dp)
                    )
                }
                if (post.repostsCount > 0L) {
                    Text(
                        text = post.repostsCount.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = repostColor
                    )
                }
            }
            if (onShare != null) {
                Spacer(Modifier.width(2.dp))
                IconButton(onClick = onShare, modifier = Modifier.testTag("share_post_${post.id}")) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share and more options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        IconButton(onClick = onSave, modifier = Modifier.testTag("save_post_${post.id}")) {
            Icon(
                imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                contentDescription = if (isSaved) "Remove from Saved" else "Save post",
                tint = saveColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

fun formatDuration(seconds: Long): String {
    if (seconds <= 0L) return ""
    val m = seconds / 60L
    val s = seconds % 60L
    return "%d:%02d".format(m, s)
}

fun formatRelativeTime(timestamp: Timestamp?): String {
    val secs = timestamp?.seconds ?: return "just now"
    val diff = (System.currentTimeMillis() / 1000L - secs).coerceAtLeast(0L)
    return when {
        diff < 60L -> "just now"
        diff < 3600L -> "${diff / 60L}m ago"
        diff < 86400L -> "${diff / 3600L}h ago"
        else -> "${diff / 86400L}d ago"
    }
}

@Composable
fun GlassFollowChip(
    isFollowing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "follow_button"
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(99.dp),
        color = if (isFollowing) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.primary,
        border = if (isFollowing) BorderStroke(1.dp, LocalVeloColors.current.glassBorderStrong) else null,
        modifier = modifier.testTag(testTag)
    ) {
        Text(
            text = if (isFollowing) "Following" else "Follow",
            style = MaterialTheme.typography.labelLarge,
            color = if (isFollowing) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}
