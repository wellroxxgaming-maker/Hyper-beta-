package com.example.ui.components

import android.media.MediaPlayer
import android.net.Uri
import android.widget.VideoView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.CleanYourTvWallpapers
import com.example.ui.theme.TvObsidian
import java.io.File

/**
 * CleanYourTV wallpaper layer + Live Motion / Live Video wallpaper with independent volume control
 * + dynamic app-focus radial background color shifting.
 */
@Composable
fun DynamicBackgroundLayer(
    selectedWallpaperId: String,
    customWallpaperPath: String?,
    liveVideoWallpaperUri: String?,
    liveWallpaperSoundEnabled: Boolean,
    liveWallpaperVolume: Float,
    isLauncherForeground: Boolean,
    focusedAccentColor: Color,
    dynamicFocusShiftEnabled: Boolean,
    lowRamSafe: Boolean,
    modifier: Modifier = Modifier
) {
    val preset = CleanYourTvWallpapers.findById(selectedWallpaperId)
    val animatedFocusColor by animateColorAsState(
        targetValue = if (dynamicFocusShiftEnabled) focusedAccentColor else Color(preset.accentHex),
        animationSpec = tween(durationMillis = if (lowRamSafe) 260 else 520),
        label = "dynamic_focus_bg"
    )

    val liveDriftScale = if (preset.isLiveAnimated && !lowRamSafe) {
        val transition = rememberInfiniteTransition(label = "live_wall_drift")
        val drift by transition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 14_000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "live_drift_scale"
        )
        drift
    } else 1.0f

    val liveHueShift = if (preset.isLiveAnimated && preset.drawableRes == null) {
        val transition = rememberInfiniteTransition(label = "live_prism_bg")
        val hue by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (lowRamSafe) 18_000 else 11_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "live_prism_hue"
        )
        hue
    } else 0f

    Box(modifier = modifier.fillMaxSize().background(TvObsidian)) {
        val customFile = customWallpaperPath?.let { File(it) }?.takeIf { it.exists() }
        val effectiveVol = if (liveWallpaperSoundEnabled && isLauncherForeground) liveWallpaperVolume.coerceIn(0f, 1f) else 0f

        if (selectedWallpaperId == "custom_live_video" && !liveVideoWallpaperUri.isNullOrBlank()) {
            LiveVideoWallpaperView(
                uriString = liveVideoWallpaperUri,
                volume = effectiveVol,
                isActive = isLauncherForeground
            )
        } else if (selectedWallpaperId == "custom_ai" && customFile != null) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(customFile)
                    .crossfade(!lowRamSafe)
                    .size(if (lowRamSafe) 960 else 1280, if (lowRamSafe) 540 else 720)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (preset.drawableRes != null) {
            Image(
                painter = painterResource(id = preset.drawableRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = liveDriftScale
                        scaleY = liveDriftScale
                    }
            )
        } else {
            val baseStart = when {
                preset.isLiveAnimated -> Color.hsv(liveHueShift, 0.72f, 0.62f)
                preset.isDynamicOnly -> animatedFocusColor
                else -> Color(preset.gradientStart)
            }
            val baseMid = if (preset.isLiveAnimated) {
                Color.hsv((liveHueShift + 55f) % 360f, 0.65f, 0.28f)
            } else {
                Color(preset.gradientMid)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                baseStart.copy(alpha = 0.78f),
                                baseMid,
                                Color(preset.gradientEnd)
                            )
                        )
                    )
            )
        }

        // Dynamic radial app-focus glow (CleanYourTV + reference TV photo)
        val glowAlpha = when {
            preset.isDynamicOnly -> 0.68f
            dynamicFocusShiftEnabled -> 0.42f
            else -> 0.16f
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            animatedFocusColor.copy(alpha = glowAlpha),
                            animatedFocusColor.copy(alpha = glowAlpha * 0.35f),
                            Color.Transparent
                        ),
                        center = Offset(320f, 240f),
                        radius = 1150f
                    )
                )
        )

        // Bottom readability scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x66040914),
                            Color(0x22040914),
                            Color(0xAA040812),
                            Color(0xE003060E)
                        )
                    )
                )
        )
    }
}

@Composable
private fun LiveVideoWallpaperView(
    uriString: String,
    volume: Float,
    isActive: Boolean
) {
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var playbackFailed by remember { mutableStateOf(false) }

    LaunchedEffect(volume, isActive) {
        runCatching {
            mediaPlayerRef?.setVolume(volume, volume)
            if (isActive) {
                videoViewRef?.let { if (!it.isPlaying) it.start() }
            } else {
                videoViewRef?.pause()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { videoViewRef?.stopPlayback() }
            mediaPlayerRef = null
        }
    }

    if (playbackFailed) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF0D47A1), Color(0xFF07122A), Color(0xFF030712))
                    )
                )
        )
    } else {
        AndroidView(
            factory = { ctx ->
                VideoView(ctx).apply {
                    videoViewRef = this
                    setOnPreparedListener { mp ->
                        mediaPlayerRef = mp
                        mp.isLooping = true
                        mp.setVolume(volume, volume)
                        if (isActive) start()
                    }
                    setOnErrorListener { _, _, _ ->
                        playbackFailed = true
                        true
                    }
                }
            },
            update = { vv ->
                videoViewRef = vv
                if (vv.tag != uriString) {
                    vv.tag = uriString
                    runCatching {
                        vv.setVideoURI(Uri.parse(uriString))
                        if (isActive) vv.start()
                    }.onFailure { playbackFailed = true }
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}
