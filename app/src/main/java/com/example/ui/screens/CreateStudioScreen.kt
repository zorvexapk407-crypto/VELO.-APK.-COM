package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import android.view.Surface
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import java.io.File
import java.util.concurrent.TimeUnit
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridOff
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Sd
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.CreateFormat
import com.example.data.MediaEditOptions
import com.example.data.MediaFilter
import com.example.data.PostType
import com.example.data.SoundTrack
import com.example.data.VeloSoundCatalog
import com.example.ui.components.VeloFilteredMedia
import com.example.ui.components.VeloMediaImage
import com.example.ui.components.VeloStudioPresets
import com.example.ui.components.persistPickedMediaLocally
import com.example.ui.theme.LocalVeloColors
import kotlinx.coroutines.delay

private val VeloStickers = listOf("", "🔥", "✨", "💜", "😂", "⚡", "🎵", "🌙", "💯", "🚀")

@Composable
fun CreateStudioScreen(
    hdUploadEnabled: Boolean,
    allowSparksRemixGlobal: Boolean,
    isBusy: Boolean,
    initialFormat: CreateFormat = CreateFormat.SPARK,
    initialSound: SoundTrack = VeloSoundCatalog.first(),
    onClose: () -> Unit,
    onPublishPost: (PostType, String, String, Long, SoundTrack, Boolean, Boolean, MediaEditOptions) -> Unit,
    onPublishStory: (String, String, String, MediaEditOptions) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current

    var format by remember(initialFormat) { mutableStateOf(initialFormat) }
    var inEditorStep by remember { mutableStateOf(false) }

    // Camera state
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var useFrontCamera by remember { mutableStateOf(false) }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_OFF) } // OFF / AUTO / ON
    var torchOn by remember { mutableStateOf(false) }
    var showGrid by remember { mutableStateOf(false) }
    var zoomLevel by remember { mutableFloatStateOf(1f) } // 1f, 1.5f, 2f
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }
    var isCapturing by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var shutterFlash by remember { mutableStateOf(false) }
    var timerSec by remember { mutableIntStateOf(0) } // 0, 3, 10
    var countdown by remember { mutableIntStateOf(0) }
    var isRecording by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableIntStateOf(0) }
    val maxRecordSec = 15

    var selectedMediaKey by remember(initialFormat) {
        mutableStateOf(
            when (initialFormat) {
                CreateFormat.SPARK, CreateFormat.STORY -> "img_spark_neon_city"
                CreateFormat.VIDEO -> "img_video_synth_stage"
                CreateFormat.PHOTO -> "img_photo_midnight_horizon"
            }
        )
    }
    var pickedIsVideo by remember { mutableStateOf(false) }

    // Editor state
    var selectedFilter by remember { mutableStateOf(MediaFilter.NORMAL) }
    var brightness by remember { mutableFloatStateOf(1.0f) }
    var contrast by remember { mutableFloatStateOf(1.0f) }
    var saturation by remember { mutableFloatStateOf(1.0f) }
    var vignette by remember { mutableStateOf(false) }
    var softBlur by remember { mutableStateOf(false) }
    var overlayText by remember { mutableStateOf("") }
    var stickerEmoji by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var locationTag by remember { mutableStateOf("") }
    var selectedSound by remember(initialSound) { mutableStateOf(initialSound) }
    var allowComments by remember { mutableStateOf(true) }
    var allowDuet by remember { mutableStateOf(allowSparksRemixGlobal) }

    val editOptions = remember(
        selectedFilter, brightness, contrast, saturation, vignette, softBlur, overlayText, stickerEmoji, locationTag
    ) {
        MediaEditOptions(
            filter = selectedFilter,
            brightness = brightness,
            contrast = contrast,
            saturation = saturation,
            vignette = vignette,
            softBlur = softBlur,
            overlayText = overlayText,
            stickerEmoji = stickerEmoji,
            locationTag = locationTag
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: ""
            pickedIsVideo = mime.startsWith("video/")
            selectedMediaKey = persistPickedMediaLocally(context, uri)
            inEditorStep = true
        }
    }

    BackHandler {
        if (inEditorStep) inEditorStep = false else onClose()
    }

    val captureRealPhoto: () -> Unit = captureRealPhoto@{
        val capture = imageCaptureRef
        if (capture == null || !hasCameraPermission) {
            inEditorStep = true
            return@captureRealPhoto
        }
        if (isCapturing) return@captureRealPhoto
        isCapturing = true
        shutterFlash = true
        cameraError = null
        val dir = File(context.filesDir, "velo_media").apply { if (!exists()) mkdirs() }
        val file = File(dir, "cam_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6)}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(file).build()
        runCatching {
            capture.flashMode = flashMode
            capture.targetRotation = view.display?.rotation ?: Surface.ROTATION_0
            capture.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        isCapturing = false
                        shutterFlash = false
                        if (file.exists() && file.length() > 0L) {
                            selectedMediaKey = Uri.fromFile(file).toString()
                            pickedIsVideo = false
                        }
                        inEditorStep = true
                    }

                    override fun onError(exception: ImageCaptureException) {
                        isCapturing = false
                        shutterFlash = false
                        cameraError = "Capture failed (${exception.imageCaptureError}). Switching to editor."
                        inEditorStep = true
                    }
                }
            )
        }.onFailure {
            isCapturing = false
            shutterFlash = false
            cameraError = "Camera busy. Please retry or pick from Gallery."
            inEditorStep = true
        }
    }

    LaunchedEffect(torchOn, boundCamera) {
        runCatching {
            if (boundCamera?.cameraInfo?.hasFlashUnit() == true) {
                boundCamera?.cameraControl?.enableTorch(torchOn)
            }
        }
    }

    LaunchedEffect(flashMode, imageCaptureRef) {
        runCatching {
            imageCaptureRef?.flashMode = flashMode
        }
    }

    LaunchedEffect(zoomLevel, boundCamera) {
        runCatching {
            val cam = boundCamera ?: return@runCatching
            val state = cam.cameraInfo.zoomState.value
            if (state != null) {
                val clamped = zoomLevel.coerceIn(state.minZoomRatio, state.maxZoomRatio)
                cam.cameraControl.setZoomRatio(clamped)
            }
        }
    }

    LaunchedEffect(focusTapOffset) {
        if (focusTapOffset != null) {
            delay(850)
            focusTapOffset = null
        }
    }

    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1000)
            if (countdown == 1) {
                countdown = 0
                if (format == CreateFormat.PHOTO) {
                    captureRealPhoto()
                } else {
                    isRecording = true
                    recordSeconds = 0
                }
            } else {
                countdown -= 1
            }
        }
    }

    LaunchedEffect(isRecording) {
        while (isRecording && recordSeconds < maxRecordSec) {
            delay(1000)
            recordSeconds += 1
        }
        if (isRecording && recordSeconds >= maxRecordSec) {
            isRecording = false
            captureRealPhoto()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(
                    onClick = { if (inEditorStep) inEditorStep = false else onClose() },
                    modifier = Modifier.testTag("create_close_button")
                ) {
                    Icon(
                        imageVector = if (inEditorStep) Icons.AutoMirrored.Filled.ArrowBack else Icons.Filled.Close,
                        contentDescription = if (inEditorStep) "Back to Camera" else "Close Create Studio",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column {
                    Text(
                        text = if (inEditorStep) "Edit ${format.label}" else "Create Studio",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (hdUploadEnabled) "HD 1080p • Settings Synced" else "SD 720p • Data Friendly",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (!inEditorStep) {
                Surface(
                    onClick = { inEditorStep = true },
                    shape = RoundedCornerShape(99.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("create_next_to_editor")
                ) {
                    Text(
                        text = "Edit",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                    )
                }
            }
        }

        if (!inEditorStep) {
            // Live Camera / Capture Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 12.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.Black)
                    .border(1.dp, LocalVeloColors.current.glassBorderStrong, RoundedCornerShape(24.dp))
            ) {
                if (hasCameraPermission) {
                    val previewView = remember(context) {
                        PreviewView(context).apply {
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                        }
                    }
                    LaunchedEffect(previewView) { previewViewRef = previewView }
                    LaunchedEffect(useFrontCamera, format, hdUploadEnabled, lifecycleOwner, previewView) {
                        cameraError = null
                        val providerFuture = ProcessCameraProvider.getInstance(context)
                        providerFuture.addListener({
                            runCatching {
                                val provider = providerFuture.get()
                                val rotation = view.display?.rotation ?: Surface.ROTATION_0
                                val aspectStrategy = if (format == CreateFormat.PHOTO) {
                                    AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
                                } else {
                                    AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
                                }
                                val resSelector = ResolutionSelector.Builder()
                                    .setAspectRatioStrategy(aspectStrategy)
                                    .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
                                    .build()
                                val preview = Preview.Builder()
                                    .setResolutionSelector(resSelector)
                                    .setTargetRotation(rotation)
                                    .build()
                                    .also { it.surfaceProvider = previewView.surfaceProvider }
                                val capture = ImageCapture.Builder()
                                    .setCaptureMode(
                                        if (hdUploadEnabled) ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
                                        else ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
                                    )
                                    .setJpegQuality(if (hdUploadEnabled) 95 else 85)
                                    .setResolutionSelector(resSelector)
                                    .setFlashMode(flashMode)
                                    .setTargetRotation(rotation)
                                    .build()
                                val preferredSelector = if (useFrontCamera) {
                                    CameraSelector.DEFAULT_FRONT_CAMERA
                                } else {
                                    CameraSelector.DEFAULT_BACK_CAMERA
                                }
                                val selector = when {
                                    provider.hasCamera(preferredSelector) -> preferredSelector
                                    provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                                    provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                                    else -> {
                                        cameraError = "No camera detected. Use Gallery to upload."
                                        return@runCatching
                                    }
                                }
                                provider.unbindAll()
                                val cam = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                                boundCamera = cam
                                imageCaptureRef = capture
                            }.onFailure { err ->
                                cameraError = err.localizedMessage ?: "Camera unavailable. Use Gallery."
                            }
                        }, ContextCompat.getMainExecutor(context))
                    }
                    AndroidView(
                        factory = { previewView },
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(boundCamera, previewViewRef) {
                                detectTapGestures { offset ->
                                    focusTapOffset = offset
                                    runCatching {
                                        val pv = previewViewRef ?: return@runCatching
                                        val cam = boundCamera ?: return@runCatching
                                        val point = pv.meteringPointFactory.createPoint(offset.x, offset.y)
                                        val action = FocusMeteringAction.Builder(
                                            point,
                                            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                                        )
                                            .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                            .build()
                                        cam.cameraControl.startFocusAndMetering(action)
                                    }
                                }
                            }
                    )
                } else {
                    VeloMediaImage(
                        mediaKey = selectedMediaKey,
                        contentDescription = "Camera studio preview",
                        modifier = Modifier.fillMaxSize()
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Enable Camera or Pick from Gallery",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { permLauncher.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text("Allow Camera")
                            }
                            OutlinedButton(
                                onClick = { galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
                            ) {
                                Text("Gallery", color = Color.White)
                            }
                        }
                    }
                }

                // Rule-of-thirds composition grid overlay
                if (showGrid && hasCameraPermission) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val gridColor = Color.White.copy(alpha = 0.28f)
                        val w = size.width
                        val h = size.height
                        drawLine(gridColor, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = 1.dp.toPx())
                        drawLine(gridColor, Offset(w * 2f / 3f, 0f), Offset(w * 2f / 3f, h), strokeWidth = 1.dp.toPx())
                        drawLine(gridColor, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = 1.dp.toPx())
                        drawLine(gridColor, Offset(0f, h * 2f / 3f), Offset(w, h * 2f / 3f), strokeWidth = 1.dp.toPx())
                    }
                }

                // Tap-to-focus ring indicator
                val tapPos = focusTapOffset
                if (tapPos != null) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = Color(0xFFFACC15),
                            radius = 28.dp.toPx(),
                            center = tapPos,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }

                // Shutter capture flash pulse
                if (shutterFlash) {
                    Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.65f)))
                }

                // Quality pill badge top-left
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Color.Black.copy(alpha = 0.56f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (hdUploadEnabled) Icons.Filled.Hd else Icons.Filled.Sd,
                            contentDescription = null,
                            tint = if (hdUploadEnabled) LocalVeloColors.current.emerald else LocalVeloColors.current.amber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (hdUploadEnabled) "HQ MAX • JPEG 95" else "STD • FAST",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Camera error banner (non-blocking fallback)
                cameraError?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LocalVeloColors.current.rose.copy(alpha = 0.9f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp, vertical = 56.dp)
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Side Camera Controls: Flip, Flash (Off/Auto/On), Timer, Grid
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CameraOverlayIcon(
                        icon = Icons.Filled.Cameraswitch,
                        label = "Flip",
                        active = false,
                        onClick = {
                            useFrontCamera = !useFrontCamera
                            zoomLevel = 1f
                        },
                        testTag = "camera_flip_button"
                    )
                    CameraOverlayIcon(
                        icon = when (flashMode) {
                            ImageCapture.FLASH_MODE_ON -> Icons.Filled.FlashOn
                            ImageCapture.FLASH_MODE_AUTO -> Icons.Filled.FlashAuto
                            else -> Icons.Filled.FlashOff
                        },
                        label = when (flashMode) {
                            ImageCapture.FLASH_MODE_ON -> "On"
                            ImageCapture.FLASH_MODE_AUTO -> "Auto"
                            else -> "Flash"
                        },
                        active = flashMode != ImageCapture.FLASH_MODE_OFF,
                        onClick = {
                            flashMode = when (flashMode) {
                                ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_AUTO
                                ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                                else -> ImageCapture.FLASH_MODE_OFF
                            }
                            if (format != CreateFormat.PHOTO) {
                                torchOn = flashMode == ImageCapture.FLASH_MODE_ON
                            }
                        },
                        testTag = "camera_flash_button"
                    )
                    CameraOverlayIcon(
                        icon = Icons.Filled.Timer,
                        label = if (timerSec == 0) "Timer" else "${timerSec}s",
                        active = timerSec > 0,
                        onClick = {
                            timerSec = when (timerSec) {
                                0 -> 3
                                3 -> 10
                                else -> 0
                            }
                        },
                        testTag = "camera_timer_button"
                    )
                    CameraOverlayIcon(
                        icon = if (showGrid) Icons.Filled.GridOn else Icons.Filled.GridOff,
                        label = "Grid",
                        active = showGrid,
                        onClick = { showGrid = !showGrid },
                        testTag = "camera_grid_button"
                    )
                }

                // Zoom selector chips (1x / 1.5x / 2x)
                if (hasCameraPermission) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(Color.Black.copy(alpha = 0.56f))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(1f to "1x", 1.5f to "1.5x", 2f to "2x").forEach { (ratio, label) ->
                            val active = zoomLevel == ratio
                            Surface(
                                onClick = { zoomLevel = ratio },
                                shape = RoundedCornerShape(99.dp),
                                color = if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                                modifier = Modifier.testTag("camera_zoom_$label")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                if (countdown > 0) {
                    Text(
                        text = countdown.toString(),
                        fontSize = 84.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                if (isRecording) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 14.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(LocalVeloColors.current.rose.copy(alpha = 0.9f))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text("REC 0:%02d / 0:%02d".format(recordSeconds, maxRecordSec), color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Bottom format switcher + Shutter + Gallery
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp, horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                val req = if (format == CreateFormat.PHOTO) {
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                } else {
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                }
                                galleryLauncher.launch(req)
                            }
                            .padding(8.dp)
                            .testTag("create_gallery_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.5.dp, LocalVeloColors.current.glassBorderStrong, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Open Gallery", tint = MaterialTheme.colorScheme.onBackground)
                        }
                        Text("Gallery", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    // Shutter with recording progress ring
                    val ringProgress = if (isRecording) (recordSeconds.toFloat() / maxRecordSec.toFloat()) else 0f
                    val ringColor = if (isRecording) LocalVeloColors.current.rose else MaterialTheme.colorScheme.primary
                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .clickable {
                                if (isCapturing) return@clickable
                                if (isRecording) {
                                    isRecording = false
                                    torchOn = false
                                    captureRealPhoto()
                                } else if (timerSec > 0) {
                                    countdown = timerSec
                                } else if (format == CreateFormat.PHOTO) {
                                    captureRealPhoto()
                                } else {
                                    if (flashMode == ImageCapture.FLASH_MODE_ON) torchOn = true
                                    isRecording = true
                                    recordSeconds = 0
                                }
                            }
                            .testTag("camera_shutter_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(color = Color.White.copy(alpha = 0.35f), style = Stroke(width = 5.dp.toPx()))
                            if (ringProgress > 0f) {
                                drawArc(
                                    color = ringColor,
                                    startAngle = -90f,
                                    sweepAngle = ringProgress * 360f,
                                    useCenter = false,
                                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(if (isRecording) 34.dp else 60.dp)
                                .clip(if (isRecording) RoundedCornerShape(8.dp) else CircleShape)
                                .background(if (isRecording) LocalVeloColors.current.rose else Color.White)
                        )
                    }

                    // Studio Preset shortcut
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { inEditorStep = true }
                            .padding(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Tune, contentDescription = "Open Editor", tint = MaterialTheme.colorScheme.primary)
                        }
                        Text("Editor", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // Format Switcher: Photo / Spark / Video / Story
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CreateFormat.entries.forEach { option ->
                        val active = format == option
                        Surface(
                            onClick = {
                                format = option
                                if (!selectedMediaKey.startsWith("file://") && !selectedMediaKey.startsWith("content://")) {
                                    selectedMediaKey = when (option) {
                                        CreateFormat.SPARK, CreateFormat.STORY -> "img_spark_neon_city"
                                        CreateFormat.VIDEO -> "img_video_synth_stage"
                                        CreateFormat.PHOTO -> "img_photo_midnight_horizon"
                                    }
                                }
                            },
                            shape = RoundedCornerShape(99.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.weight(1f).height(44.dp).testTag("create_format_${option.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Built-in Media Editor
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(
                            when (format) {
                                CreateFormat.SPARK, CreateFormat.STORY -> 9f / 12f
                                CreateFormat.VIDEO -> 16f / 9f
                                CreateFormat.PHOTO -> 4f / 3f
                            }
                        )
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                ) {
                    VeloFilteredMedia(
                        mediaKey = selectedMediaKey,
                        edit = editOptions,
                        contentDescription = "Edited preview",
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        onClick = { galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                        shape = RoundedCornerShape(99.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text("Replace", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                }

                // Studio Preset Covers
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VeloStudioPresets, key = { it.key }) { preset ->
                        val chosen = selectedMediaKey == preset.key
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    if (chosen) 2.5.dp else 1.dp,
                                    if (chosen) MaterialTheme.colorScheme.primary else LocalVeloColors.current.glassBorder,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedMediaKey = preset.key }
                        ) {
                            VeloMediaImage(preset.key, preset.label, Modifier.fillMaxSize())
                            if (chosen) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.align(Alignment.Center).size(18.dp))
                            }
                        }
                    }
                }

                // Live Filter Selector
                Text("Filters", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MediaFilter.entries, key = { it.wireValue }) { f ->
                        val active = selectedFilter == f
                        Surface(
                            onClick = { selectedFilter = f },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else LocalVeloColors.current.glassBorder),
                            modifier = Modifier.testTag("editor_filter_${f.wireValue}")
                        ) {
                            Text(
                                text = f.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                // Effects / Adjustment Sliders
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .border(1.dp, LocalVeloColors.current.glassBorder, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EditorSlider("Brightness", brightness, 0.6f..1.4f) { brightness = it }
                    EditorSlider("Contrast", contrast, 0.6f..1.4f) { contrast = it }
                    EditorSlider("Saturation", saturation, 0.0f..2.0f) { saturation = it }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = vignette,
                            onClick = { vignette = !vignette },
                            label = { Text("Vignette") }
                        )
                        FilterChip(
                            selected = softBlur,
                            onClick = { softBlur = !softBlur },
                            label = { Text("Soft Blur") }
                        )
                    }
                }

                // Text Overlay & Emoji Sticker
                OutlinedTextField(
                    value = overlayText,
                    onValueChange = { overlayText = it.take(120) },
                    label = { Text("Text Overlay on media") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("editor_overlay_text")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VeloStickers) { emoji ->
                        val active = stickerEmoji == emoji
                        Surface(
                            onClick = { stickerEmoji = emoji },
                            shape = CircleShape,
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else LocalVeloColors.current.glassBorder),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(if (emoji.isEmpty()) "Off" else emoji, fontSize = if (emoji.isEmpty()) 11.sp else 20.sp)
                            }
                        }
                    }
                }

                // Caption & Location
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(500) },
                    label = { Text("Caption & #hashtags") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("create_caption_input")
                )
                if (format != CreateFormat.STORY) {
                    OutlinedTextField(
                        value = locationTag,
                        onValueChange = { locationTag = it.take(80) },
                        label = { Text("Location tag") },
                        leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("editor_location_input")
                    )
                }

                if (format == CreateFormat.SPARK || format == CreateFormat.VIDEO) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text("Sound Track", style = MaterialTheme.typography.labelLarge)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(VeloSoundCatalog, key = { it.id }) { track ->
                            val chosen = selectedSound.id == track.id
                            Surface(
                                onClick = { selectedSound = track },
                                shape = RoundedCornerShape(99.dp),
                                color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, if (chosen) MaterialTheme.colorScheme.primary else LocalVeloColors.current.glassBorder)
                            ) {
                                Text(track.title, style = MaterialTheme.typography.labelMedium, color = if (chosen) Color.White else MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp))
                            }
                        }
                    }
                }

                // Upload quality indicator + Post controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(if (hdUploadEnabled) Icons.Filled.Hd else Icons.Filled.Sd, contentDescription = null, tint = if (hdUploadEnabled) MaterialTheme.colorScheme.primary else LocalVeloColors.current.amber)
                    Text(if (hdUploadEnabled) "Publishing in 1080p HD" else "Publishing in 720p SD", style = MaterialTheme.typography.bodyMedium)
                }

                if (format != CreateFormat.STORY) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Allow Comments", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = allowComments, onCheckedChange = { allowComments = it })
                    }
                    if (format != CreateFormat.PHOTO) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Allow Duet / Remix", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = allowDuet, onCheckedChange = { allowDuet = it })
                        }
                    }
                }

                Button(
                    onClick = {
                        if (format == CreateFormat.STORY) {
                            onPublishStory(
                                selectedMediaKey,
                                if (pickedIsVideo) "video" else "photo",
                                caption,
                                editOptions
                            )
                        } else {
                            val postType = when (format) {
                                CreateFormat.SPARK -> PostType.SPARK
                                CreateFormat.VIDEO -> PostType.VIDEO
                                else -> PostType.PHOTO
                            }
                            val duration = when (postType) {
                                PostType.SPARK -> (recordSeconds.takeIf { it > 0 } ?: 22).toLong()
                                PostType.VIDEO -> (recordSeconds.takeIf { it > 0 } ?: 285).toLong()
                                PostType.PHOTO -> 0L
                            }
                            onPublishPost(
                                postType,
                                caption.ifBlank { "Fresh ${postType.label.lowercase()} on #velo" },
                                selectedMediaKey,
                                duration,
                                selectedSound,
                                allowComments,
                                if (postType == PostType.PHOTO) false else allowDuet,
                                editOptions
                            )
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("publish_post_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = if (format == CreateFormat.STORY) "Share to Your Story (24h)" else "Publish ${format.label} (${if (hdUploadEnabled) "HD" else "SD"})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun CameraOverlayIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .clip(CircleShape)
                .background(if (active) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.55f))
                .testTag(testTag)
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}

@Composable
private fun EditorSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(74.dp))
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier.weight(1f)
        )
        Text("%.1f".format(value), style = MaterialTheme.typography.labelSmall, color = LocalVeloColors.current.textTertiary, modifier = Modifier.width(28.dp))
    }
}
