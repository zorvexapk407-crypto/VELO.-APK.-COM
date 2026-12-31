package com.example.ui.components

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.data.MediaEditOptions
import com.example.data.MediaFilter
import java.io.File
import java.io.FileOutputStream

/**
 * Copies a gallery picker content:// URI into app-local filesDir using a 64KB stream buffer
 * so photos and videos stay valid across app restarts and never fail on large media.
 */
fun persistPickedMediaLocally(context: Context, uri: Uri): String {
    return try {
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull() ?: "image/jpeg"
        if (mime.startsWith("image/") && !mime.contains("gif")) {
            val optimized = persistPickedImageOptimized(context, uri, maxDimension = 1600, jpegQuality = 90)
            if (optimized != null) return optimized
        }
        val dir = File(context.filesDir, "velo_media").apply {
            if (!exists()) mkdirs()
        }
        val ext = when {
            mime.contains("png") -> "png"
            mime.contains("webp") -> "webp"
            mime.contains("gif") -> "gif"
            mime.contains("mp4") || mime.contains("video") -> "mp4"
            else -> "jpg"
        }
        val dest = File(dir, "media_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6)}.$ext")
        val input = context.contentResolver.openInputStream(uri)
            ?: return uri.toString().take(1000)
        input.use { inStream ->
            FileOutputStream(dest).buffered(64 * 1024).use { outStream ->
                val buffer = ByteArray(64 * 1024)
                var read: Int
                while (inStream.read(buffer).also { read = it } != -1) {
                    outStream.write(buffer, 0, read)
                }
                outStream.flush()
            }
        }
        if (dest.exists() && dest.length() > 0L) Uri.fromFile(dest).toString() else uri.toString().take(1000)
    } catch (_: Exception) {
        uri.toString().take(1000)
    }
}

/**
 * Downsamples large gallery photos (e.g. 50MP camera shots) safely to prevent OutOfMemoryError
 * on Android devices, rotates per EXIF metadata, and saves a crisp JPEG into app-local storage.
 */
fun persistPickedImageOptimized(
    context: Context,
    uri: Uri,
    maxDimension: Int = 1440,
    jpegQuality: Int = 90
): String? {
    return try {
        val resolver = context.contentResolver
        val boundsOpts = android.graphics.BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        resolver.openInputStream(uri)?.use { stream ->
            android.graphics.BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        var sampleSize = 1
        while ((boundsOpts.outWidth / sampleSize) > maxDimension * 2 ||
            (boundsOpts.outHeight / sampleSize) > maxDimension * 2
        ) {
            sampleSize *= 2
        }

        val decodeOpts = android.graphics.BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
        }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            android.graphics.BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val orientation = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                android.media.ExifInterface(stream).getAttributeInt(
                    android.media.ExifInterface.TAG_ORIENTATION,
                    android.media.ExifInterface.ORIENTATION_NORMAL
                )
            } ?: android.media.ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(android.media.ExifInterface.ORIENTATION_NORMAL)

        val rotationDegrees = when (orientation) {
            android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        val oriented = if (rotationDegrees != 0f) {
            val matrix = android.graphics.Matrix().apply { postRotate(rotationDegrees) }
            android.graphics.Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val maxSide = maxOf(oriented.width, oriented.height)
        val scaled = if (maxSide > maxDimension) {
            val ratio = maxDimension.toFloat() / maxSide.toFloat()
            val targetW = (oriented.width * ratio).toInt().coerceAtLeast(1)
            val targetH = (oriented.height * ratio).toInt().coerceAtLeast(1)
            android.graphics.Bitmap.createScaledBitmap(oriented, targetW, targetH, true).also {
                if (it !== oriented) oriented.recycle()
            }
        } else {
            oriented
        }

        val dir = File(context.filesDir, "velo_media").apply {
            if (!exists()) mkdirs()
        }
        val dest = File(dir, "img_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6)}.jpg")
        FileOutputStream(dest).buffered(32 * 1024).use { out ->
            scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(70, 96), out)
            out.flush()
        }
        scaled.recycle()
        if (dest.exists() && dest.length() > 0L) Uri.fromFile(dest).toString() else null
    } catch (_: OutOfMemoryError) {
        null
    } catch (_: Exception) {
        null
    }
}

fun buildVeloColorMatrix(edit: MediaEditOptions): ColorMatrix {
    val satMatrix = ColorMatrix().apply {
        val presetSat = when (edit.filter) {
            MediaFilter.NOIR -> 0f
            MediaFilter.VIVID -> 1.45f
            MediaFilter.VINTAGE -> 0.65f
            MediaFilter.NEON -> 1.65f
            MediaFilter.CINEMATIC -> 0.85f
            MediaFilter.WARM -> 1.15f
            MediaFilter.COOL -> 1.05f
            MediaFilter.NORMAL -> 1.0f
        }
        setToSaturation((presetSat * edit.saturation).coerceIn(0f, 2.5f))
    }

    val presetContrast = when (edit.filter) {
        MediaFilter.NOIR -> 1.25f
        MediaFilter.VIVID -> 1.12f
        MediaFilter.CINEMATIC -> 1.18f
        MediaFilter.NEON -> 1.2f
        MediaFilter.VINTAGE -> 0.92f
        else -> 1.0f
    }
    val c = (presetContrast * edit.contrast).coerceIn(0.4f, 1.8f)
    val bOffset = (edit.brightness - 1.0f) * 140f
    val translate = (1f - c) * 128f + bOffset

    val (rTint, gTint, bTint) = when (edit.filter) {
        MediaFilter.WARM -> Triple(1.08f, 1.02f, 0.88f)
        MediaFilter.COOL -> Triple(0.90f, 1.02f, 1.12f)
        MediaFilter.VINTAGE -> Triple(1.06f, 0.98f, 0.84f)
        MediaFilter.NEON -> Triple(1.05f, 0.96f, 1.18f)
        MediaFilter.CINEMATIC -> Triple(0.96f, 1.02f, 1.06f)
        else -> Triple(1f, 1f, 1f)
    }

    val adj = ColorMatrix(
        floatArrayOf(
            c * rTint, 0f, 0f, 0f, translate,
            0f, c * gTint, 0f, 0f, translate,
            0f, 0f, c * bTint, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        )
    )
    adj.timesAssign(satMatrix)
    return adj
}

@Composable
fun VeloFilteredMedia(
    mediaKey: String,
    edit: MediaEditOptions,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    showOverlays: Boolean = true
) {
    val colorFilter = remember(edit.filter, edit.brightness, edit.contrast, edit.saturation) {
        ColorFilter.colorMatrix(buildVeloColorMatrix(edit))
    }
    val bundledRes = resolveBundledDrawable(mediaKey)
    val blurMod = if (edit.softBlur) Modifier.blur(4.dp) else Modifier

    Box(modifier = modifier) {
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
            colorFilter = colorFilter,
            modifier = Modifier.fillMaxSize().then(blurMod)
        )

        if (edit.vignette) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f)),
                            radius = 750f
                        )
                    )
            )
        }

        if (showOverlays && edit.stickerEmoji.isNotBlank()) {
            Text(
                text = edit.stickerEmoji,
                fontSize = 36.sp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
            )
        }

        if (showOverlays && edit.overlayText.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 18.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.56f))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = edit.overlayText,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
