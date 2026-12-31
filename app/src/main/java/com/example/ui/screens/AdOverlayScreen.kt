package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.VeloAd
import com.example.ui.components.VeloMediaImage
import kotlinx.coroutines.delay

/**
 * Full-screen App-Open Ad overlay displayed right after app open / sign-in
 * for non-verified users (or verified users who toggled ads back on).
 * Features a prominent top-right Skip button, live countdown (10s–180s),
 * Like button, CTA button, and automatic Views/Likes/Skips/Clicks tracking.
 */
@Composable
fun AppOpenAdOverlay(
    ad: VeloAd,
    isLiked: Boolean,
    onRecordView: (String) -> Unit,
    onSkip: (String) -> Unit,
    onClickCta: (String) -> Unit,
    onToggleLike: (String) -> Unit,
    onOpenVerification: () -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val totalSec = ad.clampedDurationSec
    var remainingSec by remember(ad.id) { mutableIntStateOf(totalSec) }

    LaunchedEffect(ad.id) {
        onRecordView(ad.id)
        remainingSec = totalSec
        while (remainingSec > 0) {
            delay(1000L)
            remainingSec -= 1
        }
        onFinish()
    }

    val progress by animateFloatAsState(
        targetValue = ((totalSec - remainingSec).toFloat() / totalSec.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
        label = "ad_progress"
    )

    val formattedTime = remember(remainingSec) {
        val m = remainingSec / 60
        val s = remainingSec % 60
        if (m > 0) "%d:%02d".format(m, s) else "${s}s"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050509))
            .testTag("app_open_ad_overlay")
    ) {
        VeloMediaImage(
            mediaKey = ad.mediaKey,
            contentDescription = ad.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Atmospheric readability gradients
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.72f),
                        0.3f to Color.Transparent,
                        0.6f to Color.Black.copy(alpha = 0.25f),
                        1f to Color.Black.copy(alpha = 0.88f)
                    )
                )
        )

        // Top Bar: Sponsored Tag + Countdown + Prominent Skip Button ("UPAR")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
                color = Color(0xFF6366F1),
                trackColor = Color.White.copy(alpha = 0.24f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.62f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "SPONSORED",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFBBF24)
                        )
                        Text(
                            "• $formattedTime",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }

                // Always-visible top Skip button
                Surface(
                    onClick = {
                        onSkip(ad.id)
                        onFinish()
                    },
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.testTag("app_open_ad_skip_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "Skip Ad",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0A0A0F)
                        )
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Skip Ad",
                            tint = Color(0xFF0A0A0F),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Bottom Ad Content, Counters, Like, CTA & Remove Ads with Verified
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .align(Alignment.BottomCenter),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                ad.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            if (ad.body.isNotBlank()) {
                Text(
                    ad.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFE2E8F0)
                )
            }

            // Live Views / Likes / Skips badges
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                    Text("${ad.viewsCount}", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.9f))
                }
                Surface(
                    onClick = { onToggleLike(ad.id) },
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, if (isLiked) Color(0xFFF43F5E) else Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier.testTag("app_open_ad_like_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Like ad",
                            tint = if (isLiked) Color(0xFFF43F5E) else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text("${ad.likesCount}", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        onClickCta(ad.id)
                        if (ad.ctaUrl.isNotBlank()) {
                            safeHttpUrl(ad.ctaUrl)?.let { safeUrl ->
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
                                }
                            }
                        }
                        onFinish()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1)),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("app_open_ad_cta_button")
                ) {
                    Text(ad.ctaLabel.ifBlank { "Explore" }, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }

            TextButton(
                onClick = {
                    onFinish()
                    onOpenVerification()
                },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Icon(Icons.Filled.Verified, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    "Remove ads with Verified Badge",
                    color = Color(0xFFBAE6FD),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

/**
 * Native Feed Card ad shown inside Home feed for users who see ads.
 */
@Composable
fun VeloFeedAdCard(
    ad: VeloAd,
    isLiked: Boolean,
    onRecordView: (String) -> Unit,
    onClickCta: (String) -> Unit,
    onToggleLike: (String) -> Unit,
    onOpenVerification: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(ad.id) { onRecordView(ad.id) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("feed_ad_card_${ad.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFFBBF24).copy(alpha = 0.18f)
                    ) {
                        Text(
                            "AD",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFBBF24)
                        )
                    }
                    Text(
                        ad.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = onOpenVerification) {
                    Icon(Icons.Filled.Verified, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Hide", style = MaterialTheme.typography.labelSmall, color = Color(0xFF38BDF8))
                }
            }

            VeloMediaImage(
                mediaKey = ad.mediaKey,
                contentDescription = ad.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            )

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (ad.body.isNotBlank()) {
                    Text(ad.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconButton(onClick = { onToggleLike(ad.id) }) {
                            Icon(
                                if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Like ad",
                                tint = if (isLiked) Color(0xFFF43F5E) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text("${ad.likesCount}", style = MaterialTheme.typography.labelMedium)
                        Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${ad.viewsCount}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = {
                            onClickCta(ad.id)
                            if (ad.ctaUrl.isNotBlank()) {
                                safeHttpUrl(ad.ctaUrl)?.let { safeUrl ->
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
                                    }
                                }
                            }
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(ad.ctaLabel.ifBlank { "Open" }, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

private fun safeHttpUrl(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    val lower = trimmed.lowercase()
    if (lower.startsWith("javascript:") || lower.startsWith("data:") || lower.startsWith("file:") || lower.startsWith("content:")) {
        return null
    }
    val candidate = if (lower.startsWith("http://") || lower.startsWith("https://")) trimmed else "https://$trimmed"
    return runCatching {
        val parsed = Uri.parse(candidate)
        val scheme = parsed.scheme?.lowercase()
        if ((scheme == "http" || scheme == "https") && !parsed.host.isNullOrBlank()) candidate else null
    }.getOrNull()
}
