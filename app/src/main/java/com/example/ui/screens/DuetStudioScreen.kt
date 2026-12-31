package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.DuetFilter
import com.example.data.DuetLayout
import com.example.data.Post
import com.example.ui.components.VeloMediaImage
import com.example.ui.theme.LocalVeloColors
import kotlinx.coroutines.delay

@Composable
fun DuetStudioScreen(
    originalPost: Post,
    isBusy: Boolean,
    onClose: () -> Unit,
    onPublishDuet: (caption: String, mediaKey: String, layout: DuetLayout, filter: DuetFilter) -> Unit
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current

    var layout by remember { mutableStateOf(DuetLayout.SIDE_BY_SIDE) }
    var filter by remember { mutableStateOf(DuetFilter.NONE) }
    var originalVolume by remember { mutableFloatStateOf(0.8f) }
    var micVolume by remember { mutableFloatStateOf(1.0f) }
    var muteOriginal by remember { mutableStateOf(false) }

    var uploadedMediaUri by remember { mutableStateOf<String?>(null) }
    var useCamera by remember { mutableStateOf(true) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasCameraPermission = result[Manifest.permission.CAMERA] == true
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            uploadedMediaUri = uri.toString()
            useCamera = false
        }
    }

    var countdown by remember { mutableIntStateOf(0) }
    var isRecording by remember { mutableStateOf(false) }
    var recordedSeconds by remember { mutableIntStateOf(0) }
    var inPreviewMode by remember { mutableStateOf(false) }
    var caption by remember { mutableStateOf("Duet with @${originalPost.authorUsername} #duet #velo") }

    // 3s Countdown -> Recording timer
    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1000)
            if (countdown == 1) {
                countdown = 0
                isRecording = true
                recordedSeconds = 0
            } else {
                countdown -= 1
            }
        }
    }

    LaunchedEffect(isRecording) {
        while (isRecording && recordedSeconds < 15) {
            delay(1000)
            recordedSeconds += 1
        }
        if (isRecording && recordedSeconds >= 15) {
            isRecording = false
            inPreviewMode = true
        }
    }

    val filterOverlayColor = when (filter) {
        DuetFilter.NONE -> Color.Transparent
        DuetFilter.INDIGO -> MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
        DuetFilter.NOIR -> Color.Black.copy(alpha = 0.45f)
        DuetFilter.CYBER -> LocalVeloColors.current.cyan.copy(alpha = 0.22f)
        DuetFilter.WARM -> LocalVeloColors.current.amber.copy(alpha = 0.2f)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("duet_close_button")) {
                    Icon(Icons.Filled.Close, contentDescription = "Exit Duet Studio", tint = Color.White)
                }
                Column {
                    Text(
                        if (inPreviewMode) "Preview Duet" else "Duet Studio",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        "With @${originalPost.authorUsername}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (isRecording) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(LocalVeloColors.current.rose.copy(alpha = 0.25f))
                        .border(1.dp, LocalVeloColors.current.rose, RoundedCornerShape(99.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Filled.FiberManualRecord, contentDescription = null, tint = LocalVeloColors.current.rose, modifier = Modifier.size(12.dp))
                    Text("0:%02d / 0:15".format(recordedSeconds), style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }

        // Split-screen Stage Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.dp, LocalVeloColors.current.glassBorderStrong, RoundedCornerShape(22.dp))
        ) {
            val motion = rememberInfiniteTransition(label = "duet_motion")
            val scale by motion.animateFloat(
                initialValue = 1.0f,
                targetValue = 1.06f,
                animationSpec = infiniteRepeatable(tween(5500, easing = LinearEasing), RepeatMode.Reverse),
                label = "duet_scale"
            )

            val originalPane: @Composable (Modifier) -> Unit = { mod ->
                Box(mod) {
                    VeloMediaImage(
                        mediaKey = originalPost.mediaKey,
                        contentDescription = "Original video",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            if (isRecording || inPreviewMode) {
                                scaleX = scale
                                scaleY = scale
                            }
                        }
                    )
                    Text(
                        "@${originalPost.authorUsername}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(LocalVeloColors.current.scrim)
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }

            val creatorPane: @Composable (Modifier) -> Unit = { mod ->
                Box(mod.background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
                    val pickedUri = uploadedMediaUri
                    if (!useCamera && pickedUri != null) {
                        VeloMediaImage(pickedUri, "Your clip", Modifier.fillMaxSize())
                    } else if (hasCameraPermission) {
                        CameraPreviewSurface(modifier = Modifier.fillMaxSize())
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Filled.Videocam, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.height(6.dp))
                            Text("Enable Camera", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    permLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Allow")
                            }
                        }
                    }
                    // Active filter tint
                    Box(modifier = Modifier.fillMaxSize().background(filterOverlayColor))
                    Text(
                        "You",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.85f))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }

            when (layout) {
                DuetLayout.SIDE_BY_SIDE -> Row(Modifier.fillMaxSize()) {
                    originalPane(Modifier.weight(1f).fillMaxHeight())
                    creatorPane(Modifier.weight(1f).fillMaxHeight())
                }
                DuetLayout.TOP_BOTTOM -> Column(Modifier.fillMaxSize()) {
                    originalPane(Modifier.weight(1f).fillMaxWidth())
                    creatorPane(Modifier.weight(1f).fillMaxWidth())
                }
                DuetLayout.PIP -> Box(Modifier.fillMaxSize()) {
                    originalPane(Modifier.fillMaxSize())
                    creatorPane(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(14.dp)
                            .size(width = 118.dp, height = 166.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                    )
                }
            }

            // 3-2-1 Countdown Overlay
            androidx.compose.animation.AnimatedVisibility(visible = countdown > 0, modifier = Modifier.align(Alignment.Center)) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .clip(CircleShape)
                        .background(LocalVeloColors.current.scrim)
                        .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = countdown.toString(),
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            if (isRecording) {
                LinearProgressIndicator(
                    progress = { recordedSeconds / 15f },
                    color = LocalVeloColors.current.rose,
                    trackColor = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(4.dp)
                )
            }
        }

        // Layout switcher
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DuetLayout.entries.forEach { option ->
                val active = layout == option
                Surface(
                    onClick = { layout = option },
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else LocalVeloColors.current.glassBorder),
                    modifier = Modifier.weight(1f).height(44.dp).testTag("duet_layout_${option.wireValue}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(option.label, style = MaterialTheme.typography.labelMedium, color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        if (inPreviewMode) {
            // Post-record Preview: Filters + Caption + Publish
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DuetFilter.entries) { f ->
                    val active = filter == f
                    Surface(
                        onClick = { filter = f },
                        shape = RoundedCornerShape(99.dp),
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else LocalVeloColors.current.glassBorder)
                    ) {
                        Text(f.label, style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                    }
                }
            }
            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it.take(500) },
                label = { Text("Duet caption") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { inPreviewMode = false; recordedSeconds = 0 },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) { Text("Re-take") }
                Button(
                    onClick = {
                        val finalMedia = uploadedMediaUri ?: originalPost.mediaKey
                        onPublishDuet(caption, finalMedia, layout, filter)
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("duet_publish_button")
                ) { Text("Publish Spark") }
            }
        } else {
            // Audio Mixer Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(1.dp, LocalVeloColors.current.glassBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = { muteOriginal = !muteOriginal }) {
                        Icon(
                            if (muteOriginal) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Mute original",
                            tint = if (muteOriginal) LocalVeloColors.current.rose else MaterialTheme.colorScheme.primary
                        )
                    }
                    Text("Original", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(52.dp))
                    Slider(
                        value = if (muteOriginal) 0f else originalVolume,
                        onValueChange = { originalVolume = it; muteOriginal = it == 0f },
                        colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Mic, contentDescription = null, tint = LocalVeloColors.current.cyan, modifier = Modifier.padding(horizontal = 12.dp).size(20.dp))
                    Text("Mic", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(52.dp))
                    Slider(
                        value = micVolume,
                        onValueChange = { micVolume = it },
                        colors = SliderDefaults.colors(thumbColor = LocalVeloColors.current.cyan, activeTrackColor = LocalVeloColors.current.cyan),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Record / Stop / Gallery Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, LocalVeloColors.current.glassBorder)
                ) {
                    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Upload clip", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Gallery", style = MaterialTheme.typography.labelLarge)
                    }
                }

                // Glowing 3s Countdown Record / Stop Trigger
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(if (isRecording) LocalVeloColors.current.rose else MaterialTheme.colorScheme.primary)
                        .border(3.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                        .clickable {
                            if (isRecording) {
                                isRecording = false
                                inPreviewMode = true
                            } else if (countdown == 0) {
                                countdown = 3
                            }
                        }
                        .testTag("duet_record_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                        contentDescription = if (isRecording) "Stop recording" else "Start 3s countdown",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Surface(
                    onClick = { inPreviewMode = true },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, LocalVeloColors.current.glassBorder)
                ) {
                    Text("Preview", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
                }
            }
        }
    }
}

@Composable
private fun CameraPreviewSurface(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = androidx.compose.ui.platform.LocalView.current
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
            val future = ProcessCameraProvider.getInstance(ctx)
            future.addListener({
                runCatching {
                    val provider = future.get()
                    val rotation = view.display?.rotation ?: android.view.Surface.ROTATION_0
                    val resSelector = androidx.camera.core.resolutionselector.ResolutionSelector.Builder()
                        .setAspectRatioStrategy(
                            androidx.camera.core.resolutionselector.AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
                        )
                        .setResolutionStrategy(
                            androidx.camera.core.resolutionselector.ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY
                        )
                        .build()
                    val preview = Preview.Builder()
                        .setResolutionSelector(resSelector)
                        .setTargetRotation(rotation)
                        .build()
                        .also { it.surfaceProvider = previewView.surfaceProvider }
                    val selector = when {
                        provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                        provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                        else -> return@runCatching
                    }
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, selector, preview)
                }
            }, ContextCompat.getMainExecutor(context))
            previewView
        }
    )
}
