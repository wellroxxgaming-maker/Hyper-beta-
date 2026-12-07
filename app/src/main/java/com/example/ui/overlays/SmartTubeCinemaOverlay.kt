package com.example.ui.overlays

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CarCrash
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.CinemaImmersionState
import com.example.data.CinemaSceneType
import com.example.data.CreatorLinks
import com.example.data.LauncherSettingsState
import com.example.ui.components.TvActionChip
import kotlinx.coroutines.delay
import java.net.URLEncoder
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full Inbuilt SmartTube Cinema App inside iHome Apple:
 * - Play & search any YouTube movie/clip directly inside iHome Apple with SmartTube TV OSD.
 * - Real-time AI Cinema Scene Engine (Google Gemini + Live Sub-Bass FFT Transient Detector):
 *   * Romantic Scene -> Rose-Gold glow + smooth 0.75x Cinematic Slow-Motion
 *   * Action / Killing Scene -> Crimson pulse + deep room bass + micro impact tremor
 *   * Vehicle Flip / Car Crash Scene -> Amber/Red shockwave + REAL screen shake & vehicle-roll tilt!
 * - Built-in 3D Room Surround, Deep Bass, Stereo L/R Balance & 1x/2x/3x Remote Key Editor access!
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SmartTubeCinemaOverlay(
    initialQuery: String,
    initialVideoId: String,
    settings: LauncherSettingsState,
    cinemaState: CinemaImmersionState,
    onAnalyzeMediaWithGemini: (String) -> Unit,
    onSelectCinemaScene: (CinemaSceneType) -> Unit,
    onUpdateCinemaAudio: (
        aiAuto: Boolean?,
        bass: Int?,
        surround: Int?,
        balance: Float?,
        autoSlowMo: Boolean?,
        crashShake: Boolean?
    ) -> Unit,
    onSetSlowMotionRate: (Float) -> Unit,
    onOpenButtonMapper: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    var searchQuery by rememberSaveable { mutableStateOf(initialQuery) }
    var activeUrl by rememberSaveable {
        mutableStateOf(
            when {
                initialVideoId.isNotBlank() ->
                    "https://m.youtube.com/watch?v=$initialVideoId"
                initialQuery.isNotBlank() ->
                    "https://m.youtube.com/results?search_query=${URLEncoder.encode(initialQuery, "UTF-8")}"
                else ->
                    "https://m.youtube.com/results?search_query=Malayalam+Action+Cinema+4K+Scenes"
            }
        )
    }
    var showCinemaControls by rememberSaveable { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val backFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { backFocus.requestFocus() }
        val titleToAnalyze = initialQuery.ifBlank {
            if (initialVideoId == CreatorLinks.GUIDANCE_VIDEO_ID) "iHome Apple Guidance" else "Cinema Movie Stream"
        }
        onAnalyzeMediaWithGemini(titleToAnalyze)
    }

    // Apply live playback slow-motion rate directly to HTML5 video elements inside SmartTube WebView
    val targetPlaybackRate = if (settings.cinemaAutoSlowMoEnabled) {
        cinemaState.slowMotionRate.coerceIn(0.5f, 1.25f)
    } else {
        1.0f
    }

    LaunchedEffect(targetPlaybackRate, webViewRef) {
        val js = """
            (function() {
                var rate = $targetPlaybackRate;
                document.querySelectorAll('video').forEach(function(v) {
                    try { v.playbackRate = rate; } catch(e) {}
                });
            })();
        """.trimIndent()
        repeat(3) {
            webViewRef?.evaluateJavascript(js, null)
            delay(500L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.onPause()
                webViewRef?.destroy()
            }
            webViewRef = null
        }
    }

    // Real Vehicle-Flip / Car-Crash Screen Shake & Tilt-Roll Physics Animator!
    val shakeAllowed = settings.cinemaCrashShakeEnabled && cinemaState.liveShakeIntensity > 0.04f
    var shakePhase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(shakeAllowed, cinemaState.liveShakeIntensity) {
        if (!shakeAllowed) {
            shakePhase = 0f
            return@LaunchedEffect
        }
        while (true) {
            shakePhase += 0.62f
            delay(28L)
        }
    }

    val shakeIntensity = if (shakeAllowed) cinemaState.liveShakeIntensity.coerceIn(0f, 1f) else 0f
    val shakeTx = if (shakeIntensity > 0f) sin(shakePhase * 3.1f) * 26f * shakeIntensity else 0f
    val shakeTy = if (shakeIntensity > 0f) cos(shakePhase * 2.7f) * 18f * shakeIntensity else 0f
    val vehicleRollDeg = if (cinemaState.activeScene == CinemaSceneType.VEHICLE_CRASH_FLIP && shakeIntensity > 0f) {
        sin(shakePhase * 1.45f) * 4.2f * shakeIntensity
    } else if (cinemaState.activeScene == CinemaSceneType.ACTION_KILLING && shakeIntensity > 0f) {
        sin(shakePhase * 2.4f) * 1.3f * shakeIntensity
    } else 0f
    val zoomPad = if (shakeIntensity > 0f) 1f + (0.06f * shakeIntensity) else 1f

    // Perimeter Scene-Matched Cinema Glow
    val glowTransition = rememberInfiniteTransition(label = "smarttube_cinema_glow")
    val glowPulse by glowTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (cinemaState.activeScene) {
                    CinemaSceneType.VEHICLE_CRASH_FLIP -> 260
                    CinemaSceneType.ACTION_KILLING -> 520
                    CinemaSceneType.ROMANTIC_SLOW_MO -> 2200
                    else -> 1400
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )
    val sceneAccent = Color(cinemaState.activeScene.accentHex)
    val sceneSecondary = Color(cinemaState.activeScene.secondaryHex)

    fun loadSearch(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        searchQuery = clean
        val encoded = URLEncoder.encode(clean, "UTF-8")
        activeUrl = "https://m.youtube.com/results?search_query=$encoded"
        webViewRef?.loadUrl(activeUrl)
        onAnalyzeMediaWithGemini(clean)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clipToBounds()
            .focusGroup()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("smarttube_cinema_overlay")
    ) {
        // 1. Live SmartTube Video Viewport with Real Vehicle-Flip Shake & Tilt Physics
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = shakeTx
                    translationY = shakeTy
                    rotationZ = vehicleRollDeg
                    scaleX = zoomPad
                    scaleY = zoomPad
                }
        ) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        webViewRef = this
                        setBackgroundColor(AndroidColor.BLACK)
                        this.settings.javaScriptEnabled = true
                        this.settings.domStorageEnabled = true
                        this.settings.mediaPlaybackRequiresUserGesture = false
                        this.settings.loadWithOverviewMode = true
                        this.settings.useWideViewPort = true
                        this.settings.cacheMode = WebSettings.LOAD_DEFAULT
                        this.settings.userAgentString =
                            "Mozilla/5.0 (Linux; Android 13; Android TV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                val pageTitle = view?.title.orEmpty().replace("- YouTube", "").trim()
                                if (pageTitle.length > 3 && settings.cinemaAiAutoEnabled) {
                                    onAnalyzeMediaWithGemini(pageTitle)
                                }
                                // Keep playback rate synced on page loads
                                view?.evaluateJavascript(
                                    "document.querySelectorAll('video').forEach(function(v){ v.playbackRate = $targetPlaybackRate; });",
                                    null
                                )
                            }
                        }
                        loadUrl(activeUrl)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // 2. Scene-Matched Cinema Perimeter Lighting Frame (flush inside SmartTube Cinema)
        if (settings.cinemaAiAutoEnabled || cinemaState.activeScene != CinemaSceneType.AUTO_STANDARD) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                sceneAccent.copy(alpha = 0.22f * glowPulse),
                                Color.Transparent,
                                Color.Transparent,
                                sceneSecondary.copy(alpha = 0.26f * glowPulse)
                            )
                        )
                    )
            )
        }

        // 3. Top SmartTube Cinema OSD Bar + Search + AI Scene Status Pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xE8000000), Color(0x99000000), Color.Transparent)
                    )
                )
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = sceneAccent
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SmartDisplay,
                                contentDescription = "SmartTube Cinema",
                                tint = Color.Black,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "SMARTTUBE CINEMA • ${cinemaState.activeScene.badge}",
                                color = Color.Black,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Text(
                        text = "Speed: ${targetPlaybackRate}x  •  Bass: ${settings.cinemaBassPercent}%  •  3D Surround: ${settings.cinemaSurroundPercent}%",
                        color = Color(0xFFE0E0E0),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TvActionChip(
                        label = if (showCinemaControls) "Hide Cinema OSD" else "Cinema AI & Audio",
                        icon = Icons.Rounded.Tune,
                        selected = showCinemaControls,
                        onClick = { showCinemaControls = !showCinemaControls },
                        testTag = "smarttube_toggle_osd"
                    )
                    TvActionChip(
                        label = "Remote Keys (1x/2x/3x)",
                        icon = Icons.Rounded.Gamepad,
                        onClick = onOpenButtonMapper,
                        testTag = "smarttube_open_keymapper"
                    )
                    TvActionChip(
                        label = "Exit",
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        onClick = onClose,
                        modifier = Modifier.focusRequester(backFocus),
                        testTag = "smarttube_cinema_exit"
                    )
                }
            }

            AnimatedVisibility(visible = showCinemaControls) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                "Search movies, car crash stunts, romantic scenes, songs…",
                                color = Color(0xFF9A9A9A),
                                fontSize = 12.sp
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { loadSearch(searchQuery) }),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color.White,
                            focusedContainerColor = Color(0xCC121212),
                            unfocusedContainerColor = Color(0xAA121212)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("smarttube_search_input")
                    )
                    TvActionChip(
                        label = "Search",
                        icon = Icons.Rounded.Search,
                        selected = true,
                        onClick = { loadSearch(searchQuery) },
                        testTag = "smarttube_search_btn"
                    )
                    TvActionChip(
                        label = "Action / Crash Clips",
                        onClick = { loadSearch("4K Car Crash Flip Action Movie Scene") }
                    )
                    TvActionChip(
                        label = "Romantic Slow-Mo",
                        onClick = { loadSearch("Malayalam Romantic Movie Scene 4K") }
                    )
                    TvActionChip(
                        label = "Well ROXX",
                        onClick = { loadSearch("Trucker of Well ROXX") }
                    )
                }
            }
        }

        // 4. Bottom AI Scene Detector, Slow-Motion, Crash Shake & Surround Bass Deck
        AnimatedVisibility(
            visible = showCinemaControls,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
        ) {
            Surface(
                color = Color(0xE60B0B0B),
                border = BorderStroke(1.dp, sceneAccent.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Row A: Live AI Cinema Scene Selector (Auto / Romantic Slow-Mo / Action Killing / Car Crash Shake)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TvActionChip(
                                label = if (settings.cinemaAiAutoEnabled) "AI Auto-Detect: ON" else "AI Auto-Detect: OFF",
                                icon = Icons.Rounded.AutoAwesome,
                                selected = settings.cinemaAiAutoEnabled,
                                onClick = {
                                    onUpdateCinemaAudio(!settings.cinemaAiAutoEnabled, null, null, null, null, null)
                                },
                                testTag = "cinema_ai_auto_toggle"
                            )
                            TvActionChip(
                                label = "Romantic Slow-Mo",
                                icon = Icons.Rounded.Favorite,
                                selected = cinemaState.activeScene == CinemaSceneType.ROMANTIC_SLOW_MO,
                                onClick = { onSelectCinemaScene(CinemaSceneType.ROMANTIC_SLOW_MO) },
                                testTag = "cinema_scene_romance"
                            )
                            TvActionChip(
                                label = "Action / Killing",
                                icon = Icons.Rounded.LocalFireDepartment,
                                selected = cinemaState.activeScene == CinemaSceneType.ACTION_KILLING,
                                onClick = { onSelectCinemaScene(CinemaSceneType.ACTION_KILLING) },
                                testTag = "cinema_scene_action"
                            )
                            TvActionChip(
                                label = "Car Flip Shake",
                                icon = Icons.Rounded.CarCrash,
                                selected = cinemaState.activeScene == CinemaSceneType.VEHICLE_CRASH_FLIP,
                                onClick = { onSelectCinemaScene(CinemaSceneType.VEHICLE_CRASH_FLIP) },
                                testTag = "cinema_scene_crash"
                            )
                            TvActionChip(
                                label = "Normal",
                                selected = cinemaState.activeScene == CinemaSceneType.AUTO_STANDARD,
                                onClick = { onSelectCinemaScene(CinemaSceneType.AUTO_STANDARD) },
                                testTag = "cinema_scene_normal"
                            )
                        }

                        TvActionChip(
                            label = if (isPlaying) "Pause" else "Play",
                            icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            onClick = {
                                isPlaying = !isPlaying
                                val js = if (isPlaying) {
                                    "document.querySelectorAll('video').forEach(function(v){ v.play(); });"
                                } else {
                                    "document.querySelectorAll('video').forEach(function(v){ v.pause(); });"
                                }
                                webViewRef?.evaluateJavascript(js, null)
                            },
                            testTag = "smarttube_cinema_play_pause"
                        )
                    }

                    // Row B: Real Slow-Motion Speed + Room Surround + Deep Bass + Balance + Crash Shake Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TvActionChip(
                            label = "Slow-Mo ${targetPlaybackRate}x",
                            icon = Icons.Rounded.SlowMotionVideo,
                            selected = targetPlaybackRate < 0.95f,
                            onClick = {
                                val nextRate = when {
                                    targetPlaybackRate >= 0.99f -> 0.75f
                                    targetPlaybackRate >= 0.70f -> 0.50f
                                    else -> 1.0f
                                }
                                onSetSlowMotionRate(nextRate)
                            },
                            testTag = "cinema_slowmo_cycle"
                        )
                        TvActionChip(
                            label = "Bass ${settings.cinemaBassPercent}%",
                            icon = Icons.Rounded.Equalizer,
                            selected = settings.cinemaBassPercent >= 75,
                            onClick = {
                                val next = if (settings.cinemaBassPercent >= 95) 55 else (settings.cinemaBassPercent + 15).coerceAtMost(100)
                                onUpdateCinemaAudio(null, next, null, null, null, null)
                            },
                            testTag = "cinema_bass_cycle"
                        )
                        TvActionChip(
                            label = "Room Surround ${settings.cinemaSurroundPercent}%",
                            icon = Icons.Rounded.SurroundSound,
                            selected = settings.cinemaSurroundPercent >= 70,
                            onClick = {
                                val next = if (settings.cinemaSurroundPercent >= 95) 45 else (settings.cinemaSurroundPercent + 15).coerceAtMost(100)
                                onUpdateCinemaAudio(null, null, next, null, null, null)
                            },
                            testTag = "cinema_surround_cycle"
                        )
                        val balLabel = when {
                            settings.cinemaStereoBalance < -0.2f -> "Balance: Left"
                            settings.cinemaStereoBalance > 0.2f -> "Balance: Right"
                            else -> "Balance: Center"
                        }
                        TvActionChip(
                            label = balLabel,
                            onClick = {
                                val nextBal = when {
                                    settings.cinemaStereoBalance < -0.2f -> 0f
                                    settings.cinemaStereoBalance > 0.2f -> -0.5f
                                    else -> 0.5f
                                }
                                onUpdateCinemaAudio(null, null, null, nextBal, null, null)
                            },
                            testTag = "cinema_balance_cycle"
                        )
                        TvActionChip(
                            label = if (settings.cinemaCrashShakeEnabled) "Crash Shake: ON" else "Crash Shake: OFF",
                            selected = settings.cinemaCrashShakeEnabled,
                            onClick = {
                                onUpdateCinemaAudio(null, null, null, null, null, !settings.cinemaCrashShakeEnabled)
                            },
                            testTag = "cinema_shake_toggle"
                        )
                    }

                    Text(
                        text = "AI Engine: ${cinemaState.aiAnalysisNote}",
                        color = Color(0xFFBDBDBD),
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
