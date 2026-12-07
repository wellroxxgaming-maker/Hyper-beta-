package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.EdgeLightingStyle
import com.example.data.EdgeSignalMode
import com.example.ui.theme.TvCyanPrimary

/**
 * Full-bleed edge-to-edge TV perimeter lighting (0dp inset right to the outer TV screen bezel).
 * Rules:
 *  - Party Mode OFF & Signal NONE => completely OFF (never clutters Home wallpaper).
 *  - Party Mode ON + Wallpaper Active => PARTY_BREATHING (~1cm / 28.dp soft inward fading breathing border).
 *  - EdgeSignalMode supports: MUSIC_RGB, POLICE_RED_BLUE, ROMANCE_SLOW_MOTION, CINEMA_ACTION_IMPACT, SAD_BASS_DEEP.
 */
@Composable
fun EdgeLightingOverlay(
    partyModeEnabled: Boolean,
    hasVisualWallpaper: Boolean,
    signalMode: EdgeSignalMode,
    style: EdgeLightingStyle,
    focusedAccentColor: Color,
    customRainbowHue: Float = 195f,
    lowRamSafe: Boolean,
    beatLevel: Float = 0f,
    modifier: Modifier = Modifier
) {
    val active = partyModeEnabled || signalMode != EdgeSignalMode.NONE
    if (!active) return

    val infiniteTransition = rememberInfiniteTransition(label = "edge_underglow")
    val hueDuration = when {
        signalMode == EdgeSignalMode.POLICE_RED_BLUE -> 520
        signalMode == EdgeSignalMode.CINEMA_ACTION_IMPACT -> 1400
        signalMode == EdgeSignalMode.ROMANCE_SLOW_MOTION -> 7200
        signalMode == EdgeSignalMode.SAD_BASS_DEEP -> 6400
        signalMode == EdgeSignalMode.MUSIC_RGB -> 2600
        lowRamSafe -> 10500
        style == EdgeLightingStyle.AUDIO_PULSE -> 3600
        else -> 5800
    }
    val hueShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = hueDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "edge_hue"
    )
    val pulseDuration = when (signalMode) {
        EdgeSignalMode.POLICE_RED_BLUE -> 260
        EdgeSignalMode.CINEMA_ACTION_IMPACT -> 560
        EdgeSignalMode.ROMANCE_SLOW_MOTION -> 3600
        EdgeSignalMode.SAD_BASS_DEEP -> 3200
        EdgeSignalMode.MUSIC_RGB -> 950
        EdgeSignalMode.NONE -> if (style == EdgeLightingStyle.PARTY_BREATHING) 2200 else 1900
    }
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = if (signalMode == EdgeSignalMode.POLICE_RED_BLUE) 0.15f else 0.24f,
        targetValue = when {
            signalMode == EdgeSignalMode.POLICE_RED_BLUE -> 0.88f
            signalMode == EdgeSignalMode.CINEMA_ACTION_IMPACT -> 0.78f
            lowRamSafe -> 0.45f
            else -> 0.68f
        },
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = pulseDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "edge_pulse"
    )

    val smoothFocusColor by animateColorAsState(
        targetValue = focusedAccentColor,
        animationSpec = tween(durationMillis = 480),
        label = "edge_focus_color"
    )

    val use1cmBreathing = signalMode == EdgeSignalMode.NONE &&
        (style == EdgeLightingStyle.PARTY_BREATHING || (partyModeEnabled && hasVisualWallpaper))

    val policeRedPhase = hueShift < 180f

    val c1: Color
    val c2: Color
    val c3: Color

    when (signalMode) {
        EdgeSignalMode.POLICE_RED_BLUE -> {
            c1 = if (policeRedPhase) Color(0xFFFF1744) else Color(0xFF2979FF)
            c2 = if (policeRedPhase) Color(0xFF2979FF) else Color(0xFFFF1744)
            c3 = c1
        }
        EdgeSignalMode.MUSIC_RGB -> {
            c1 = Color.hsv(hue = hueShift, saturation = 0.96f, value = 1f)
            c2 = Color.hsv(hue = (hueShift + 120f) % 360f, saturation = 0.96f, value = 1f)
            c3 = Color.hsv(hue = (hueShift + 240f) % 360f, saturation = 0.96f, value = 1f)
        }
        EdgeSignalMode.ROMANCE_SLOW_MOTION -> {
            c1 = Color(0xFFF43F5E)
            c2 = Color(0xFFA855F7)
            c3 = Color(0xFFFB7185)
        }
        EdgeSignalMode.CINEMA_ACTION_IMPACT -> {
            c1 = Color(0xFFFF6D00)
            c2 = Color(0xFFFFD600)
            c3 = Color(0xFFFF1744)
        }
        EdgeSignalMode.SAD_BASS_DEEP -> {
            c1 = Color(0xFF1D4ED8)
            c2 = Color(0xFF312E81)
            c3 = Color(0xFF0EA5E9)
        }
        EdgeSignalMode.NONE -> {
            c1 = when (style) {
                EdgeLightingStyle.PARTY_BREATHING, EdgeLightingStyle.COLOR_LOOP, EdgeLightingStyle.AUDIO_PULSE ->
                    Color.hsv(hue = hueShift, saturation = 0.90f, value = 1f)
                EdgeLightingStyle.DYNAMIC_FOCUS -> smoothFocusColor
                EdgeLightingStyle.CYBER_CYAN -> Color(0xFF00F5B8)
                EdgeLightingStyle.RAINBOW_CUSTOM ->
                    Color.hsv(hue = customRainbowHue.coerceIn(0f, 360f), saturation = 0.90f, value = 1f)
            }
            c2 = when (style) {
                EdgeLightingStyle.PARTY_BREATHING, EdgeLightingStyle.COLOR_LOOP, EdgeLightingStyle.AUDIO_PULSE ->
                    Color.hsv(hue = (hueShift + 110f) % 360f, saturation = 0.90f, value = 1f)
                EdgeLightingStyle.CYBER_CYAN -> TvCyanPrimary
                EdgeLightingStyle.DYNAMIC_FOCUS -> Color.hsv(hue = hueShift, saturation = 0.65f, value = 1f)
                EdgeLightingStyle.RAINBOW_CUSTOM ->
                    Color.hsv(hue = (customRainbowHue + 45f) % 360f, saturation = 0.88f, value = 1f)
            }
            c3 = when (style) {
                EdgeLightingStyle.PARTY_BREATHING, EdgeLightingStyle.COLOR_LOOP, EdgeLightingStyle.AUDIO_PULSE ->
                    Color.hsv(hue = (hueShift + 220f) % 360f, saturation = 0.90f, value = 1f)
                EdgeLightingStyle.CYBER_CYAN -> Color(0xFF3B82F6)
                EdgeLightingStyle.DYNAMIC_FOCUS -> smoothFocusColor
                EdgeLightingStyle.RAINBOW_CUSTOM ->
                    Color.hsv(hue = (customRainbowHue + 315f) % 360f, saturation = 0.88f, value = 1f)
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        // Real-time music beat reactivity amplifies pulse & border sweep smoothly
        val beatBoost = beatLevel.coerceIn(0f, 1f)
        val effectivePulse = (pulseAlpha + beatBoost * 0.30f).coerceIn(0.16f, 0.96f)
        // ~1 cm inward soft fading breathing border when Party Mode + Wallpaper is active
        val oneCmPx = 28.dp.toPx()
        val band = if (use1cmBreathing) {
            oneCmPx * (0.85f + effectivePulse * 0.35f + beatBoost * 0.28f)
        } else {
            ((size.minDimension * 0.048f) * (1f + beatBoost * 0.38f)).coerceIn(18f, 60f)
        }
        val railWidth = ((size.minDimension * 0.006f) * (1f + beatBoost * 0.45f)).coerceIn(3f, 8f)
        val aTop = (effectivePulse * 0.92f).coerceAtMost(0.95f)
        val aBottom = (effectivePulse * 1.05f).coerceAtMost(0.92f)

        // 1. Soft inward-fading ambient border extending flush from all 4 outer screen edges
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(c1.copy(alpha = aTop), Color.Transparent),
                startY = 0f,
                endY = band
            ),
            topLeft = Offset.Zero,
            size = Size(size.width, band)
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, c2.copy(alpha = aBottom)),
                startY = size.height - band,
                endY = size.height
            ),
            topLeft = Offset(0f, size.height - band),
            size = Size(size.width, band)
        )
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(c1.copy(alpha = aTop * 0.95f), Color.Transparent),
                startX = 0f,
                endX = band
            ),
            topLeft = Offset.Zero,
            size = Size(band, size.height)
        )
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, c3.copy(alpha = aTop * 0.95f)),
                startX = size.width - band,
                endX = size.width
            ),
            topLeft = Offset(size.width - band, 0f),
            size = Size(band, size.height)
        )

        // 2. Crisp luminous outer TV bezel rail running flush along all 4 physical screen edges
        drawRect(
            brush = Brush.sweepGradient(
                colors = listOf(
                    c1.copy(alpha = 0.94f),
                    c2.copy(alpha = 0.94f),
                    c3.copy(alpha = 0.94f),
                    c1.copy(alpha = 0.94f)
                ),
                center = Offset(size.width / 2f, size.height / 2f)
            ),
            topLeft = Offset(railWidth / 2f, railWidth / 2f),
            size = Size(size.width - railWidth, size.height - railWidth),
            style = Stroke(width = railWidth)
        )
    }
}
