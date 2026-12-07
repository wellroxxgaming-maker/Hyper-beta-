package com.example.ui.overlays

import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ui.components.TvGlassPillButton
import com.example.ui.theme.TvCoralError
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvMonoFont
import com.example.ui.theme.TvObsidian
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Lightweight D-pad-friendly built-in TV video player using platform VideoView
 * for universal arm7 / arm64 hardware codec compatibility without extra native binaries.
 */
@Composable
fun VideoPlayerOverlay(
    initialUriString: String?,
    initialTitle: String,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    var activeUriString by rememberSaveable(initialUriString) { mutableStateOf(initialUriString) }
    var activeTitle by rememberSaveable(initialTitle) { mutableStateOf(initialTitle) }
    var isPlaying by remember { mutableStateOf(false) }
    var durationMs by remember { mutableIntStateOf(0) }
    var positionMs by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

    val openVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            errorMessage = null
            activeUriString = uri.toString()
            activeTitle = uri.lastPathSegment?.substringAfterLast('/') ?: "Selected Video"
        }
    }

    LaunchedEffect(videoViewRef, activeUriString) {
        while (isActive) {
            val vv = videoViewRef
            if (vv != null && activeUriString != null && errorMessage == null) {
                runCatching {
                    isPlaying = vv.isPlaying
                    if (vv.duration > 0) durationMs = vv.duration
                    positionMs = vv.currentPosition.coerceAtLeast(0)
                }
            }
            delay(500L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { videoViewRef?.stopPlayback() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF503060E))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (!activeUriString.isNullOrBlank() && errorMessage == null) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        videoViewRef = this
                        setOnPreparedListener { mp ->
                            durationMs = mp.duration.coerceAtLeast(0)
                            start()
                            isPlaying = true
                        }
                        setOnCompletionListener {
                            isPlaying = false
                        }
                        setOnErrorListener { _, what, extra ->
                            errorMessage = "Unsupported video format or inaccessible file (code $what/$extra). Try another local or USB media file."
                            isPlaying = false
                            true
                        }
                    }
                },
                update = { vv ->
                    videoViewRef = vv
                    val target = Uri.parse(activeUriString)
                    if (vv.tag != activeUriString) {
                        vv.tag = activeUriString
                        runCatching {
                            vv.setVideoURI(target)
                            vv.start()
                        }.onFailure {
                            errorMessage = "Could not open media URI: ${it.localizedMessage ?: "Permission or codec error"}"
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 72.dp)
            )
        } else {
            // Empty or Error State
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideoLibrary,
                    contentDescription = null,
                    tint = if (errorMessage != null) TvCoralError else TvCyanPrimary,
                    modifier = Modifier.size(64.dp)
                )
                Text(
                    text = if (errorMessage != null) "Playback Error" else "Built-In TV Video Player",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TvTextPrimary
                )
                Text(
                    text = errorMessage
                        ?: "Select any local or USB video file (.mp4, .mkv, .webm) to play with D-pad remote controls.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TvTextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = { openVideoLauncher.launch(arrayOf("video/*")) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TvCyanPrimary,
                        contentColor = TvObsidian
                    ),
                    modifier = Modifier.testTag("video_pick_file_button")
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Local / USB Video")
                }
            }
        }

        // Top Bar
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(Color(0x99040914))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("video_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back_cd),
                        tint = TvTextPrimary
                    )
                }
                Text(
                    text = activeTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TvTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TvGlassPillButton(
                onClick = { openVideoLauncher.launch(arrayOf("video/*")) },
                modifier = Modifier.testTag("video_change_file_pill")
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = TvCyanPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Browse Video", color = TvTextPrimary, style = MaterialTheme.typography.labelLarge)
            }
        }

        // Bottom D-pad Transport Controls
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xCC0A1328),
            border = BorderStroke(1.dp, Color(0x35FFFFFF))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val progress = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    color = TvCyanPrimary,
                    trackColor = Color(0x30FFFFFF)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${formatDuration(positionMs)} / ${formatDuration(durationMs)}",
                        fontFamily = TvMonoFont,
                        style = MaterialTheme.typography.labelSmall,
                        color = TvTextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TvGlassPillButton(
                            onClick = {
                                videoViewRef?.let { vv ->
                                    runCatching { vv.seekTo((vv.currentPosition - 10_000).coerceAtLeast(0)) }
                                }
                            },
                            modifier = Modifier.testTag("video_rewind_button")
                        ) {
                            Icon(Icons.Rounded.Replay10, contentDescription = "Seek back 10 seconds", tint = TvTextPrimary)
                        }
                        TvGlassPillButton(
                            onClick = {
                                videoViewRef?.let { vv ->
                                    runCatching {
                                        if (vv.isPlaying) {
                                            vv.pause()
                                            isPlaying = false
                                        } else {
                                            vv.start()
                                            isPlaying = true
                                        }
                                    }
                                }
                            },
                            isActive = true,
                            modifier = Modifier.testTag("video_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = TvTextPrimary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isPlaying) "Pause" else "Play", color = TvTextPrimary)
                        }
                        TvGlassPillButton(
                            onClick = {
                                videoViewRef?.let { vv ->
                                    runCatching {
                                        val target = (vv.currentPosition + 10_000)
                                            .coerceAtMost(durationMs.coerceAtLeast(vv.currentPosition))
                                        vv.seekTo(target)
                                    }
                                }
                            },
                            modifier = Modifier.testTag("video_forward_button")
                        ) {
                            Icon(Icons.Rounded.Forward10, contentDescription = "Seek forward 10 seconds", tint = TvTextPrimary)
                        }
                    }
                }
            }
        }
    }
}

private fun formatDuration(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return String.format("%02d:%02d", mins, secs)
}
