package com.example.ui.overlays

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.VoiceEngineState
import com.example.data.VoiceLocaleOption
import com.example.ui.theme.TvCoralError
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvEmeraldAccent
import com.example.ui.theme.TvObsidian
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceAssistantOverlay(
    voiceState: VoiceEngineState,
    selectedLocale: VoiceLocaleOption,
    onSelectLocale: (VoiceLocaleOption) -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onSubmitTextCommand: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    var manualCommand by rememberSaveable { mutableStateOf("") }
    var permissionDeniedMsg by rememberSaveable { mutableStateOf<String?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedMsg = null
            onStartListening()
        } else {
            permissionDeniedMsg = "Microphone permission denied. Use quick commands or type below."
        }
    }

    val pulseScale = if (voiceState.isListening) {
        val transition = rememberInfiniteTransition(label = "voice_pulse")
        val value by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
            label = "voice_scale"
        )
        value
    } else 1f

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
                .widthIn(max = 780.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xF20B142A),
            border = BorderStroke(1.dp, Color(0x38FFFFFF))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onClose, modifier = Modifier.testTag("voice_back_button")) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.back_cd),
                                tint = TvTextPrimary
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.voice_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = TvTextPrimary
                            )
                            Text(
                                text = buildString {
                                    append(if (voiceState.isSpeechAvailable) "Speech Service Ready" else "No Hardware Mic — Fallback Ready")
                                    append(" • ")
                                    append(
                                        when (selectedLocale) {
                                            VoiceLocaleOption.MALAYALAM -> if (voiceState.malayalamTtsSupported) "Malayalam TTS Active" else "English/Visual TTS Fallback"
                                            VoiceLocaleOption.HINDI -> if (voiceState.hindiTtsSupported) "Hindi TTS Active" else "English/Visual TTS Fallback"
                                            VoiceLocaleOption.ENGLISH -> "English TTS Active"
                                        }
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TvCyanPrimary
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VoiceLocaleOption.entries.forEach { option ->
                            FilterChip(
                                selected = selectedLocale == option,
                                onClick = { onSelectLocale(option) },
                                label = { Text(option.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TvCyanPrimary,
                                    selectedLabelColor = TvObsidian,
                                    labelColor = TvTextPrimary
                                ),
                                modifier = Modifier.testTag("voice_locale_${option.tag}")
                            )
                        }
                    }
                }

                // Listening Orb & Trigger
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .scale(pulseScale)
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(
                                if (voiceState.isListening) TvCoralError.copy(alpha = 0.25f)
                                else TvCyanPrimary.copy(alpha = 0.2f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(
                            onClick = {
                                if (voiceState.isListening) {
                                    onStopListening()
                                } else {
                                    val hasPermission = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPermission) {
                                        onStartListening()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (voiceState.isListening) TvCoralError else TvCyanPrimary,
                                contentColor = TvObsidian
                            ),
                            modifier = Modifier
                                .size(64.dp)
                                .testTag("voice_mic_trigger")
                        ) {
                            Icon(
                                imageVector = if (voiceState.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = if (voiceState.isListening) "Stop listening" else "Start voice recognition"
                            )
                        }
                    }

                    Text(
                        text = permissionDeniedMsg ?: voiceState.statusMessage,
                        style = MaterialTheme.typography.titleMedium,
                        color = TvTextPrimary
                    )

                    val liveText = voiceState.partialTranscript.ifBlank { voiceState.finalTranscript }
                    if (liveText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0x2438BDF8)
                        ) {
                            Text(
                                text = "\"$liveText\"",
                                style = MaterialTheme.typography.bodyLarge,
                                color = TvEmeraldAccent,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Quick Voice Commands (English, Malayalam & Hindi) for remote / no-mic TV boxes
                Text(
                    text = when (selectedLocale) {
                        VoiceLocaleOption.MALAYALAM -> "വേഗത്തിലുള്ള മലയാളം, ഹിന്ദി & ഇംഗ്ലീഷ് കമാൻഡുകൾ"
                        VoiceLocaleOption.HINDI -> "त्वरित हिन्दी, मलयालम और इंग्लिश कमांड्स"
                        VoiceLocaleOption.ENGLISH -> "Quick 3-Language Voice Commands (Works Even Without TV Mic)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = TvTextSecondary
                )

                val quickPhrases = when (selectedLocale) {
                    VoiceLocaleOption.MALAYALAM -> listOf(
                        "സെറ്റിംഗ്സ് തുറക്കുക",
                        "പാട്ട് വെക്ക് YouTube",
                        "സിനിമ എടുക്ക്",
                        "പാർട്ടി മോഡ് ഓൺ",
                        "ടിവി ക്ലീൻ ചെയ്യുക",
                        "വാൾപേപ്പർ",
                        "ജമിനി തുറക്കുക"
                    )
                    VoiceLocaleOption.HINDI -> listOf(
                        "सेटिंग्स खोलो",
                        "गाना चलाओ YouTube",
                        "फिल्म चलाओ",
                        "पार्टी मोड ऑन",
                        "टीवी क्लीन करो",
                        "वॉलपेपर खोलो",
                        "जेमिनी खोलो"
                    )
                    VoiceLocaleOption.ENGLISH -> listOf(
                        "Open Settings",
                        "Play music on YouTube",
                        "Watch action movie",
                        "Party Mode On",
                        "Clear Storage TV",
                        "Open Shizuku Debloater",
                        "Open Gemini Window",
                        "Open Mobile Control"
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickPhrases.forEach { phrase ->
                        AssistChip(
                            onClick = { onSubmitTextCommand(phrase) },
                            label = { Text(phrase, color = TvTextPrimary) },
                            colors = AssistChipDefaults.assistChipColors(containerColor = Color(0x28FFFFFF))
                        )
                    }
                }

                // Manual text fallback for remotes with keyboard/D-pad
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = manualCommand,
                        onValueChange = { manualCommand = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("voice_manual_input"),
                        placeholder = { Text("Type command in English, മലയാളം, or हिन्दी…", color = TvTextSecondary) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TvCyanPrimary,
                            unfocusedBorderColor = Color(0x38FFFFFF),
                            focusedTextColor = TvTextPrimary,
                            unfocusedTextColor = TvTextPrimary
                        )
                    )
                    Button(
                        onClick = {
                            if (manualCommand.isNotBlank()) {
                                val cmd = manualCommand
                                manualCommand = ""
                                onSubmitTextCommand(cmd)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TvCyanPrimary,
                            contentColor = TvObsidian
                        ),
                        modifier = Modifier.testTag("voice_manual_send")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Run voice command")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Run")
                    }
                }
            }
        }
    }
}
