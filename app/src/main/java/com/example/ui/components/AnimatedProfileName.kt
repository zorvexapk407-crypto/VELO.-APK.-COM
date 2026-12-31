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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.NameAnimationStyle
import com.example.data.UserProfile
import com.example.data.VerifiedCountry
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders a creator's display name with optional unique shimmer/glow animations
 * and a country-flag-colored royal crown-shield Verified badge when verified.
 */
@Composable
fun AnimatedProfileName(
    name: String,
    animationStyle: NameAnimationStyle = NameAnimationStyle.NONE,
    isVerified: Boolean = false,
    verifiedCountry: VerifiedCountry = VerifiedCountry.GLOBAL,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    badgeSize: Dp = 18.dp,
    badgeTint: Color = Color(0xFF38BDF8),
    modifier: Modifier = Modifier
) {
    val displayText = name.ifBlank { "Creator" }
    val showAnim = animationStyle != NameAnimationStyle.NONE

    val resolvedStyle = if (showAnim) {
        val transition = rememberInfiniteTransition(label = "name_anim_${animationStyle.wireValue}")
        val shift by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (animationStyle) {
                        NameAnimationStyle.RAINBOW_SHIMMER -> 2800
                        NameAnimationStyle.GOLD_MARQUEE -> 2400
                        NameAnimationStyle.NEON_FIRE -> 2000
                        NameAnimationStyle.ROYAL_AURORA -> 3200
                        NameAnimationStyle.ELECTRIC_GLOW -> 1800
                        NameAnimationStyle.CYBER_PULSE -> 1400
                        NameAnimationStyle.NONE -> 3000
                    },
                    easing = if (animationStyle == NameAnimationStyle.CYBER_PULSE || animationStyle == NameAnimationStyle.ELECTRIC_GLOW) {
                        FastOutSlowInEasing
                    } else {
                        LinearEasing
                    }
                ),
                repeatMode = if (animationStyle == NameAnimationStyle.CYBER_PULSE || animationStyle == NameAnimationStyle.ELECTRIC_GLOW) {
                    RepeatMode.Reverse
                } else {
                    RepeatMode.Restart
                }
            ),
            label = "shift"
        )

        val offset = shift * 420f
        val palette = when (animationStyle) {
            NameAnimationStyle.RAINBOW_SHIMMER -> listOf(
                Color(0xFF6366F1), Color(0xFF22D3EE), Color(0xFF34D399),
                Color(0xFFFBBF24), Color(0xFFF472B6), Color(0xFF818CF8), Color(0xFF6366F1)
            )
            NameAnimationStyle.ELECTRIC_GLOW -> listOf(
                Color(0xFF818CF8), Color(0xFF38BDF8), Color(0xFFE0E7FF), Color(0xFF6366F1)
            )
            NameAnimationStyle.GOLD_MARQUEE -> listOf(
                Color(0xFFD97706), Color(0xFFFBBF24), Color(0xFFFEF08A), Color(0xFFF59E0B), Color(0xFFD97706)
            )
            NameAnimationStyle.CYBER_PULSE -> listOf(
                Color(0xFFC084FC), Color(0xFFF472B6), Color(0xFF38BDF8), Color(0xFFA855F7)
            )
            NameAnimationStyle.NEON_FIRE -> listOf(
                Color(0xFFEF4444), Color(0xFFF97316), Color(0xFFFACC15), Color(0xFFFB7185), Color(0xFFEF4444)
            )
            NameAnimationStyle.ROYAL_AURORA -> listOf(
                Color(0xFF34D399), Color(0xFF06B6D4), Color(0xFF6366F1), Color(0xFFA78BFA), Color(0xFF34D399)
            )
            NameAnimationStyle.NONE -> listOf(Color.White, Color.White)
        }

        val brush = Brush.linearGradient(
            colors = palette,
            start = Offset(offset - 220f, 0f),
            end = Offset(offset + 220f, 60f),
            tileMode = TileMode.Mirror
        )

        val shadowColor = when (animationStyle) {
            NameAnimationStyle.ELECTRIC_GLOW -> Color(0xFF6366F1).copy(alpha = 0.35f + shift * 0.45f)
            NameAnimationStyle.CYBER_PULSE -> Color(0xFFE879F9).copy(alpha = 0.35f + shift * 0.5f)
            NameAnimationStyle.GOLD_MARQUEE -> Color(0xFFF59E0B).copy(alpha = 0.45f)
            NameAnimationStyle.NEON_FIRE -> Color(0xFFF97316).copy(alpha = 0.45f)
            NameAnimationStyle.ROYAL_AURORA -> Color(0xFF10B981).copy(alpha = 0.4f)
            NameAnimationStyle.RAINBOW_SHIMMER -> Color(0xFF38BDF8).copy(alpha = 0.35f)
            NameAnimationStyle.NONE -> Color.Transparent
        }

        style.merge(
            TextStyle(
                brush = brush,
                fontWeight = fontWeight ?: FontWeight.Bold,
                shadow = Shadow(
                    color = shadowColor,
                    offset = Offset(0f, 0f),
                    blurRadius = if (animationStyle == NameAnimationStyle.CYBER_PULSE || animationStyle == NameAnimationStyle.ELECTRIC_GLOW) {
                        10f + shift * 10f
                    } else {
                        8f
                    }
                )
            )
        )
    } else {
        val base = if (fontWeight != null) style.copy(fontWeight = fontWeight) else style
        if (color != Color.Unspecified) base.copy(color = color) else base
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = displayText,
            style = resolvedStyle,
            maxLines = maxLines,
            overflow = overflow,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (isVerified) {
            VeloVerifiedBadge(
                size = badgeSize,
                country = verifiedCountry,
                tint = badgeTint
            )
        }
    }
}

@Composable
fun AnimatedProfileName(
    profile: UserProfile?,
    fallbackName: String = "Creator",
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    badgeSize: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    AnimatedProfileName(
        name = profile?.displayName?.ifBlank { fallbackName } ?: fallbackName,
        animationStyle = profile?.activeAnimation ?: NameAnimationStyle.NONE,
        isVerified = profile?.isVerifiedActive == true,
        verifiedCountry = profile?.countryEnum ?: VerifiedCountry.GLOBAL,
        style = style,
        color = color,
        fontWeight = fontWeight,
        maxLines = maxLines,
        overflow = overflow,
        badgeSize = badgeSize,
        modifier = modifier
    )
}

/**
 * Compact animated crown-shield Verified badge rendered in the user's region/country flag colors.
 * Displays cleanly next to names everywhere: Sparks videos, Home feed, Profile, Comments, Explore & Chat.
 */
@Composable
fun VeloVerifiedBadge(
    size: Dp = 18.dp,
    country: VerifiedCountry = VerifiedCountry.GLOBAL,
    tint: Color = Color(0xFF38BDF8),
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "verified_badge_pulse_${country.wireValue}")
    val scale by pulseTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badge_scale"
    )
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badge_glow"
    )
    val primary = if (country == VerifiedCountry.GLOBAL) tint else Color(country.primaryHex)
    val secondary = Color(country.secondaryHex)
    val accent = Color(country.accentHex)
    val crown = Color(country.crownHex)

    Box(
        modifier = modifier
            .size(width = size * 1.05f, height = size * 1.15f)
            .scale(scale)
            .semantics {
                contentDescription = "Verified ${country.label} Account"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height

            // Soft neon halo matching country flag color
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = glowAlpha), secondary.copy(alpha = glowAlpha * 0.45f), Color.Transparent),
                    center = Offset(w / 2f, h * 0.56f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w / 2f, h * 0.56f)
            )

            // Tiny royal crown perched on top
            val crownPath = Path().apply {
                moveTo(w * 0.26f, h * 0.24f)
                lineTo(w * 0.22f, h * 0.08f)
                lineTo(w * 0.39f, h * 0.17f)
                lineTo(w * 0.50f, h * 0.03f)
                lineTo(w * 0.61f, h * 0.17f)
                lineTo(w * 0.78f, h * 0.08f)
                lineTo(w * 0.74f, h * 0.24f)
                close()
            }
            drawPath(crownPath, color = crown)
            drawPath(crownPath, color = Color.White.copy(alpha = 0.55f), style = Stroke(width = w * 0.035f))

            // Flag-colored shield body
            val shieldPath = Path().apply {
                moveTo(w * 0.50f, h * 0.21f)
                lineTo(w * 0.88f, h * 0.30f)
                lineTo(w * 0.82f, h * 0.68f)
                lineTo(w * 0.50f, h * 0.94f)
                lineTo(w * 0.18f, h * 0.68f)
                lineTo(w * 0.12f, h * 0.30f)
                close()
            }

            clipPath(shieldPath) {
                drawFlagPattern(
                    country = country,
                    left = w * 0.10f,
                    top = h * 0.20f,
                    width = w * 0.80f,
                    height = h * 0.76f
                )
            }

            // Shield metallic rim
            drawPath(
                shieldPath,
                brush = Brush.linearGradient(listOf(crown, accent, primary)),
                style = Stroke(width = w * 0.085f)
            )

            // Crisp blue verified checkmark circle tucked at bottom-right
            val cx = w * 0.74f
            val cy = h * 0.70f
            val cr = w * 0.20f
            drawCircle(color = Color(0xFF0EA5E9), radius = cr, center = Offset(cx, cy))
            drawCircle(color = Color.White, radius = cr, center = Offset(cx, cy), style = Stroke(width = w * 0.045f))

            val checkPath = Path().apply {
                moveTo(cx - cr * 0.42f, cy + cr * 0.02f)
                lineTo(cx - cr * 0.10f, cy + cr * 0.36f)
                lineTo(cx + cr * 0.46f, cy - cr * 0.30f)
            }
            drawPath(
                checkPath,
                color = Color.White,
                style = Stroke(width = w * 0.07f, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Full royal crowned winged crest badge (matching the attached Velo Verified Country Crest sheet).
 * Displayed prominently on Profile & Verification Dashboard live preview!
 */
@Composable
fun VeloRegionBadgeCrest(
    country: VerifiedCountry,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp
) {
    val transition = rememberInfiniteTransition(label = "crest_anim_${country.wireValue}")
    val glow by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crest_glow"
    )
    val floatY by transition.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crest_float"
    )
    val primary = Color(country.primaryHex)
    val secondary = Color(country.secondaryHex)
    val accent = Color(country.accentHex)
    val crown = Color(country.crownHex)
    val wingColor = if (country == VerifiedCountry.DE || country == VerifiedCountry.BR) Color(0xFFFACC15) else secondary
    val ribbonColor = if (country == VerifiedCountry.JP) Color(0xFFE11D48) else if (country == VerifiedCountry.GLOBAL) Color(0xFF6366F1) else primary

    Column(
        modifier = modifier
            .offset(y = floatY.dp)
            .semantics { contentDescription = "Velo Verified ${country.label} Crest" },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(width = size, height = size * 0.90f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height

                // Outer radial glow in flag colors
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = glow * 0.55f), wingColor.copy(alpha = glow * 0.25f), Color.Transparent),
                        center = Offset(w / 2f, h * 0.52f),
                        radius = w * 0.52f
                    ),
                    radius = w * 0.52f,
                    center = Offset(w / 2f, h * 0.52f)
                )

                // Left & right laurel wings
                drawLaurelWing(w, h, leftSide = true, wingColor = wingColor, edgeColor = accent)
                drawLaurelWing(w, h, leftSide = false, wingColor = if (country == VerifiedCountry.IN) Color(0xFF16A34A) else wingColor, edgeColor = accent)

                // Crown atop the shield
                val crownPath = Path().apply {
                    moveTo(w * 0.34f, h * 0.23f)
                    lineTo(w * 0.30f, h * 0.08f)
                    lineTo(w * 0.42f, h * 0.16f)
                    lineTo(w * 0.50f, h * 0.03f)
                    lineTo(w * 0.58f, h * 0.16f)
                    lineTo(w * 0.70f, h * 0.08f)
                    lineTo(w * 0.66f, h * 0.23f)
                    close()
                }
                drawPath(
                    crownPath,
                    brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.95f), crown, crown.copy(alpha = 0.78f)))
                )
                drawPath(crownPath, color = Color(0xFF0A0A0F).copy(alpha = 0.45f), style = Stroke(width = w * 0.015f))

                // Rounded shield crest
                val shieldPath = Path().apply {
                    moveTo(w * 0.22f, h * 0.24f)
                    quadraticTo(w * 0.50f, h * 0.18f, w * 0.78f, h * 0.24f)
                    lineTo(w * 0.76f, h * 0.62f)
                    quadraticTo(w * 0.72f, h * 0.78f, w * 0.50f, h * 0.87f)
                    quadraticTo(w * 0.28f, h * 0.78f, w * 0.24f, h * 0.62f)
                    close()
                }

                clipPath(shieldPath) {
                    drawFlagPattern(
                        country = country,
                        left = w * 0.20f,
                        top = h * 0.18f,
                        width = w * 0.60f,
                        height = h * 0.70f
                    )
                    // Glossy highlight sheen across upper shield
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                            startY = h * 0.18f,
                            endY = h * 0.52f
                        ),
                        topLeft = Offset(w * 0.20f, h * 0.18f),
                        size = Size(w * 0.60f, h * 0.34f)
                    )
                }

                drawPath(
                    shieldPath,
                    brush = Brush.linearGradient(listOf(crown, Color.White, wingColor, crown)),
                    style = Stroke(width = w * 0.032f)
                )
            }

            // Velo wordmark + glowing blue checkmark centered inside the shield
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.offset(y = size * 0.04f)
            ) {
                Text(
                    text = "Velo",
                    fontSize = (size.value * 0.19f).sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    style = TextStyle(
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.85f),
                            offset = Offset(0f, 2f),
                            blurRadius = 6f
                        )
                    )
                )
                Box(
                    modifier = Modifier
                        .size(size * 0.19f)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF2563EB))))
                        .border(1.2.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.12f)
                    )
                }
            }

            // VERIFIED ribbon banner
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = -(size * 0.07f))
                    .clip(RoundedCornerShape(6.dp))
                    .background(Brush.horizontalGradient(listOf(ribbonColor.copy(alpha = 0.96f), wingColor.copy(alpha = 0.92f), ribbonColor.copy(alpha = 0.96f))))
                    .border(1.dp, crown.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                    .padding(horizontal = size * 0.09f, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "VERIFIED",
                    fontSize = (size.value * 0.088f).coerceAtLeast(7.5f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                    color = if (country == VerifiedCountry.JP || country == VerifiedCountry.RU) Color.White else Color.White,
                    style = TextStyle(
                        shadow = Shadow(Color.Black.copy(alpha = 0.8f), Offset(0f, 1f), 4f)
                    )
                )
            }
        }

        // Bottom country flag pill (like "🇵🇰 PAKISTAN")
        Row(
            modifier = Modifier
                .offset(y = -(size * 0.04f))
                .clip(RoundedCornerShape(99.dp))
                .background(Color(0xFF0A0A0F).copy(alpha = 0.92f))
                .border(1.2.dp, Brush.horizontalGradient(listOf(primary, accent, wingColor)), RoundedCornerShape(99.dp))
                .padding(horizontal = 10.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = country.flagEmoji, fontSize = (size.value * 0.11f).coerceAtLeast(10f).sp)
            Text(
                text = country.label.uppercase(),
                fontSize = (size.value * 0.085f).coerceAtLeast(8f).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

private fun DrawScope.drawLaurelWing(
    w: Float,
    h: Float,
    leftSide: Boolean,
    wingColor: Color,
    edgeColor: Color
) {
    val dir = if (leftSide) -1f else 1f
    val baseCenterX = w * 0.50f
    for (i in 0..4) {
        val t = i / 4f
        val startX = baseCenterX + dir * (w * (0.24f + t * 0.04f))
        val startY = h * (0.72f - t * 0.10f)
        val tipX = baseCenterX + dir * (w * (0.44f + (1f - kotlin.math.abs(t - 0.5f)) * 0.05f))
        val tipY = h * (0.64f - t * 0.13f)
        val leaf = Path().apply {
            moveTo(startX, startY)
            quadraticTo(
                (startX + tipX) / 2f,
                startY - h * 0.06f,
                tipX,
                tipY
            )
            quadraticTo(
                (startX + tipX) / 2f,
                tipY + h * 0.07f,
                startX,
                startY
            )
            close()
        }
        drawPath(leaf, color = wingColor.copy(alpha = 0.85f - t * 0.1f))
        drawPath(leaf, color = edgeColor.copy(alpha = 0.55f), style = Stroke(width = w * 0.01f))
    }
}

private fun DrawScope.drawFlagPattern(
    country: VerifiedCountry,
    left: Float,
    top: Float,
    width: Float,
    height: Float
) {
    val primary = Color(country.primaryHex)
    val secondary = Color(country.secondaryHex)
    val accent = Color(country.accentHex)

    when (country) {
        VerifiedCountry.PK -> {
            // Left white vertical band + dark green field + white crescent & star
            drawRect(color = secondary, topLeft = Offset(left, top), size = Size(width, height))
            drawRect(color = Color.White, topLeft = Offset(left, top), size = Size(width * 0.24f, height))
            drawRect(color = primary.copy(alpha = 0.55f), topLeft = Offset(left + width * 0.24f, top), size = Size(width * 0.76f, height))
            val cx = left + width * 0.60f
            val cy = top + height * 0.38f
            val r = width * 0.16f
            drawCircle(color = Color.White, radius = r, center = Offset(cx, cy))
            drawCircle(color = Color(0xFF0A5C2B), radius = r * 0.82f, center = Offset(cx + r * 0.28f, cy - r * 0.14f))
            drawCircle(color = Color.White, radius = r * 0.20f, center = Offset(cx + r * 0.62f, cy - r * 0.30f))
        }
        VerifiedCountry.IN -> {
            // Saffron / White / Green horizontal tricolor + Ashoka Chakra wheel
            drawRect(color = primary, topLeft = Offset(left, top), size = Size(width, height * 0.34f))
            drawRect(color = Color.White, topLeft = Offset(left, top + height * 0.34f), size = Size(width, height * 0.32f))
            drawRect(color = accent, topLeft = Offset(left, top + height * 0.66f), size = Size(width, height * 0.34f))
            val cx = left + width * 0.50f
            val cy = top + height * 0.50f
            drawCircle(color = Color(0xFF1E40AF), radius = width * 0.11f, center = Offset(cx, cy), style = Stroke(width = width * 0.028f))
            drawCircle(color = Color(0xFF1E40AF), radius = width * 0.03f, center = Offset(cx, cy))
        }
        VerifiedCountry.BD -> {
            drawRect(color = primary, topLeft = Offset(left, top), size = Size(width, height))
            drawCircle(color = accent, radius = width * 0.22f, center = Offset(left + width * 0.46f, top + height * 0.44f))
        }
        VerifiedCountry.US -> {
            // Alternating red & white stripes + navy canton
            val stripes = 7
            val sh = height / stripes
            for (i in 0 until stripes) {
                drawRect(
                    color = if (i % 2 == 0) secondary else Color.White,
                    topLeft = Offset(left, top + i * sh),
                    size = Size(width, sh + 1f)
                )
            }
            drawRect(color = primary, topLeft = Offset(left, top), size = Size(width * 0.48f, height * 0.50f))
            for (r in 0..2) {
                for (c in 0..2) {
                    drawCircle(
                        color = Color.White,
                        radius = width * 0.025f,
                        center = Offset(left + width * (0.11f + c * 0.13f), top + height * (0.12f + r * 0.12f))
                    )
                }
            }
        }
        VerifiedCountry.GB -> {
            drawRect(color = primary, topLeft = Offset(left, top), size = Size(width, height))
            drawLine(Color.White, Offset(left, top), Offset(left + width, top + height), strokeWidth = width * 0.18f)
            drawLine(Color.White, Offset(left + width, top), Offset(left, top + height), strokeWidth = width * 0.18f)
            drawLine(secondary, Offset(left, top), Offset(left + width, top + height), strokeWidth = width * 0.08f)
            drawLine(secondary, Offset(left + width, top), Offset(left, top + height), strokeWidth = width * 0.08f)
            drawRect(Color.White, Offset(left + width * 0.39f, top), Size(width * 0.22f, height))
            drawRect(Color.White, Offset(left, top + height * 0.36f), Size(width, height * 0.24f))
            drawRect(secondary, Offset(left + width * 0.44f, top), Size(width * 0.12f, height))
            drawRect(secondary, Offset(left, top + height * 0.41f), Size(width, height * 0.14f))
        }
        VerifiedCountry.CA -> {
            drawRect(color = primary, topLeft = Offset(left, top), size = Size(width * 0.27f, height))
            drawRect(color = Color.White, topLeft = Offset(left + width * 0.27f, top), size = Size(width * 0.46f, height))
            drawRect(color = primary, topLeft = Offset(left + width * 0.73f, top), size = Size(width * 0.27f, height))
            val cx = left + width * 0.50f
            val cy = top + height * 0.44f
            val maple = Path().apply {
                moveTo(cx, cy - height * 0.16f)
                lineTo(cx + width * 0.08f, cy - height * 0.02f)
                lineTo(cx + width * 0.14f, cy - height * 0.06f)
                lineTo(cx + width * 0.06f, cy + height * 0.08f)
                lineTo(cx, cy + height * 0.14f)
                lineTo(cx - width * 0.06f, cy + height * 0.08f)
                lineTo(cx - width * 0.14f, cy - height * 0.06f)
                lineTo(cx - width * 0.08f, cy - height * 0.02f)
                close()
            }
            drawPath(maple, color = accent)
        }
        VerifiedCountry.DE -> {
            drawRect(color = primary, topLeft = Offset(left, top), size = Size(width, height * 0.34f))
            drawRect(color = secondary, topLeft = Offset(left, top + height * 0.34f), size = Size(width, height * 0.32f))
            drawRect(color = accent, topLeft = Offset(left, top + height * 0.66f), size = Size(width, height * 0.34f))
        }
        VerifiedCountry.FR -> {
            drawRect(color = primary, topLeft = Offset(left, top), size = Size(width * 0.33f, height))
            drawRect(color = Color.White, topLeft = Offset(left + width * 0.33f, top), size = Size(width * 0.34f, height))
            drawRect(color = accent, topLeft = Offset(left + width * 0.67f, top), size = Size(width * 0.33f, height))
        }
        VerifiedCountry.TR -> {
            drawRect(brush = Brush.verticalGradient(listOf(primary, secondary)), topLeft = Offset(left, top), size = Size(width, height))
            val cx = left + width * 0.45f
            val cy = top + height * 0.42f
            val r = width * 0.17f
            drawCircle(color = Color.White, radius = r, center = Offset(cx, cy))
            drawCircle(color = primary, radius = r * 0.80f, center = Offset(cx + r * 0.32f, cy))
            drawCircle(color = Color.White, radius = r * 0.22f, center = Offset(cx + r * 0.90f, cy))
        }
        VerifiedCountry.AE -> {
            drawRect(color = primary, topLeft = Offset(left + width * 0.26f, top), size = Size(width * 0.74f, height * 0.34f))
            drawRect(color = Color.White, topLeft = Offset(left + width * 0.26f, top + height * 0.34f), size = Size(width * 0.74f, height * 0.32f))
            drawRect(color = accent, topLeft = Offset(left + width * 0.26f, top + height * 0.66f), size = Size(width * 0.74f, height * 0.34f))
            drawRect(color = Color(0xFFDC2626), topLeft = Offset(left, top), size = Size(width * 0.26f, height))
        }
        VerifiedCountry.SA -> {
            drawRect(brush = Brush.verticalGradient(listOf(secondary, primary)), topLeft = Offset(left, top), size = Size(width, height))
            drawRoundRect(
                color = Color.White.copy(alpha = 0.85f),
                topLeft = Offset(left + width * 0.24f, top + height * 0.30f),
                size = Size(width * 0.52f, height * 0.06f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.9f),
                topLeft = Offset(left + width * 0.30f, top + height * 0.42f),
                size = Size(width * 0.40f, height * 0.045f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
        VerifiedCountry.CN -> {
            drawRect(brush = Brush.verticalGradient(listOf(secondary, primary)), topLeft = Offset(left, top), size = Size(width, height))
            drawCircle(color = accent, radius = width * 0.11f, center = Offset(left + width * 0.28f, top + height * 0.34f))
            for (i in 0..3) {
                val angle = -0.7f + i * 0.45f
                drawCircle(
                    color = accent,
                    radius = width * 0.032f,
                    center = Offset(
                        left + width * 0.28f + cos(angle) * width * 0.21f,
                        top + height * 0.34f + sin(angle) * width * 0.18f
                    )
                )
            }
        }
        VerifiedCountry.RU -> {
            drawRect(color = Color.White, topLeft = Offset(left, top), size = Size(width, height * 0.34f))
            drawRect(color = secondary, topLeft = Offset(left, top + height * 0.34f), size = Size(width, height * 0.32f))
            drawRect(color = accent, topLeft = Offset(left, top + height * 0.66f), size = Size(width, height * 0.34f))
        }
        VerifiedCountry.JP -> {
            drawRect(color = Color.White, topLeft = Offset(left, top), size = Size(width, height))
            drawCircle(color = accent, radius = width * 0.21f, center = Offset(left + width * 0.50f, top + height * 0.46f))
        }
        VerifiedCountry.AU -> {
            drawRect(color = primary, topLeft = Offset(left, top), size = Size(width, height))
            drawRect(color = Color.White, topLeft = Offset(left, top), size = Size(width * 0.48f, height * 0.45f))
            drawRect(color = accent, topLeft = Offset(left + width * 0.19f, top), size = Size(width * 0.10f, height * 0.45f))
            drawRect(color = accent, topLeft = Offset(left, top + height * 0.17f), size = Size(width * 0.48f, height * 0.11f))
            drawCircle(color = Color.White, radius = width * 0.045f, center = Offset(left + width * 0.72f, top + height * 0.36f))
            drawCircle(color = Color.White, radius = width * 0.035f, center = Offset(left + width * 0.80f, top + height * 0.56f))
            drawCircle(color = Color.White, radius = width * 0.040f, center = Offset(left + width * 0.62f, top + height * 0.62f))
        }
        VerifiedCountry.BR -> {
            drawRect(color = primary, topLeft = Offset(left, top), size = Size(width, height))
            val diamond = Path().apply {
                moveTo(left + width * 0.50f, top + height * 0.14f)
                lineTo(left + width * 0.86f, top + height * 0.48f)
                lineTo(left + width * 0.50f, top + height * 0.82f)
                lineTo(left + width * 0.14f, top + height * 0.48f)
                close()
            }
            drawPath(diamond, color = secondary)
            drawCircle(color = accent, radius = width * 0.16f, center = Offset(left + width * 0.50f, top + height * 0.48f))
            drawLine(
                color = Color.White,
                start = Offset(left + width * 0.35f, top + height * 0.45f),
                end = Offset(left + width * 0.65f, top + height * 0.51f),
                strokeWidth = width * 0.035f
            )
        }
        VerifiedCountry.NL -> {
            drawRect(color = primary, topLeft = Offset(left, top), size = Size(width, height * 0.34f))
            drawRect(color = Color.White, topLeft = Offset(left, top + height * 0.34f), size = Size(width, height * 0.32f))
            drawRect(color = accent, topLeft = Offset(left, top + height * 0.66f), size = Size(width, height * 0.34f))
        }
        VerifiedCountry.GLOBAL -> {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(primary, secondary, accent),
                    start = Offset(left, top),
                    end = Offset(left + width, top + height)
                ),
                topLeft = Offset(left, top),
                size = Size(width, height)
            )
        }
    }
}

@Composable
fun VerificationBadgeChip(
    label: String = "Verified",
    country: VerifiedCountry = VerifiedCountry.GLOBAL,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val effectiveAccent = if (country == VerifiedCountry.GLOBAL) accent else Color(country.secondaryHex)
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(effectiveAccent.copy(alpha = 0.16f))
            .border(1.dp, effectiveAccent.copy(alpha = 0.45f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        VeloVerifiedBadge(size = 14.dp, country = country, tint = accent)
        Text(
            text = if (country == VerifiedCountry.GLOBAL) label else "${country.flagEmoji} $label",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
