package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class VeloExtraColors(
    val glassBorder: Color = GlassBorder,
    val glassBorderStrong: Color = GlassBorderStrong,
    val glassElevated: Color = GlassCardElevated,
    val cyan: Color = CyberCyan,
    val violet: Color = SoftViolet,
    val rose: Color = CoralRose,
    val emerald: Color = EmeraldLive,
    val amber: Color = AmberWarn,
    val textTertiary: Color = TextTertiary,
    val scrim: Color = ScrimObsidian
)

val LocalVeloColors = staticCompositionLocalOf { VeloExtraColors() }

private val VeloObsidianColorScheme = darkColorScheme(
    primary = ElectricIndigo,
    onPrimary = Color.White,
    primaryContainer = IndigoContainer,
    onPrimaryContainer = IndigoBright,
    secondary = CyberCyan,
    onSecondary = MidnightObsidian,
    secondaryContainer = Color(0xFF102A34),
    onSecondaryContainer = CyberCyan,
    tertiary = SoftViolet,
    onTertiary = MidnightObsidian,
    background = MidnightObsidian,
    onBackground = TextPrimary,
    surface = DeepSurface,
    onSurface = TextPrimary,
    surfaceVariant = GlassCardSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = MidnightObsidian,
    surfaceContainerLow = DeepSurface,
    surfaceContainer = GlassCardSurface,
    surfaceContainerHigh = GlassCardElevated,
    surfaceContainerHighest = Color(0xFF262637),
    outline = GlassBorder,
    outlineVariant = Color(0xFF20202E),
    error = CoralRose,
    onError = Color.White
)

private val VeloSlateDarkColorScheme = darkColorScheme(
    primary = ElectricIndigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF292E5C),
    onPrimaryContainer = IndigoBright,
    secondary = CyberCyan,
    onSecondary = SlateBg,
    secondaryContainer = Color(0xFF14313D),
    onSecondaryContainer = CyberCyan,
    tertiary = SoftViolet,
    onTertiary = SlateBg,
    background = SlateBg,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = SlateBg,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = SlateCard,
    surfaceContainerHigh = SlateCardElevated,
    surfaceContainerHighest = Color(0xFF333B54),
    outline = SlateBorder,
    outlineVariant = Color(0xFF252C42),
    error = CoralRose,
    onError = Color.White
)

private val VeloLightColorScheme = lightColorScheme(
    primary = ElectricIndigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E2FF),
    onPrimaryContainer = IndigoDeep,
    secondary = Color(0xFF0891B2),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF155E75),
    tertiary = Color(0xFF7C3AED),
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightCard,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBg,
    surfaceContainer = LightCard,
    surfaceContainerHigh = LightCardElevated,
    surfaceContainerHighest = Color(0xFFE2E7F3),
    outline = LightBorder,
    outlineVariant = LightBorderStrong,
    error = Color(0xFFE11D48),
    onError = Color.White
)

private val VeloShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VeloTheme(
    themeMode: String = "obsidian",
    languageCode: String = "en",
    applySystemBars: Boolean = true,
    content: @Composable () -> Unit
) {
    val isLight = themeMode == "light"
    val colorScheme = when (themeMode) {
        "light" -> VeloLightColorScheme
        "dark" -> VeloSlateDarkColorScheme
        else -> VeloObsidianColorScheme
    }
    val extraColors = when (themeMode) {
        "light" -> VeloExtraColors(
            glassBorder = LightBorder,
            glassBorderStrong = LightBorderStrong,
            glassElevated = LightCardElevated,
            textTertiary = LightTextTertiary,
            scrim = Color(0xB80F172A)
        )
        "dark" -> VeloExtraColors(
            glassBorder = SlateBorder,
            glassBorderStrong = Color(0xFF475275),
            glassElevated = SlateCardElevated
        )
        else -> VeloExtraColors()
    }
    val layoutDirection = if (languageCode == "ur") LayoutDirection.Rtl else LayoutDirection.Ltr

    val view = LocalView.current
    if (applySystemBars && !view.isInEditMode) {
        androidx.compose.runtime.LaunchedEffect(view, isLight) {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = isLight
                controller.isAppearanceLightNavigationBars = isLight
            }
        }
    }

    CompositionLocalProvider(
        LocalVeloColors provides extraColors,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = VeloShapes,
            content = content
        )
    }
}
