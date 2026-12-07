package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CleanYourTvWallpapers
import com.example.data.ClimateWeatherState
import com.example.data.ScreenSaverStyle
import com.example.viewmodel.ClockHudState
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * CleanYourTV-inspired Screen Saver (OLED Burn-In Safe Clock Drift, Ambient Artwork Drift,
 * and Monochrome Flowing Wave). Any TV remote key press or touch immediately wakes Home.
 */
@Composable
fun ScreenSaverOverlay(
    style: ScreenSaverStyle,
    clockHud: ClockHudState,
    climateWeather: ClimateWeatherState,
    onWake: () -> Unit
) {
    BackHandler(onBack = onWake)

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val transition = rememberInfiniteTransition(label = "cleanyourtv_screensaver")
    val driftPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 36_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "oled_drift_phase"
    )
    val kenBurnsScale by transition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "artwork_ken_burns"
    )

    val artworkIds = remember {
        CleanYourTvWallpapers.all.mapNotNull { it.drawableRes }
    }
    var artworkIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(style, artworkIds.size) {
        if (style == ScreenSaverStyle.AMBIENT_GLASS_GALLERY && artworkIds.isNotEmpty()) {
            while (true) {
                delay(18_000L)
                artworkIndex = (artworkIndex + 1) % artworkIds.size
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focusRequester)
            .focusable()
            .clickable(onClick = onWake)
            .testTag("cleanyourtv_screensaver_overlay"),
        contentAlignment = Alignment.Center
    ) {
        when (style) {
            ScreenSaverStyle.AMBIENT_GLASS_GALLERY -> {
                if (artworkIds.isNotEmpty()) {
                    Image(
                        painter = painterResource(id = artworkIds[artworkIndex]),
                        contentDescription = "CleanYourTV Ambient Screen Saver",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = kenBurnsScale
                                scaleY = kenBurnsScale
                            }
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0x66000000), Color(0x99000000), Color(0xCC000000))
                                )
                            )
                    )
                }
            }

            ScreenSaverStyle.MONOCHROME_WAVE_FLOW -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    for (ribbon in 0..3) {
                        val path = Path()
                        val baseY = h * (0.34f + ribbon * 0.12f)
                        val amp = 24f + ribbon * 11f
                        var x = 0f
                        while (x <= w) {
                            val y = baseY + sin((x / w) * 2.0 * PI + driftPhase * (1f + ribbon * 0.35f)).toFloat() * amp
                            if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                            x += 24f
                        }
                        drawPath(
                            path = path,
                            color = Color.White.copy(alpha = 0.22f - ribbon * 0.04f),
                            style = Stroke(width = (3.5f - ribbon * 0.6f).dp.toPx())
                        )
                    }
                    // Soft subtle glow spot
                    val cx = w * 0.5f + cos(driftPhase) * (w * 0.2f)
                    val cy = h * 0.5f + sin(driftPhase) * (h * 0.14f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.10f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = h * 0.5f
                        ),
                        radius = h * 0.5f,
                        center = Offset(cx, cy)
                    )
                }
            }

            ScreenSaverStyle.MINIMAL_CLOCK_DRIFT, ScreenSaverStyle.OFF -> Unit
        }

        // Floating Burn-In Safe CleanYourTV Clock + Date + Climate
        val offsetX = (cos(driftPhase) * 90f).roundToInt()
        val offsetY = (sin(driftPhase) * 44f).roundToInt()

        Column(
            modifier = Modifier
                .offset { IntOffset(offsetX, offsetY) }
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = clockHud.timeText,
                color = Color.White,
                fontSize = 82.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-2).sp
            )
            val climateText = climateWeather.temperatureC?.let {
                "$it°C ${climateWeather.conditionLabel}"
            } ?: climateWeather.conditionLabel
            Text(
                text = "${clockHud.dateText}  •  $climateText",
                color = Color(0xFFD0D0D0),
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "iHome Apple • CleanYourTV Screen Saver — Press any key to wake",
                color = Color(0xFF7D7D7D),
                fontSize = 12.sp
            )
        }
    }
}
