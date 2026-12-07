package com.example.ui.overlays

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AmbientSoundProfile
import com.example.data.CleanYourTvWallpapers
import com.example.data.WallpaperPreset
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvEmeraldAccent
import com.example.ui.theme.TvFocusWhite
import com.example.ui.theme.TvObsidian
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import kotlin.math.roundToInt

@Composable
fun WallpaperPickerOverlay(
    selectedWallpaperId: String,
    liveSoundEnabled: Boolean,
    liveVolume: Float,
    onSelectWallpaper: (String) -> Unit,
    onRemoveWallpaper: () -> Unit,
    onApplyDefaultWallpaper: () -> Unit,
    onSelectLiveVideoWallpaper: (String) -> Unit,
    onToggleLiveSound: (Boolean) -> Unit,
    onChangeLiveVolume: (Float) -> Unit,
    onOpenAiWallpaperStudio: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val liveVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onSelectLiveVideoWallpaper(uri.toString())
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF080808))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF121212),
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.28f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onClose, modifier = Modifier.testTag("wallpaper_back_button")) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.back_cd),
                                tint = Color.White
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.wallpaper_picker_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Text(
                                text = "4K Live Video Wallpaper, CleanYourTV Presets, Default & Remove Wallpaper",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFB5B5B5)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onRemoveWallpaper,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                            modifier = Modifier.testTag("wallpaper_remove_button")
                        ) {
                            Text("Remove Wallpaper", color = Color.White)
                        }
                        OutlinedButton(
                            onClick = onApplyDefaultWallpaper,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                            modifier = Modifier.testTag("wallpaper_default_button")
                        ) {
                            Text("Default", color = Color.White)
                        }
                        OutlinedButton(
                            onClick = { liveVideoPicker.launch(arrayOf("video/*")) },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                            modifier = Modifier.testTag("wallpaper_pick_live_video_button")
                        ) {
                            Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("4K Live Video", color = Color.White)
                        }
                        Button(
                            onClick = onOpenAiWallpaperStudio,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black
                            ),
                            modifier = Modifier.testTag("wallpaper_open_ai_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI Wallpaper")
                        }
                    }
                }

                // Independent Live Wallpaper Audio & Volume Bar
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0x22FFFFFF),
                    border = BorderStroke(1.dp, Color(0x30FFFFFF)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallpaper_live_audio_controls")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (liveSoundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "Live wallpaper sound",
                            tint = if (liveSoundEnabled) TvCyanPrimary else TvTextSecondary
                        )
                        Column(modifier = Modifier.widthIn(min = 120.dp)) {
                            Text(
                                text = "Live Wallpaper Sound",
                                style = MaterialTheme.typography.labelLarge,
                                color = TvTextPrimary
                            )
                            Text(
                                text = if (liveSoundEnabled) "${(liveVolume * 100).roundToInt()}% Independent Vol" else "Muted",
                                style = MaterialTheme.typography.labelSmall,
                                color = TvCyanPrimary
                            )
                        }
                        Slider(
                            value = liveVolume,
                            onValueChange = onChangeLiveVolume,
                            enabled = liveSoundEnabled,
                            colors = SliderDefaults.colors(
                                thumbColor = TvCyanPrimary,
                                activeTrackColor = TvCyanPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wallpaper_volume_slider")
                        )
                        Switch(
                            checked = liveSoundEnabled,
                            onCheckedChange = onToggleLiveSound,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = TvObsidian,
                                checkedTrackColor = TvCyanPrimary
                            ),
                            modifier = Modifier.testTag("wallpaper_sound_switch")
                        )
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 210.dp),
                    contentPadding = PaddingValues(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wallpaper_grid")
                ) {
                    items(CleanYourTvWallpapers.all, key = { it.id }) { preset ->
                        WallpaperCardItem(
                            preset = preset,
                            selected = preset.id == selectedWallpaperId,
                            onClick = { onSelectWallpaper(preset.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperCardItem(
    preset: WallpaperPreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(16.dp))
            .border(
                width = if (isFocused || selected) 2.5.dp else 1.dp,
                color = when {
                    isFocused -> TvFocusWhite
                    selected -> TvCyanPrimary
                    else -> Color(0x30FFFFFF)
                },
                shape = RoundedCornerShape(16.dp)
            )
            .focusable(interactionSource = interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .testTag("wallpaper_card_${preset.id}")
    ) {
        if (preset.drawableRes != null) {
            Image(
                painter = painterResource(id = preset.drawableRes),
                contentDescription = preset.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(preset.gradientStart),
                                Color(preset.gradientMid),
                                Color(preset.gradientEnd)
                            )
                        )
                    )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0xCC040914))
                    )
                )
        )

        if (preset.soundProfile != AmbientSoundProfile.NONE) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = TvEmeraldAccent.copy(alpha = 0.88f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = TvObsidian,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "LIVE SOUND",
                        style = MaterialTheme.typography.labelSmall,
                        color = TvObsidian
                    )
                }
            }
        }

        if (selected) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Selected wallpaper",
                tint = TvCyanPrimary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        ) {
            Text(
                text = preset.category.displayName.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = TvCyanPrimary
            )
            Text(
                text = preset.title,
                style = MaterialTheme.typography.titleMedium,
                color = TvTextPrimary
            )
        }
    }
}
