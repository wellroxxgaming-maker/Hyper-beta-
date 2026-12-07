package com.example.mobile.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.mobile.ConnectionTransport
import com.example.mobile.MobileVoiceUiState
import com.example.mobile.RemoteCommand
import com.example.mobile.TvConnectionUiState
import com.example.mobile.TvVoiceLanguage
import kotlin.math.abs

@Composable
fun RemoteVoiceScreen(
    connectionState: TvConnectionUiState,
    voiceState: MobileVoiceUiState,
    onSelectTransport: (ConnectionTransport) -> Unit,
    onSelectLanguage: (TvVoiceLanguage) -> Unit,
    onStartVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onSendVoiceText: (String) -> Unit,
    onSendCommand: (RemoteCommand) -> Unit,
    onGoToConnect: () -> Unit
) {
    val context = LocalContext.current
    var useTouchpad by rememberSaveable { mutableStateOf(true) }
    var typedVoiceText by rememberSaveable { mutableStateOf("") }
    var micDeniedNote by rememberSaveable { mutableStateOf<String?>(null) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micDeniedNote = null
            onStartVoice()
        } else {
            micDeniedNote = "Microphone permission needed — or type your TV voice command below."
        }
    }

    val pulseScale = if (voiceState.isListening) {
        val transition = rememberInfiniteTransition(label = "mobile_voice_pulse")
        val value by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(tween(620), RepeatMode.Reverse),
            label = "mobile_voice_scale"
        )
        value
    } else 1f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CleanMobileCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TV Voice Bridge",
                            style = MaterialTheme.typography.titleMedium,
                            color = CleanTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Send live voice via Wi-Fi or Bluetooth",
                            style = MaterialTheme.typography.bodySmall,
                            color = CleanTextSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF1F1F1F),
                        border = BorderStroke(1.dp, CleanHairline),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onGoToConnect)
                            .testTag("remote_connection_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CleanStatusDot(isLive = connectionState.isConnected)
                            Text(
                                text = if (connectionState.isConnected) "Linked" else "Link TV",
                                color = CleanTextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CleanToggleChip(
                        label = "Wi-Fi Voice",
                        icon = Icons.Rounded.Wifi,
                        selected = connectionState.activeTransport != ConnectionTransport.BLUETOOTH,
                        onClick = { onSelectTransport(ConnectionTransport.WIFI) },
                        modifier = Modifier.weight(1f),
                        testTag = "remote_mode_wifi"
                    )
                    CleanToggleChip(
                        label = "Bluetooth Voice",
                        icon = Icons.Rounded.Bluetooth,
                        selected = connectionState.activeTransport == ConnectionTransport.BLUETOOTH,
                        onClick = { onSelectTransport(ConnectionTransport.BLUETOOTH) },
                        modifier = Modifier.weight(1f),
                        testTag = "remote_mode_bluetooth"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TvVoiceLanguage.entries.forEach { lang ->
                        CleanToggleChip(
                            label = lang.label,
                            selected = voiceState.language == lang,
                            onClick = { onSelectLanguage(lang) },
                            modifier = Modifier.weight(1f),
                            testTag = "voice_lang_${lang.shortCode.lowercase()}"
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .scale(pulseScale)
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = if (voiceState.isListening) 0.34f else 0.14f),
                                        Color.Transparent
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (voiceState.isListening) Color(0xFFEF4444) else Color.White,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (voiceState.isListening) {
                                        onStopVoice()
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) onStartVoice()
                                        else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                                .testTag("mobile_voice_orb")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (voiceState.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                    contentDescription = if (voiceState.isListening) "Stop listening" else "Tap to speak to TV",
                                    tint = if (voiceState.isListening) Color.White else Color.Black,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = micDeniedNote ?: voiceState.statusMessage,
                        color = CleanTextPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )

                    val liveTranscript = voiceState.partialTranscript.ifBlank { voiceState.lastSentTranscript }
                    if (liveTranscript.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CleanCardElevated,
                            border = BorderStroke(1.dp, CleanHairline)
                        ) {
                            Text(
                                text = "\"$liveTranscript\"",
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = typedVoiceText,
                        onValueChange = { typedVoiceText = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("voice_text_input"),
                        placeholder = {
                            Text(
                                text = voiceState.language.hint,
                                color = CleanTextSecondary,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = CleanHairline,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color.White
                        )
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (typedVoiceText.isNotBlank()) {
                                    val msg = typedVoiceText
                                    typedVoiceText = ""
                                    onSendVoiceText(msg)
                                }
                            }
                            .testTag("voice_text_send")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send command to TV",
                                tint = Color.Black
                            )
                        }
                    }
                }
            }
        }

        item {
            CleanMobileCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CleanUI Touch Remote",
                        style = MaterialTheme.typography.titleMedium,
                        color = CleanTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CleanToggleChip(
                            label = "Swipe",
                            icon = Icons.Rounded.TouchApp,
                            selected = useTouchpad,
                            onClick = { useTouchpad = true },
                            testTag = "remote_mode_touchpad"
                        )
                        CleanToggleChip(
                            label = "D-Pad",
                            icon = Icons.Rounded.Gamepad,
                            selected = !useTouchpad,
                            onClick = { useTouchpad = false },
                            testTag = "remote_mode_dpad"
                        )
                    }
                }

                if (useTouchpad) {
                    SwipeTouchpadSurface(onSendCommand = onSendCommand)
                } else {
                    TactileDpadSurface(onSendCommand = onSendCommand)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RemoteSquareButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        label = "Back",
                        onClick = { onSendCommand(RemoteCommand.BACK) },
                        modifier = Modifier.weight(1f),
                        testTag = "remote_btn_back"
                    )
                    RemoteSquareButton(
                        icon = Icons.Rounded.Home,
                        label = "Home",
                        onClick = { onSendCommand(RemoteCommand.HOME) },
                        modifier = Modifier.weight(1f),
                        testTag = "remote_btn_home"
                    )
                    RemoteSquareButton(
                        icon = Icons.Rounded.Menu,
                        label = "Menu",
                        onClick = { onSendCommand(RemoteCommand.MENU) },
                        modifier = Modifier.weight(1f),
                        testTag = "remote_btn_menu"
                    )
                    RemoteSquareButton(
                        icon = Icons.Rounded.PowerSettingsNew,
                        label = "TV Off",
                        inverted = true,
                        onClick = { onSendCommand(RemoteCommand.POWER_OFF) },
                        modifier = Modifier.weight(1f),
                        testTag = "remote_btn_power"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RemoteSquareButton(
                        icon = Icons.AutoMirrored.Rounded.VolumeDown,
                        label = "Vol -",
                        onClick = { onSendCommand(RemoteCommand.VOL_DOWN) },
                        modifier = Modifier.weight(1f),
                        testTag = "remote_btn_vol_down"
                    )
                    RemoteSquareButton(
                        icon = Icons.AutoMirrored.Rounded.VolumeOff,
                        label = "Mute",
                        onClick = { onSendCommand(RemoteCommand.MUTE) },
                        modifier = Modifier.weight(1f),
                        testTag = "remote_btn_mute"
                    )
                    RemoteSquareButton(
                        icon = Icons.Rounded.PlayArrow,
                        label = "Play",
                        onClick = { onSendCommand(RemoteCommand.PLAY_PAUSE) },
                        modifier = Modifier.weight(1f),
                        testTag = "remote_btn_play"
                    )
                    RemoteSquareButton(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        label = "Vol +",
                        onClick = { onSendCommand(RemoteCommand.VOL_UP) },
                        modifier = Modifier.weight(1f),
                        testTag = "remote_btn_vol_up"
                    )
                }
            }
        }

        item {
            CleanMobileCard {
                Text(
                    text = "Quick iHome Apple TV Triggers",
                    style = MaterialTheme.typography.titleSmall,
                    color = CleanTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CleanPrimaryPillButton(
                        label = "YouTube",
                        icon = Icons.Rounded.SmartDisplay,
                        inverted = false,
                        onClick = { onSendCommand(RemoteCommand.OPEN_YOUTUBE) },
                        modifier = Modifier.weight(1f),
                        testTag = "quick_tv_youtube"
                    )
                    CleanPrimaryPillButton(
                        label = "SmartTube",
                        icon = Icons.Rounded.SmartDisplay,
                        inverted = false,
                        onClick = { onSendCommand(RemoteCommand.OPEN_SMARTTUBE) },
                        modifier = Modifier.weight(1f),
                        testTag = "quick_tv_smarttube"
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CleanPrimaryPillButton(
                        label = "Party Light",
                        icon = Icons.Rounded.Celebration,
                        inverted = false,
                        onClick = { onSendCommand(RemoteCommand.PARTY_MODE) },
                        modifier = Modifier.weight(1f),
                        testTag = "quick_tv_party"
                    )
                    CleanPrimaryPillButton(
                        label = "Clean TV",
                        icon = Icons.Rounded.CleaningServices,
                        inverted = false,
                        onClick = { onSendCommand(RemoteCommand.CLEAN_TV) },
                        modifier = Modifier.weight(1f),
                        testTag = "quick_tv_clean"
                    )
                }
            }
        }
    }
}

@Composable
private fun SwipeTouchpadSurface(onSendCommand: (RemoteCommand) -> Unit) {
    var gestureFeedback by remember { mutableStateOf("Swipe to navigate • Tap to select OK") }
    var dragAccumX by remember { mutableStateOf(0f) }
    var dragAccumY by remember { mutableStateOf(0f) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0A0A0A),
        border = BorderStroke(1.dp, CleanHairlineStrong),
        modifier = Modifier
            .fillMaxWidth()
            .height(195.dp)
            .clip(RoundedCornerShape(22.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        gestureFeedback = "OK Selected"
                        onSendCommand(RemoteCommand.OK)
                    }
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        dragAccumX = 0f
                        dragAccumY = 0f
                    },
                    onDragEnd = {
                        val threshold = 48f
                        if (abs(dragAccumX) > abs(dragAccumY)) {
                            if (dragAccumX > threshold) {
                                gestureFeedback = "Swipe Right →"
                                onSendCommand(RemoteCommand.RIGHT)
                            } else if (dragAccumX < -threshold) {
                                gestureFeedback = "← Swipe Left"
                                onSendCommand(RemoteCommand.LEFT)
                            }
                        } else {
                            if (dragAccumY > threshold) {
                                gestureFeedback = "Swipe Down ↓"
                                onSendCommand(RemoteCommand.DOWN)
                            } else if (dragAccumY < -threshold) {
                                gestureFeedback = "↑ Swipe Up"
                                onSendCommand(RemoteCommand.UP)
                            }
                        }
                    }
                ) { change, dragAmount ->
                    change.consume()
                    dragAccumX += dragAmount.x
                    dragAccumY += dragAmount.y
                }
            }
            .testTag("mobile_swipe_touchpad")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF1D1D1D), Color(0xFF0A0A0A))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = "Swipe Touchpad",
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = gestureFeedback,
                    color = CleanTextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun TactileDpadSurface(onSendCommand: (RemoteCommand) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = Color(0xFF0A0A0A),
            border = BorderStroke(1.5.dp, CleanHairlineStrong),
            modifier = Modifier.size(196.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                DpadIconTap(
                    icon = Icons.Rounded.KeyboardArrowUp,
                    contentDesc = "Up",
                    onClick = { onSendCommand(RemoteCommand.UP) },
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
                    testTag = "dpad_up"
                )
                DpadIconTap(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDesc = "Down",
                    onClick = { onSendCommand(RemoteCommand.DOWN) },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
                    testTag = "dpad_down"
                )
                DpadIconTap(
                    icon = Icons.Rounded.KeyboardArrowLeft,
                    contentDesc = "Left",
                    onClick = { onSendCommand(RemoteCommand.LEFT) },
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 6.dp),
                    testTag = "dpad_left"
                )
                DpadIconTap(
                    icon = Icons.Rounded.KeyboardArrowRight,
                    contentDesc = "Right",
                    onClick = { onSendCommand(RemoteCommand.RIGHT) },
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp),
                    testTag = "dpad_right"
                )
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    modifier = Modifier
                        .size(72.dp)
                        .align(Alignment.Center)
                        .clip(CircleShape)
                        .clickable { onSendCommand(RemoteCommand.OK) }
                        .testTag("dpad_ok")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "OK",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DpadIconTap(
    icon: ImageVector,
    contentDesc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Box(
        modifier = modifier
            .size(54.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = Color.White,
            modifier = Modifier.size(30.dp)
        )
    }
}

@Composable
private fun RemoteSquareButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    inverted: Boolean = false,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (inverted) Color.White else CleanCardElevated,
        border = BorderStroke(1.dp, if (inverted) Color.White else CleanHairline),
        modifier = modifier
            .height(58.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (inverted) Color.Black else Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                color = if (inverted) Color.Black else CleanTextSecondary,
                fontSize = 11.sp,
                fontWeight = if (inverted) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}
