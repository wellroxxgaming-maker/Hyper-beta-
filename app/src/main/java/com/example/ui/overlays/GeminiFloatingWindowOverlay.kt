package com.example.ui.overlays

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.VoiceLocaleOption
import com.example.ui.components.TvActionChip

@Composable
fun GeminiFloatingWindowOverlay(
    currentLocale: VoiceLocaleOption,
    isLoading: Boolean,
    lastResponse: String,
    onSelectLocale: (VoiceLocaleOption) -> Unit,
    onAskGemini: (String) -> Unit,
    onStartVoiceAsk: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    var prompt by remember { mutableStateOf("") }
    val initialFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { initialFocus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE6070707))
            .focusGroup()
            .padding(horizontal = 48.dp, vertical = 30.dp)
            .testTag("gemini_floating_window"),
        contentAlignment = Alignment.CenterEnd
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF121212),
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.34f)),
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .height(500.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Google Gemini Window",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                text = "Google Gemini • Multitasking Window",
                                color = Color.White,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "3-Language TV AI (${currentLocale.label})",
                                color = Color(0xFFB5B5B5),
                                fontSize = 12.sp
                            )
                        }
                    }

                    TvActionChip(
                        label = "Close",
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onClose,
                        modifier = Modifier.focusRequester(initialFocus),
                        testTag = "gemini_window_close"
                    )
                }

                // 3-Language Quick Selector (ML / HI / EN)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VoiceLocaleOption.entries.forEach { loc ->
                        TvActionChip(
                            label = loc.label,
                            icon = Icons.Default.Translate,
                            selected = currentLocale == loc,
                            onClick = { onSelectLocale(loc) },
                            testTag = "gemini_lang_${loc.shortCode.lowercase()}"
                        )
                    }
                }

                // Quick Gemini prompts (Movies, Malayalam music, Feature guide)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TvActionChip(
                        label = "Gemini Features?",
                        icon = Icons.Default.AutoAwesome,
                        onClick = {
                            onAskGemini("Explain what Google Gemini can do on this TV launcher in 3 short points.")
                        },
                        testTag = "gemini_quick_features"
                    )
                    TvActionChip(
                        label = "Malayalam Movies",
                        icon = Icons.Default.AutoAwesome,
                        onClick = {
                            onAskGemini("Recommend 4 top Malayalam movies to watch tonight on TV.")
                        },
                        testTag = "gemini_quick_movies"
                    )
                    TvActionChip(
                        label = "Voice Ask",
                        icon = Icons.Default.Mic,
                        onClick = onStartVoiceAsk,
                        testTag = "gemini_quick_voice"
                    )
                }

                // Response panel
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF1A1A1A),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        if (isLoading) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "Gemini is thinking (${currentLocale.shortCode})…",
                                    color = Color.White,
                                    fontSize = 14.sp
                                )
                            }
                        } else {
                            Text(
                                text = lastResponse.ifBlank {
                                    "Ask Gemini anything in Malayalam, Hindi, or English — movies, songs, smart TV help, or general questions."
                                },
                                color = Color(0xFFEBEBEB),
                                fontSize = 15.sp,
                                lineHeight = 22.sp
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                "Ask Gemini (English / മലയാളം / हिन्दी)...",
                                color = Color(0xFF8E8E8E)
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color(0xFF525252),
                            focusedContainerColor = Color(0xFF1A1A1A),
                            unfocusedContainerColor = Color(0xFF181818)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gemini_prompt_input")
                    )
                    TvActionChip(
                        label = "Ask",
                        icon = Icons.AutoMirrored.Filled.Send,
                        onClick = {
                            if (prompt.isNotBlank()) {
                                onAskGemini(prompt)
                                prompt = ""
                            }
                        },
                        testTag = "gemini_prompt_send"
                    )
                }
            }
        }
    }
}
