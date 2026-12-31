package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdType
import com.example.data.AppGlobalConfig
import com.example.data.Post
import com.example.data.ProblemReport
import com.example.data.VeloAd
import com.example.ui.components.VeloMediaImage
import com.example.ui.components.persistPickedMediaLocally
import kotlin.math.roundToInt

private val AdPresetMediaKeys = listOf(
    "img_spark_neon_city",
    "img_spark_kinetic_studio",
    "img_photo_midnight_horizon",
    "img_video_aurora_trail"
)

private val AdDurationPresets = listOf(10, 15, 30, 60, 120, 180)

@Composable
fun AdminAdsManagerTab(
    ads: List<VeloAd>,
    isBusy: Boolean,
    onUpsertAd: (String?, String, String, AdType, String, String, String, Int, Boolean, () -> Unit) -> Unit,
    onToggleAdActive: (VeloAd) -> Unit,
    onDeleteAd: (String) -> Unit,
    onToast: (String) -> Unit
) {
    var showEditor by remember { mutableStateOf(false) }
    var editingAd by remember { mutableStateOf<VeloAd?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = {
                    editingAd = null
                    showEditor = true
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_create_ad_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Create New Ad (10s – 3 min)", fontWeight = FontWeight.Bold)
            }
        }

        if (ads.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "No ads yet. Create an App-Open, Banner, Feed Card, Interstitial, or Spark Promo ad to start tracking live views, likes, skips, and clicks.",
                        modifier = Modifier.padding(20.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(ads, key = { it.id }) { ad ->
            val mins = ad.clampedDurationSec / 60
            val secs = ad.clampedDurationSec % 60
            val durLabel = if (mins > 0) "${mins}m ${secs}s" else "${secs}s"

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(
                    1.dp,
                    if (ad.active) Color(0xFF34D399).copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VeloMediaImage(
                            mediaKey = ad.mediaKey,
                            contentDescription = ad.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (ad.active) Color(0xFF34D399).copy(alpha = 0.16f) else Color(0xFF94A3B8).copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        if (ad.active) "ACTIVE" else "PAUSED",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (ad.active) Color(0xFF34D399) else Color(0xFF94A3B8)
                                    )
                                }
                                Text(
                                    "${ad.typeEnum.label} • $durLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFBBF24)
                                )
                            }
                            Text(ad.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(ad.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    // Live Counters
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AdMetricChip("Views", "${ad.viewsCount}")
                        AdMetricChip("Likes", "${ad.likesCount}")
                        AdMetricChip("Skips", "${ad.skipsCount}")
                        AdMetricChip("Clicks", "${ad.clicksCount}")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onToggleAdActive(ad) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(if (ad.active) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (ad.active) "Pause" else "Activate")
                        }
                        OutlinedButton(
                            onClick = {
                                editingAd = ad
                                showEditor = true
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit")
                        }
                        IconButton(onClick = { onDeleteAd(ad.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete ad", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        AdEditorDialog(
            existing = editingAd,
            isBusy = isBusy,
            onDismiss = { showEditor = false },
            onSave = { title, body, adType, mediaKey, ctaLabel, ctaUrl, durationSec, active ->
                onUpsertAd(editingAd?.id, title, body, adType, mediaKey, ctaLabel, ctaUrl, durationSec, active) {
                    showEditor = false
                }
            },
            onToast = onToast
        )
    }
}

@Composable
private fun AdMetricChip(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdEditorDialog(
    existing: VeloAd?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, AdType, String, String, String, Int, Boolean) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var title by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var body by remember(existing?.id) { mutableStateOf(existing?.body ?: "") }
    var adType by remember(existing?.id) { mutableStateOf(existing?.typeEnum ?: AdType.APP_OPEN) }
    var mediaKey by remember(existing?.id) { mutableStateOf(existing?.mediaKey ?: AdPresetMediaKeys.first()) }
    var ctaLabel by remember(existing?.id) { mutableStateOf(existing?.ctaLabel ?: "Explore Now") }
    var ctaUrl by remember(existing?.id) { mutableStateOf(existing?.ctaUrl ?: "") }
    var durationSec by remember(existing?.id) { mutableFloatStateOf((existing?.clampedDurationSec ?: 15).toFloat()) }
    var active by remember(existing?.id) { mutableStateOf(existing?.active ?: true) }

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            mediaKey = persistPickedMediaLocally(context, uri)
            onToast("Ad creative attached")
        }
    }

    val durInt = durationSec.roundToInt().coerceIn(10, 180)
    val durText = if (durInt >= 60) "${durInt / 60}m ${durInt % 60}s ($durInt sec)" else "${durInt}s"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Create New Ad" else "Edit Ad", fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Text("Ad Type", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AdType.entries) { type ->
                            FilterChip(
                                selected = adType == type,
                                onClick = { adType = type },
                                label = { Text(type.label) }
                            )
                        }
                    }
                    Text(adType.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Ad Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("ad_title_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Ad Message / Description") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = ctaLabel,
                        onValueChange = { ctaLabel = it },
                        label = { Text("CTA Button Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = ctaUrl,
                        onValueChange = { ctaUrl = it },
                        label = { Text("Destination URL (optional)") },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Text("Duration: $durText", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Slider(
                        value = durationSec,
                        onValueChange = { durationSec = it },
                        valueRange = 10f..180f,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AdDurationPresets) { sec ->
                            FilterChip(
                                selected = durInt == sec,
                                onClick = { durationSec = sec.toFloat() },
                                label = { Text(if (sec >= 60) "${sec / 60}m" else "${sec}s") }
                            )
                        }
                    }
                }
                item {
                    Text("Ad Creative Image", style = MaterialTheme.typography.labelLarge)
                    VeloMediaImage(
                        mediaKey = mediaKey,
                        contentDescription = "Ad creative preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            pickImageLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick from Gallery")
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AdPresetMediaKeys) { key ->
                            FilterChip(
                                selected = mediaKey == key,
                                onClick = { mediaKey = key },
                                label = { Text(key.removePrefix("img_").replace("_", " ").take(12)) }
                            )
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Active Immediately", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, body, adType, mediaKey, ctaLabel, ctaUrl, durInt, active) },
                enabled = !isBusy,
                modifier = Modifier.testTag("ad_save_button")
            ) {
                Text(if (existing == null) "Publish Ad" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AdminControlsAndReportsTab(
    appConfig: AppGlobalConfig,
    allPosts: List<Post>,
    allProblemReports: List<ProblemReport>,
    allModerationReports: List<Pair<String, Map<String, Any?>>>,
    onUpdateAppConfig: (Boolean, Boolean, String) -> Unit,
    onUpdateProblemReportStatus: (String, String, String) -> Unit,
    onAdminDeletePost: (String) -> Unit,
    onDeleteModerationReport: (String) -> Unit
) {
    var adsEnabled by remember(appConfig.adsEnabled) { mutableStateOf(appConfig.adsEnabled) }
    var verifiedAdFree by remember(appConfig.verifiedAdFree) { mutableStateOf(appConfig.verifiedAdFree) }
    var easyPaisa by remember(appConfig.easyPaisaNumber) { mutableStateOf(appConfig.easyPaisaNumber) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Global Platform Config
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Global Platform Controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Ads Globally", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Master switch for App-Open & Feed ads", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = adsEnabled, onCheckedChange = { adsEnabled = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Verified Accounts Ad-Free", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Hide ads automatically for verified users", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = verifiedAdFree, onCheckedChange = { verifiedAdFree = it })
                    }
                    OutlinedTextField(
                        value = easyPaisa,
                        onValueChange = { easyPaisa = it },
                        label = { Text("EasyPaisa Payment Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onUpdateAppConfig(adsEnabled, verifiedAdFree, easyPaisa) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Global Settings", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Help & Suspension Appeals
        item {
            Text(
                "Appeals & Problem Reports (${allProblemReports.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        items(allProblemReports, key = { "${it.userId}_${it.id}" }) { report ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${report.category} • ${report.userId.take(10)}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(report.status.uppercase(), style = MaterialTheme.typography.labelSmall, color = Color(0xFFFBBF24))
                    }
                    Text(report.description, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onUpdateProblemReportStatus(report.userId, report.id, "reviewing") }) {
                            Text("Mark Reviewing")
                        }
                        TextButton(onClick = { onUpdateProblemReportStatus(report.userId, report.id, "resolved") }) {
                            Text("Resolve", color = Color(0xFF34D399))
                        }
                    }
                }
            }
        }

        // Content Moderation Reports
        if (allModerationReports.isNotEmpty()) {
            item {
                Text(
                    "Flagged Content Reports (${allModerationReports.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(allModerationReports, key = { it.first }) { (repId, data) ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${data["targetType"] ?: "item"}: ${data["targetId"] ?: ""}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("${data["reason"] ?: ""}", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { onDeleteModerationReport(repId) }) {
                            Text("Dismiss")
                        }
                    }
                }
            }
        }

        // Recent Posts Moderation
        item {
            HorizontalDivider()
            Spacer(Modifier.height(6.dp))
            Text(
                "Content Moderation (${allPosts.size} Posts)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        items(allPosts.take(25), key = { it.id }) { post ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VeloMediaImage(
                        mediaKey = post.mediaKey,
                        contentDescription = post.caption,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("@${post.authorUsername} • ${post.type.label}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(post.caption.ifBlank { "(No caption)" }, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onAdminDeletePost(post.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete post", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
