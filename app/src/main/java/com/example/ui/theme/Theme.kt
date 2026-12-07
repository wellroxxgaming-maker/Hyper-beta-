package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.ColorContrastMode

val LocalBlindHighContrast = compositionLocalOf { false }
val LocalContrastMode = compositionLocalOf { ColorContrastMode.STANDARD }
val LocalLauncherAccentColor = compositionLocalOf { TvCyanPrimary }

private val TvDarkColorScheme = darkColorScheme(
    primary = TvCyanPrimary,
    onPrimary = TvObsidian,
    primaryContainer = TvCobaltSecondary,
    onPrimaryContainer = TvTextPrimary,
    secondary = TvEmeraldAccent,
    onSecondary = TvObsidian,
    tertiary = TvAmberWarm,
    onTertiary = TvObsidian,
    background = TvObsidian,
    onBackground = TvTextPrimary,
    surface = TvDeepNavy,
    onSurface = TvTextPrimary,
    surfaceVariant = TvGlassElevated,
    onSurfaceVariant = TvTextSecondary,
    outline = TvGlassBorder,
    error = TvCoralError,
    onError = TvObsidian
)

private val BlindHighContrastColorScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    primaryContainer = Color.Black,
    onPrimaryContainer = Color.White,
    secondary = Color.White,
    onSecondary = Color.Black,
    tertiary = Color.White,
    onTertiary = Color.Black,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color.Black,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF0A0A0A),
    onSurfaceVariant = Color.White,
    outline = Color.White,
    error = Color.White,
    onError = Color.Black
)

@Composable
fun IHomeAppleTheme(
    contrastMode: ColorContrastMode = ColorContrastMode.STANDARD,
    accentColor: Color = TvCyanPrimary,
    content: @Composable () -> Unit
) {
    val isBlindBw = contrastMode == ColorContrastMode.BLIND_BW
    val scheme = if (isBlindBw) {
        BlindHighContrastColorScheme
    } else {
        TvDarkColorScheme.copy(primary = accentColor)
    }

    CompositionLocalProvider(
        LocalBlindHighContrast provides isBlindBw,
        LocalContrastMode provides contrastMode,
        LocalLauncherAccentColor provides if (isBlindBw) Color.White else accentColor
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography,
            content = content
        )
    }
}
