package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R

/**
 * Animated futuristic neon wrapper around the custom Velo brand icon:
 * - Expanding digital energy wave rings
 * - Rotating violet / magenta / cyan neon energy aura
 * - Floating / breathing power-up pulse
 * - Sweeping glossy light reflection
 */
@Composable
fun VeloNeonAnimatedIcon(
    size: Dp = 132.dp,
    decodePx: Int = 256,
    showEnergyWaves: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val transition = rememberInfiniteTransition(label = "velo_neon_icon")

    val waveProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "energy_wave"
    )
    val ringRotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_rotation"
    )
    val pulseScale by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val floatY by transition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )
    val sheenProgress by transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheen"
    )

    val containerSize = size * if (showEnergyWaves) 1.55f else 1.24f
    val cornerRadius = size * 0.24f

    val iconRequest = remember(context, decodePx) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_velo_brand_icon)
            .size(decodePx, decodePx)
            .crossfade(120)
            .build()
    }

    Box(
        modifier = modifier.size(containerSize),
        contentAlignment = Alignment.Center
    ) {
        // Digital energy wave + rotating neon ring backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val baseRadius = (size.toPx() * 0.54f)

            // Ambient glowing neon cloud
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFA855F7).copy(alpha = 0.42f),
                        Color(0xFF06B6D4).copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = this.size.minDimension * 0.50f
                ),
                radius = this.size.minDimension * 0.50f,
                center = center
            )

            // Dual expanding digital energy wave rings
            if (showEnergyWaves) {
                listOf(waveProgress, (waveProgress + 0.5f) % 1f).forEach { p ->
                    val r = baseRadius + p * (this.size.minDimension * 0.26f)
                    val a = (1f - p).coerceIn(0f, 1f) * 0.65f
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color(0xFFD946EF).copy(alpha = a),
                                Color(0xFF38BDF8).copy(alpha = a),
                                Color(0xFF6366F1).copy(alpha = a),
                                Color(0xFFD946EF).copy(alpha = a)
                            ),
                            center = center
                        ),
                        radius = r,
                        center = center,
                        style = Stroke(width = 2.6.dp.toPx() * (1f - p * 0.4f))
                    )
                }
            }

            // Rotating futuristic arc halo
            rotate(degrees = ringRotation, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFFD946EF).copy(alpha = 0.90f),
                            Color(0xFF38BDF8).copy(alpha = 0.95f),
                            Color(0xFF6366F1).copy(alpha = 0.70f),
                            Color.Transparent
                        ),
                        center = center
                    ),
                    radius = baseRadius * 1.07f,
                    center = center,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // Floating, pulsing rounded-square Velo Icon with sweeping light sheen
        Box(
            modifier = Modifier
                .size(size)
                .offset(y = floatY.dp)
                .scale(pulseScale)
                .clip(RoundedCornerShape(cornerRadius))
                .background(Color(0xFF05050A))
                .border(
                    width = 1.8.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFD946EF), Color(0xFF38BDF8), Color(0xFF6366F1))
                    ),
                    shape = RoundedCornerShape(cornerRadius)
                )
        ) {
            AsyncImage(
                model = iconRequest,
                contentDescription = "Velo animated neon logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().padding(1.dp).clip(RoundedCornerShape(cornerRadius))
            )

            // Subtle sweeping diagonal neon sheen over icon
            Canvas(modifier = Modifier.fillMaxSize()) {
                val startX = this.size.width * sheenProgress - this.size.width * 0.45f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.24f),
                            Color(0xFF38BDF8).copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        start = Offset(startX, 0f),
                        end = Offset(startX + this.size.width * 0.55f, this.size.height)
                    )
                )
            }
        }
    }
}
