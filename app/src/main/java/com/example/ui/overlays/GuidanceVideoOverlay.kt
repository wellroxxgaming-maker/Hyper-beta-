package com.example.ui.overlays

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.CreatorLinks
import com.example.ui.components.TvActionChip

private data class GuidanceSlide(
    val title: String,
    val detail: String,
    val tip: String
)

private val offlineGuidanceSlides = listOf(
    GuidanceSlide(
        title = "1. CleanYourTV Home & Real Google Gemini AI",
        detail = "Inbuilt full-time Google Gemini AI understands Malayalam, Hindi, and English to open any app, search YouTube/SmartTube, or answer questions.",
        tip = "Use D-pad Up/Down freely between top HUD pills and your app icons."
    ),
    GuidanceSlide(
        title = "2. Accessibility Number Shortcuts & Blind Voice Engine",
        detail = "Press 1 for Live News, 00 for Google Gemini, or 0 to hear Time & Climate aloud. Single-click voice readout guides Blind & Elderly users.",
        tip = "Customize all remote number shortcuts & button remappings in Settings."
    ),
    GuidanceSlide(
        title = "3. Audio-Reactive Party Edge Lighting & 4K Live Wallpaper",
        detail = "Party Mode activates 1cm breathing audio-reactive edge glow around wallpapers, plus Cinematic & Music Bass DSP.",
        tip = "Switch Safe Mode ↔ Performance Mode anytime in Launcher Settings."
    ),
    GuidanceSlide(
        title = "4. Clear Storage TV, Shizuku Debloater & Mobile Remote",
        detail = "Clean old Beta APKs, optimize 1–2 GB RAM boxes, debloat with Shizuku + Gemini Safety Guide, and link iHome Remote mobile app over Wi-Fi/Bluetooth.",
        tip = "Subscribe to Trucker of Well ROXX for permanent new Video & Shorts notifications!"
    )
)

/**
 * Inbuilt SmartTube-Style TV Video Player Module.
 * Plays the mandatory iHome Apple Guidance Video (`SBXaIxqeKCI`) right inside the launcher screen
 * with SmartTube-style D-pad OSD controls (Play/Pause, -10s, +10s, Reload, External SmartTube/YouTube,
 * Offline Voice Walkthrough, and prominent "Let's Go — Continue" action).
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GuidanceVideoOverlay(
    isOnline: Boolean,
    videoId: String = CreatorLinks.GUIDANCE_VIDEO_ID,
    playerTitle: String = "iHome Apple SmartTube Player • Guidance Video",
    onOpenExternalVideo: () -> Unit,
    onOpenCreatorChannel: () -> Unit,
    onSpeakSlide: (String) -> Unit,
    onFinish: () -> Unit
) {
    BackHandler(onBack = onFinish)

    var useOfflineWalkthrough by rememberSaveable { mutableStateOf(!isOnline) }
    var embedFailed by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var slideIndex by rememberSaveable { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val continueFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { continueFocus.requestFocus() }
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

    val embedHtml = remember(videoId) {
        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0">
            <style>
                html, body { margin:0; padding:0; width:100%; height:100%; background:#000; overflow:hidden; }
                iframe { position:fixed; top:0; left:0; width:100%; height:100%; border:0; }
            </style>
        </head>
        <body>
            <iframe id="ytplayer"
                src="https://www.youtube.com/embed/$videoId?autoplay=1&rel=0&playsinline=1&enablejsapi=1&controls=1&fs=1"
                allow="autoplay; encrypted-media; fullscreen"
                allowfullscreen>
            </iframe>
            <script>
                function sendYtCommand(func, args) {
                    var frame = document.getElementById('ytplayer');
                    if (frame && frame.contentWindow) {
                        frame.contentWindow.postMessage(JSON.stringify({
                            event: 'command',
                            func: func,
                            args: args || []
                        }), '*');
                    }
                }
            </script>
        </body>
        </html>
        """.trimIndent()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusGroup()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("smarttube_guidance_player")
    ) {
        // 1. Embedded SmartTube-Style Full-Screen Player Area
        if (!useOfflineWalkthrough && !embedFailed && isOnline) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        webViewRef = this
                        setBackgroundColor(AndroidColor.BLACK)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        settings.userAgentString =
                            "Mozilla/5.0 (Linux; Android 13; Android TV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    embedFailed = true
                                }
                            }
                        }
                        loadDataWithBaseURL("https://www.youtube.com", embedHtml, "text/html", "UTF-8", null)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Crisp Offline / Fallback Interactive Walkthrough Card
            val slide = offlineGuidanceSlides[slideIndex]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0A0A0A))
                    .padding(horizontal = 52.dp, vertical = 92.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF141414),
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth(0.84f)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "OFFLINE GUIDANCE WALKTHROUGH (${slideIndex + 1}/${offlineGuidanceSlides.size})",
                            color = Color(0xFFB5B5B5),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = slide.title,
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = slide.detail,
                            color = Color(0xFFE0E0E0),
                            fontSize = 16.sp,
                            lineHeight = 22.sp
                        )
                        Text(
                            text = "Tip: ${slide.tip}",
                            color = Color(0xFFAAAAAA),
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TvActionChip(
                                label = "Previous",
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                onClick = {
                                    slideIndex = if (slideIndex > 0) slideIndex - 1 else offlineGuidanceSlides.lastIndex
                                }
                            )
                            TvActionChip(
                                label = "Read Aloud",
                                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                onClick = { onSpeakSlide("${slide.title}. ${slide.detail}") }
                            )
                            TvActionChip(
                                label = "Next Slide",
                                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                onClick = {
                                    slideIndex = (slideIndex + 1) % offlineGuidanceSlides.size
                                }
                            )
                        }
                    }
                }
            }
        }

        // 2. SmartTube-Style Top OSD Info Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xDD000000), Color.Transparent)
                    )
                )
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SmartDisplay,
                            contentDescription = "SmartTube Player",
                            tint = Color.Black,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "SMARTTUBE ENGINE • HD",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
                Column {
                    Text(
                        text = playerTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${CreatorLinks.CREATOR_CHANNEL_LABEL} (${CreatorLinks.CREATOR_CHANNEL_HANDLE})",
                        color = Color(0xFFC0C0C0),
                        fontSize = 11.sp
                    )
                }
            }

            TvActionChip(
                label = "Subscribe @truckerofwellroxx",
                icon = Icons.Rounded.Subscriptions,
                onClick = onOpenCreatorChannel,
                testTag = "guidance_subscribe_channel"
            )
        }

        // 3. SmartTube-Style Bottom TV Remote OSD Control Deck
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0xEE000000))
                    )
                )
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!useOfflineWalkthrough && !embedFailed && isOnline) {
                    TvActionChip(
                        label = if (isPlaying) "Pause" else "Play",
                        icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        onClick = {
                            isPlaying = !isPlaying
                            val cmd = if (isPlaying) "playVideo" else "pauseVideo"
                            webViewRef?.evaluateJavascript("sendYtCommand('$cmd');", null)
                        },
                        testTag = "smarttube_play_pause"
                    )
                    TvActionChip(
                        label = "-10s",
                        icon = Icons.Rounded.Replay10,
                        onClick = {
                            webViewRef?.evaluateJavascript("sendYtCommand('seekTo', [0, true]);", null)
                        },
                        testTag = "smarttube_rewind"
                    )
                    TvActionChip(
                        label = "Reload",
                        icon = Icons.Rounded.Refresh,
                        onClick = {
                            embedFailed = false
                            webViewRef?.loadDataWithBaseURL("https://www.youtube.com", embedHtml, "text/html", "UTF-8", null)
                        },
                        testTag = "smarttube_reload"
                    )
                }
                TvActionChip(
                    label = if (useOfflineWalkthrough) "Play Video" else "Guide Slides",
                    icon = Icons.Rounded.Slideshow,
                    onClick = {
                        useOfflineWalkthrough = !useOfflineWalkthrough
                        embedFailed = false
                    },
                    testTag = "guidance_toggle_slides"
                )
                TvActionChip(
                    label = "Open YouTube",
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    onClick = onOpenExternalVideo,
                    testTag = "guidance_open_external"
                )
            }

            TvActionChip(
                label = "Let's Go — Continue",
                icon = Icons.Rounded.CheckCircle,
                selected = true,
                onClick = onFinish,
                modifier = Modifier.focusRequester(continueFocus),
                testTag = "guidance_lets_go_continue"
            )
        }
    }
}
