package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Sd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PostType
import com.example.data.SoundTrack
import com.example.data.VeloSoundCatalog
import com.example.ui.components.VeloMediaImage
import com.example.ui.components.VeloStudioPresets
import com.example.ui.theme.LocalVeloColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePostSheet(
    hdUploadEnabled: Boolean,
    isBusy: Boolean,
    initialType: PostType = PostType.SPARK,
    initialSound: SoundTrack = VeloSoundCatalog.first(),
    onDismiss: () -> Unit,
    onPublish: (PostType, String, String, Long, SoundTrack, Boolean, Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedType by remember(initialType) { mutableStateOf(initialType) }
    var selectedMediaKey by remember(initialType) {
        mutableStateOf(
            when (initialType) {
                PostType.SPARK -> "img_spark_neon_city"
                PostType.VIDEO -> "img_video_synth_stage"
                PostType.PHOTO -> "img_photo_midnight_horizon"
            }
        )
    }
    var selectedSound by remember(initialSound) { mutableStateOf(initialSound) }
    var allowComments by remember { mutableStateOf(true) }
    var allowDuet by remember { mutableStateOf(true) }
    var caption by remember { mutableStateOf("") }

    // Zero-permission Android Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedMediaKey = uri.toString()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Create Post", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Choose a format to publish to Velo",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close create sheet")
                }
            }

            // Format selector: Spark (9:16), Video (long), Photo
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FormatOptionCard(
                    icon = Icons.Filled.Bolt,
                    title = "Spark",
                    subtitle = "9:16 Vertical",
                    selected = selectedType == PostType.SPARK,
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = {
                        selectedType = PostType.SPARK
                        if (!selectedMediaKey.startsWith("content://")) {
                            selectedMediaKey = "img_spark_neon_city"
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("create_type_spark")
                )
                FormatOptionCard(
                    icon = Icons.Filled.Movie,
                    title = "Video",
                    subtitle = "16:9 Long",
                    selected = selectedType == PostType.VIDEO,
                    accent = LocalVeloColors.current.cyan,
                    onClick = {
                        selectedType = PostType.VIDEO
                        if (!selectedMediaKey.startsWith("content://")) {
                            selectedMediaKey = "img_video_synth_stage"
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("create_type_video")
                )
                FormatOptionCard(
                    icon = Icons.Filled.PhotoCamera,
                    title = "Photo",
                    subtitle = "4:3 Crisp",
                    selected = selectedType == PostType.PHOTO,
                    accent = LocalVeloColors.current.violet,
                    onClick = {
                        selectedType = PostType.PHOTO
                        if (!selectedMediaKey.startsWith("content://")) {
                            selectedMediaKey = "img_photo_midnight_horizon"
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("create_type_photo")
                )
            }

            // Live HD / SD Upload Quality Banner reading from user_settings.hdUpload
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (hdUploadEnabled) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    .border(
                        1.dp,
                        if (hdUploadEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        else LocalVeloColors.current.glassBorder,
                        RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (hdUploadEnabled) Icons.Filled.Hd else Icons.Filled.Sd,
                    contentDescription = null,
                    tint = if (hdUploadEnabled) MaterialTheme.colorScheme.primary else LocalVeloColors.current.amber
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hdUploadEnabled) "HD Upload active (1080p)" else "Standard Upload active (720p)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Applied automatically from Settings → HD Upload",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Preview + Device Photo Picker + Studio Presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(86.dp)
                        .aspectRatio(
                            when (selectedType) {
                                PostType.SPARK -> 9f / 16f
                                PostType.VIDEO -> 16f / 9f
                                PostType.PHOTO -> 4f / 3f
                            }
                        )
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                ) {
                    VeloMediaImage(selectedMediaKey, "Selected preview", Modifier.fillMaxSize())
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val req = if (selectedType == PostType.PHOTO) {
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            } else {
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            }
                            photoPicker.launch(req)
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, LocalVeloColors.current.glassBorderStrong),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_media_button")
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick from Device")
                    }
                    Text(
                        text = "Or select a studio cover below:",
                        style = MaterialTheme.typography.labelSmall,
                        color = LocalVeloColors.current.textTertiary
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(VeloStudioPresets, key = { it.key }) { preset ->
                    val chosen = selectedMediaKey == preset.key
                    Box(
                        modifier = Modifier
                            .size(width = 74.dp, height = 74.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (chosen) 2.5.dp else 1.dp,
                                color = if (chosen) MaterialTheme.colorScheme.primary else LocalVeloColors.current.glassBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedMediaKey = preset.key }
                    ) {
                        VeloMediaImage(preset.key, preset.label, Modifier.fillMaxSize())
                        if (chosen) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(18.dp)
                            )
                        }
                    }
                }
            }

            // Sound picker for Sparks & Videos
            if (selectedType != PostType.PHOTO) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text("Sound Track", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(VeloSoundCatalog, key = { it.id }) { track ->
                            val chosen = selectedSound.id == track.id
                            Surface(
                                onClick = { selectedSound = track },
                                shape = RoundedCornerShape(99.dp),
                                color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, if (chosen) MaterialTheme.colorScheme.primary else LocalVeloColors.current.glassBorder)
                            ) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (chosen) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it.take(500) },
                label = { Text("Caption & #hashtags") },
                placeholder = { Text("Share the story behind this ${selectedType.label.lowercase()}... #velo") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = LocalVeloColors.current.glassBorder
                ),
                modifier = Modifier.fillMaxWidth().testTag("create_caption_input")
            )

            // Post-level controls
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Allow Comments", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = allowComments, onCheckedChange = { allowComments = it })
                }
                if (selectedType != PostType.PHOTO) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Allow Duet / Remix", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = allowDuet, onCheckedChange = { allowDuet = it })
                    }
                }
            }

            Button(
                onClick = {
                    val duration = when (selectedType) {
                        PostType.SPARK -> 22L
                        PostType.VIDEO -> 285L
                        PostType.PHOTO -> 0L
                    }
                    onPublish(
                        selectedType,
                        caption.ifBlank { "Fresh ${selectedType.label.lowercase()} on #velo" },
                        selectedMediaKey,
                        duration,
                        selectedSound,
                        allowComments,
                        if (selectedType == PostType.PHOTO) false else allowDuet
                    )
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("publish_post_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text(
                        "Publish ${selectedType.label} (${if (hdUploadEnabled) "HD" else "SD"})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun FormatOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else LocalVeloColors.current.glassBorder
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = LocalVeloColors.current.textTertiary)
        }
    }
}
