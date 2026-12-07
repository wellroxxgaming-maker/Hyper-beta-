package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Elderly
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Nightlife
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CreatorLinks
import com.example.data.UserProfileMode
import com.example.data.VoiceLocaleOption
import com.example.ui.components.StaggeredDownwardItem
import com.example.ui.components.TvActionChip
import com.example.ui.components.TvFocusableRowCard
import kotlinx.coroutines.launch

/**
 * 3-Language AI Active Startup Onboarding & User Profile Setup (Malayalam, Hindi, English).
 * Step 1: AI greets user and asks which language they want (Malayalam, English, Hindi).
 * Step 2: User selects TV mode (Blind / Low-Vision, Elderly / Grandparents, Party / DJ Vibe, Normal).
 * Selecting Blind or Elderly automatically activates the Inbuilt AI + Single-Click Voice Engine.
 */
@Composable
fun OnboardingOverlay(
    selectedProfile: UserProfileMode,
    selectedLocale: VoiceLocaleOption,
    colorLoopEnabled: Boolean,
    guidanceAlreadyShown: Boolean,
    onSelectLocale: (VoiceLocaleOption) -> Unit,
    onSelectProfile: (UserProfileMode) -> Unit,
    onSpeakPrompt: (String) -> Unit,
    onStartVoicePick: () -> Unit,
    onLetsGoWatchGuidance: () -> Unit,
    onSkipToLauncher: () -> Unit,
    onOpenCreatorChannel: () -> Unit
) {
    BackHandler(onBack = onSkipToLauncher)

    val scope = rememberCoroutineScope()
    val exitShiftY = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }
    val initialFocus = remember { FocusRequester() }

    val aiGreeting = when (selectedLocale) {
        VoiceLocaleOption.MALAYALAM ->
            "നമസ്കാരം! iHome Apple AI തയ്യാറാണ്. നിങ്ങൾക്ക് ഇഷ്ടമുള്ള ഭാഷയും (മലയാളം / English / हिन्दी) യൂസർ മോഡും തിരഞ്ഞെടുക്കുക."
        VoiceLocaleOption.HINDI ->
            "नमस्ते! iHome Apple AI तैयार है। कृपया अपनी पसंदीदा भाषा (हिन्दी / English / മലയാളം) और यूज़र मोड चुनें।"
        VoiceLocaleOption.ENGLISH ->
            "Welcome! iHome Apple 3-Language AI is active. Choose your language (English, Malayalam, or Hindi) and select your TV profile below."
    }

    LaunchedEffect(Unit) {
        runCatching { initialFocus.requestFocus() }
    }

    LaunchedEffect(selectedLocale) {
        onSpeakPrompt(aiGreeting)
    }

    fun confirmWithDownwardAnimation(action: () -> Unit) {
        scope.launch {
            launch { exitShiftY.animateTo(56f, tween(210)) }
            exitAlpha.animateTo(0f, tween(200))
            action()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFA060606), Color(0xFF000000))))
            .focusGroup()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp)
                .graphicsLayer {
                    translationY = exitShiftY.value
                    alpha = exitAlpha.value
                },
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF0E0E0E),
            border = BorderStroke(2.dp, Color.White.copy(alpha = 0.85f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "WELCOME TO ${stringResource(R.string.app_name).uppercase()} • AI ACTIVE",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                        Text(
                            text = "${stringResource(R.string.launcher_subtitle)} • by ${CreatorLinks.BUILDER_NAME}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenCreatorChannel,
                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.65f)),
                        modifier = Modifier.testTag("onboarding_subscribe_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Subscriptions,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(CreatorLinks.CREATOR_CHANNEL_LABEL, color = Color.White)
                    }
                }

                // Step 1: Active 3-Language AI Selector Card (Malayalam / English / Hindi)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF171717),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "3-Language AI Active",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = aiGreeting,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VoiceLocaleOption.entries.forEachIndexed { idx, locale ->
                                TvActionChip(
                                    label = locale.label,
                                    icon = Icons.Rounded.Translate,
                                    selected = selectedLocale == locale,
                                    onClick = { onSelectLocale(locale) },
                                    modifier = if (idx == 0) Modifier.focusRequester(initialFocus) else Modifier,
                                    testTag = "onboarding_lang_${locale.shortCode.lowercase()}"
                                )
                            }
                            TvActionChip(
                                label = "Speak Language / Mode",
                                icon = Icons.Rounded.Mic,
                                onClick = onStartVoicePick,
                                testTag = "onboarding_voice_button"
                            )
                        }
                    }
                }

                // Step 2: All 4 User Profile Cards (B&W crisp monochrome)
                UserProfileMode.entries.forEachIndexed { idx, profile ->
                    val isSelected = selectedProfile == profile
                    val icon = when (profile) {
                        UserProfileMode.BLIND_ASSIST -> Icons.Rounded.AccessibilityNew
                        UserProfileMode.NORMAL -> Icons.Rounded.Person
                        UserProfileMode.ELDERLY -> Icons.Rounded.Elderly
                        UserProfileMode.PARTY_DJ -> Icons.Rounded.Nightlife
                    }
                    val badgeLabel = when (profile) {
                        UserProfileMode.BLIND_ASSIST -> "SINGLE-CLICK VOICE + AI ON + B&W"
                        UserProfileMode.ELDERLY -> "AI + VOICE ON • LARGE B&W"
                        UserProfileMode.PARTY_DJ -> "1CM BREATHING PARTY LIGHTING ON"
                        UserProfileMode.NORMAL -> "CLEAN B&W STANDARD"
                    }

                    StaggeredDownwardItem(index = idx, visible = true) {
                        TvFocusableRowCard(
                            onClick = { onSelectProfile(profile) },
                            selected = isSelected,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_option_${profile.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = profile.displayName,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = profile.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isSelected) Color.White else Color(0xFF222222),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f))
                                    ) {
                                        Text(
                                            text = badgeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) Color.Black else Color.White,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = profile.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFD0D0D0)
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected profile",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            confirmWithDownwardAnimation {
                                onSkipToLauncher()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("onboarding_lets_go_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${stringResource(R.string.onboarding_lets_go)} — Enter iHome Apple",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    if (!guidanceAlreadyShown) {
                        OutlinedButton(
                            onClick = { confirmWithDownwardAnimation(onLetsGoWatchGuidance) },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.2.dp, Color.White),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("onboarding_watch_guide_button")
                        ) {
                            Text("Watch Guide", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}
