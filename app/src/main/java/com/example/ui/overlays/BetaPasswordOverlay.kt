package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CreatorLinks
import com.example.ui.theme.LocalBlindHighContrast
import com.example.ui.theme.LocalLauncherAccentColor
import com.example.ui.theme.TvCoralError
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvEmeraldAccent
import com.example.ui.theme.TvFocusWhite
import com.example.ui.theme.TvObsidian
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import kotlinx.coroutines.launch

/**
 * Private Beta Owner Password Gate for iHome Apple / Hyper TV Launcher Beta.
 * Supports D-pad TV remote keypad entry as well as full keyboard passwords,
 * verifying against a locally salted SHA-256 hash.
 */
@Composable
fun BetaPasswordOverlay(
    hasPasswordConfigured: Boolean,
    isChangePasswordFlow: Boolean,
    errorMessage: String?,
    onSetOwnerPassword: (String) -> Unit,
    onSubmitUnlockPassword: (String) -> Unit,
    onCancelChangeFlow: () -> Unit
) {
    val isSetupMode = isChangePasswordFlow
    var passwordInput by remember { mutableStateOf("") }
    var confirmInput by remember { mutableStateOf("") }
    var editingConfirm by remember { mutableStateOf(false) }
    var showChars by remember { mutableStateOf(true) }
    var localError by remember { mutableStateOf<String?>(null) }

    val isBlindBw = LocalBlindHighContrast.current
    val accent = Color.White
    val scope = rememberCoroutineScope()
    val confirmShiftY = remember { Animatable(0f) }
    val confirmAlpha = remember { Animatable(1f) }

    LaunchedEffect(errorMessage) {
        if (!errorMessage.isNullOrBlank()) {
            confirmShiftY.snapTo(0f)
            confirmAlpha.snapTo(1f)
        }
    }

    // Block Back button from bypassing one-time Beta Lock unless canceling a password change
    BackHandler(enabled = true) {
        if (isChangePasswordFlow) {
            onCancelChangeFlow()
        }
    }

    fun appendDigit(digit: String) {
        localError = null
        if (isSetupMode && editingConfirm) {
            if (confirmInput.length < 20) confirmInput += digit
        } else {
            if (passwordInput.length < 20) passwordInput += digit
        }
    }

    fun backspace() {
        localError = null
        if (isSetupMode && editingConfirm) {
            if (confirmInput.isNotEmpty()) confirmInput = confirmInput.dropLast(1)
        } else {
            if (passwordInput.isNotEmpty()) passwordInput = passwordInput.dropLast(1)
        }
    }

    fun submit() {
        val trimmed = passwordInput.trim()
        if (isSetupMode) {
            if (trimmed.length < 4) {
                localError = "Enter at least 4 characters or digits for your Beta password."
                return
            }
            if (!editingConfirm) {
                editingConfirm = true
                return
            }
            if (confirmInput.trim() != trimmed) {
                localError = "Passwords do not match. Re-enter confirmation."
                confirmInput = ""
                return
            }
            scope.launch {
                launch { confirmShiftY.animateTo(52f, tween(200)) }
                confirmAlpha.animateTo(0f, tween(190))
                onSetOwnerPassword(trimmed)
            }
        } else {
            if (trimmed.isEmpty()) {
                localError = "Enter Beta access password (@423) to unlock."
                return
            }
            scope.launch {
                confirmShiftY.animateTo(28f, tween(140))
                onSubmitUnlockPassword(trimmed)
                confirmShiftY.animateTo(0f, tween(140))
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFA050505), Color(0xFF000000)))
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(22.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    translationY = confirmShiftY.value
                    alpha = confirmAlpha.value
                }
                .testTag("beta_password_overlay"),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF0C0C0C),
            border = BorderStroke(
                width = if (isBlindBw) 2.5.dp else 1.4.dp,
                color = Color.White.copy(alpha = if (isBlindBw) 1f else 0.35f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left column: Branding, input field & submit actions
                Column(
                    modifier = Modifier.weight(1.1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSetupMode) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                contentDescription = "Beta Launcher Lock",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "iHome Apple • Hyper TV Launcher Beta",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                            Text(
                                text = "One-Time Beta Access • Built by ${CreatorLinks.BUILDER_NAME}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB3B3B3)
                            )
                        }
                    }

                    Text(
                        text = when {
                            isChangePasswordFlow -> "Change Owner Beta Password"
                            else -> "Enter One-Time Beta Password"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )

                    Text(
                        text = when {
                            isSetupMode && editingConfirm -> "Confirm your custom password below to update Beta access."
                            isSetupMode -> "Set a custom Beta password (min 4 characters) or leave default @423."
                            !hasPasswordConfigured -> "Enter your one-time Beta code using the TV remote keypad (@423). You won't be asked again after unlocking."
                            else -> "Enter your owner Beta password to unlock iHome Apple."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFC8C8C8)
                    )

                    val activeValue = if (isSetupMode && editingConfirm) confirmInput else passwordInput
                    OutlinedTextField(
                        value = activeValue,
                        onValueChange = { next ->
                            localError = null
                            if (isSetupMode && editingConfirm) {
                                confirmInput = next
                            } else {
                                passwordInput = next
                            }
                        },
                        label = {
                            Text(
                                if (isSetupMode && editingConfirm) "Confirm Beta Password"
                                else "Beta Password"
                            )
                        },
                        singleLine = true,
                        visualTransformation = if (showChars) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showChars = !showChars }) {
                                Icon(
                                    imageVector = if (showChars) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Toggle password visibility",
                                    tint = Color(0xFFBDBDBD)
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = Color(0x55FFFFFF),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = Color.White,
                            unfocusedLabelColor = Color(0xFFB3B3B3)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("beta_password_input")
                    )

                    val shownError = localError ?: errorMessage
                    if (!shownError.isNullOrBlank()) {
                        Text(
                            text = shownError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvCoralError,
                            modifier = Modifier.testTag("beta_password_error")
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { submit() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("beta_password_submit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Confirm password",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isSetupMode && !editingConfirm -> "Next: Confirm"
                                    isSetupMode -> "Save & Unlock"
                                    else -> "Unlock Launcher"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        if (isSetupMode && editingConfirm) {
                            OutlinedButton(
                                onClick = {
                                    editingConfirm = false
                                    confirmInput = ""
                                    localError = null
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color(0x55FFFFFF)),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Edit First Entry", color = Color.White)
                            }
                        } else if (isChangePasswordFlow) {
                            OutlinedButton(
                                onClick = onCancelChangeFlow,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color(0x55FFFFFF)),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Cancel", color = Color.White)
                            }
                        }
                    }
                }

                // Right column: D-pad TV Remote Numeric + "@" Keypad
                Surface(
                    modifier = Modifier.weight(0.9f),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF161616),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "TV Remote Keypad (B&W)",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                        val rows = listOf(
                            listOf("1", "2", "3"),
                            listOf("4", "5", "6"),
                            listOf("7", "8", "9")
                        )
                        rows.forEach { rowDigits ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowDigits.forEach { d ->
                                    TvKeypadButton(
                                        label = d,
                                        onClick = { appendDigit(d) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("beta_key_$d")
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TvKeypadButton(
                                label = "@",
                                onClick = { appendDigit("@") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("beta_key_at")
                            )
                            TvKeypadButton(
                                label = "0",
                                onClick = { appendDigit("0") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("beta_key_0")
                            )
                            TvKeypadIconButton(
                                onClick = { backspace() },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("beta_key_del")
                            )
                        }
                        TvKeypadButton(
                            label = "CLEAR",
                            accent = Color(0xFFD4D4D4),
                            onClick = {
                                if (isSetupMode && editingConfirm) confirmInput = "" else passwordInput = ""
                                localError = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("beta_key_clr")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvKeypadButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = TvTextPrimary
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isBlindBw = LocalBlindHighContrast.current
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    isBlindBw && isFocused -> Color.Black
                    isBlindBw -> Color(0xFF1A1A1A)
                    isFocused -> Color(0xFFE5ECF4)
                    else -> Color(0x28FFFFFF)
                }
            )
            .border(
                width = when {
                    isBlindBw && isFocused -> 3.dp
                    isFocused -> 2.dp
                    else -> 1.dp
                },
                color = if (isFocused) TvFocusWhite else Color(0x36FFFFFF),
                shape = RoundedCornerShape(14.dp)
            )
            .focusable(interactionSource = interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = when {
                isBlindBw -> Color.White
                isFocused -> TvObsidian
                else -> accent
            }
        )
    }
}

@Composable
private fun TvKeypadIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isBlindBw = LocalBlindHighContrast.current
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    isBlindBw && isFocused -> Color.Black
                    isBlindBw -> Color(0xFF1A1A1A)
                    isFocused -> Color(0xFFE5ECF4)
                    else -> Color(0x28FFFFFF)
                }
            )
            .border(
                width = when {
                    isBlindBw && isFocused -> 3.dp
                    isFocused -> 2.dp
                    else -> 1.dp
                },
                color = if (isFocused) TvFocusWhite else Color(0x36FFFFFF),
                shape = RoundedCornerShape(14.dp)
            )
            .focusable(interactionSource = interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Backspace,
            contentDescription = "Backspace",
            tint = when {
                isBlindBw -> Color.White
                isFocused -> TvObsidian
                else -> TvTextPrimary
            },
            modifier = Modifier.size(20.dp)
        )
    }
}
