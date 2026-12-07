package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.AiWidgetCard
import com.example.ui.theme.TvCoralError
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvEmeraldAccent
import com.example.ui.theme.TvObsidian
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.viewmodel.AiWallpaperGenState
import com.example.viewmodel.AiWidgetGenState
import java.io.File

private enum class AiStudioTab(val label: String) {
    WIDGETS("AI TV Widgets"),
    WALLPAPERS("AI 16:9 Wallpapers")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiStudioOverlay(
    widgetState: AiWidgetGenState,
    wallpaperState: AiWallpaperGenState,
    pinnedWidget: AiWidgetCard?,
    isLowRamSafe: Boolean,
    isOnline: Boolean,
    onGenerateWidget: (String) -> Unit,
    onPinWidget: (AiWidgetCard?) -> Unit,
    onGenerateWallpaper: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    var activeTab by rememberSaveable { mutableStateOf(AiStudioTab.WIDGETS) }
    var widgetPrompt by rememberSaveable { mutableStateOf("Cozy family movie night ideas for tonight") }
    var wallpaperPrompt by rememberSaveable { mutableStateOf("Misty Kerala backwaters at dusk with golden reflections") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD8040915))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xF20B142A),
            border = BorderStroke(1.dp, Color(0x38FFFFFF))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onClose, modifier = Modifier.testTag("ai_studio_back")) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.back_cd),
                                tint = TvTextPrimary
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.ai_studio_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = TvTextPrimary
                            )
                            Text(
                                text = if (isLowRamSafe) {
                                    "Low-RAM TV Box Safe Mode Active • Bounded 720p/540p Caching"
                                } else {
                                    "Smart TV Widget & 16:9 Wallpaper Studio"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOnline) TvCyanPrimary else TvCoralError
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiStudioTab.entries.forEach { tab ->
                            FilterChip(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                label = { Text(tab.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TvCyanPrimary,
                                    selectedLabelColor = TvObsidian,
                                    labelColor = TvTextPrimary
                                ),
                                modifier = Modifier.testTag("ai_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                if (!isOnline) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = TvCoralError.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, TvCoralError.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "Offline mode detected. Built-in CleanYourTV wallpapers work offline; connect Wi-Fi or Ethernet for live AI generation.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvTextPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (activeTab == AiStudioTab.WIDGETS) {
                    OutlinedTextField(
                        value = widgetPrompt,
                        onValueChange = { widgetPrompt = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_widget_prompt_input"),
                        label = { Text("Describe a TV Home Widget (English or മലയാളം)") },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TvCyanPrimary,
                            unfocusedBorderColor = Color(0x38FFFFFF),
                            focusedTextColor = TvTextPrimary,
                            unfocusedTextColor = TvTextPrimary
                        )
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "Evening living-room relaxation tips",
                            "Malayalam cinema classics watchlist",
                            "മലയാളത്തിൽ ഇന്നത്തെ നല്ല ചിന്ത",
                            "Smart TV gaming night checklist"
                        ).forEach { chip ->
                            AssistChip(
                                onClick = { widgetPrompt = chip },
                                label = { Text(chip, color = TvTextPrimary) },
                                colors = AssistChipDefaults.assistChipColors(containerColor = Color(0x24FFFFFF))
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onGenerateWidget(widgetPrompt) },
                            enabled = widgetState !is AiWidgetGenState.Loading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TvCyanPrimary,
                                contentColor = TvObsidian
                            ),
                            modifier = Modifier.testTag("ai_generate_widget_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Generate AI Widget")
                        }
                        if (pinnedWidget != null) {
                            OutlinedButton(onClick = { onPinWidget(null) }) {
                                Text("Unpin Current Widget", color = TvTextPrimary)
                            }
                        }
                    }

                    when (widgetState) {
                        AiWidgetGenState.Idle -> {
                            Text(
                                text = "Generated widgets can be pinned cleanly onto the iHome Apple Home HUD.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TvTextSecondary
                            )
                        }
                        AiWidgetGenState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(color = TvCyanPrimary, modifier = Modifier.size(26.dp))
                                Text("Generating TV widget with Gemini…", color = TvTextPrimary)
                            }
                        }
                        is AiWidgetGenState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = TvCoralError.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, TvCoralError)
                            ) {
                                Text(
                                    text = "Error: ${widgetState.message}",
                                    color = TvTextPrimary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        is AiWidgetGenState.Success -> {
                            val w = widgetState.widget
                            val accent = Color(w.accentHex)
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0x36FFFFFF),
                                border = BorderStroke(1.5.dp, accent),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(w.badge, style = MaterialTheme.typography.labelSmall, color = accent)
                                    Text(w.title, style = MaterialTheme.typography.headlineSmall, color = TvTextPrimary)
                                    Text(w.subtitle, style = MaterialTheme.typography.bodyMedium, color = TvTextSecondary)
                                    w.lines.forEach { line ->
                                        Text("• $line", style = MaterialTheme.typography.bodyLarge, color = TvTextPrimary)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Button(
                                        onClick = { onPinWidget(w) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = TvEmeraldAccent,
                                            contentColor = TvObsidian
                                        ),
                                        modifier = Modifier.testTag("ai_pin_widget_button")
                                    ) {
                                        Icon(Icons.Rounded.PushPin, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Pin to Home HUD")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // AI Wallpaper Generation Tab
                    OutlinedTextField(
                        value = wallpaperPrompt,
                        onValueChange = { wallpaperPrompt = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_wallpaper_prompt_input"),
                        label = { Text("Describe a 16:9 TV Wallpaper") },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TvCyanPrimary,
                            unfocusedBorderColor = Color(0x38FFFFFF),
                            focusedTextColor = TvTextPrimary,
                            unfocusedTextColor = TvTextPrimary
                        )
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "Alpine lake aurora borealis night",
                            "Minimalist dark obsidian blue glass waves",
                            "Munnar tea hills misty sunrise",
                            "Cozy futuristic living room fireplace glow"
                        ).forEach { chip ->
                            AssistChip(
                                onClick = { wallpaperPrompt = chip },
                                label = { Text(chip, color = TvTextPrimary) },
                                colors = AssistChipDefaults.assistChipColors(containerColor = Color(0x24FFFFFF))
                            )
                        }
                    }

                    Button(
                        onClick = { onGenerateWallpaper(wallpaperPrompt) },
                        enabled = wallpaperState !is AiWallpaperGenState.Loading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TvCyanPrimary,
                            contentColor = TvObsidian
                        ),
                        modifier = Modifier.testTag("ai_generate_wallpaper_button")
                    ) {
                        Icon(Icons.Rounded.Wallpaper, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Generate & Apply 16:9 Wallpaper")
                    }

                    when (wallpaperState) {
                        AiWallpaperGenState.Idle -> {
                            Text(
                                text = "Generated wallpapers are automatically downscaled for 1–2 GB TV boxes and cached locally.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TvTextSecondary
                            )
                        }
                        AiWallpaperGenState.Loading -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0x2438BDF8),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    CircularProgressIndicator(color = TvCyanPrimary, modifier = Modifier.size(30.dp))
                                    Column {
                                        Text(
                                            text = "Synthesizing 16:9 TV wallpaper…",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TvTextPrimary
                                        )
                                        Text(
                                            text = "This may take 30–60 seconds. Safe low-RAM caching enabled.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TvTextSecondary
                                        )
                                    }
                                }
                            }
                        }
                        is AiWallpaperGenState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = TvCoralError.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, TvCoralError)
                            ) {
                                Text(
                                    text = "Error: ${wallpaperState.message}",
                                    color = TvTextPrimary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        is AiWallpaperGenState.Success -> {
                            val file = File(wallpaperState.filePath)
                            if (file.exists()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(file)
                                        .size(960, 540)
                                        .build(),
                                    contentDescription = "Generated AI Wallpaper Preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                                Text(
                                    text = "Applied to iHome Apple home screen!",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TvEmeraldAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
