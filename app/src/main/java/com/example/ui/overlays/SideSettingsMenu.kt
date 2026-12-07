package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MotionPhotosOn
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Nightlife
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppDestructionAnimation
import com.example.data.ColorContrastMode
import com.example.data.CreatorLinks
import com.example.data.DeviceMemoryInfo
import com.example.data.EdgeLightingStyle
import com.example.data.EdgeSignalMode
import com.example.data.LauncherAppItem
import com.example.data.LauncherSettingsState
import com.example.data.OverlayScreen
import com.example.data.PerformanceMode
import com.example.data.ScreenSaverStyle
import com.example.data.SettingsSectionTab
import com.example.data.UserProfileMode
import com.example.data.VoiceLocaleOption
import com.example.ui.components.StaggeredDownwardItem
import com.example.ui.components.TvFocusableRowCard
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * CleanYourTV Black & White Settings Architecture with B&W Logos on EVERY SINGLE OPTION!
 * - Zero technical Video Upload / Video Encoder / Chrome Upload rows exposed in Settings (background engine only).
 * - Dedicated Light Controlling & Party Mode (including Motion Detection, Signal Modes, Cinema/Music AI).
 * - Mandatory Trucker of Well ROXX Channel Notifications badge (Always Active — cannot be turned OFF).
 * - Strict D-pad focus trapping (`focusGroup()` + `FocusRequester`) with zero background focus leakage.
 */
@Composable
fun SideSettingsMenu(
    initialSection: SettingsSectionTab,
    settings: LauncherSettingsState,
    channelMonitorStatus: String,
    allTvApps: List<LauncherAppItem>,
    visibleTvApps: List<LauncherAppItem>,
    memoryInfo: DeviceMemoryInfo,
    overlayPermissionGranted: Boolean,
    onClose: () -> Unit,
    onNavigate: (OverlayScreen) -> Unit,
    onSpeakFocus: (String) -> Unit,
    onSetDockColumns: (Int) -> Unit,
    onSetDockOpacity: (Int) -> Unit,
    onSetClockFormat: (Int) -> Unit,
    onCycleUserProfile: (UserProfileMode) -> Unit,
    onSelectVoiceLocale: (VoiceLocaleOption) -> Unit,
    onToggleBlindVoiceReadout: (Boolean) -> Unit,
    onOpenAccessibilityVoiceSettings: () -> Unit,
    onToggleBlackAndWhiteTheme: (Boolean) -> Unit,
    onCycleContrastMode: (ColorContrastMode) -> Unit,
    onChangeContrastBoost: (Float) -> Unit,
    onToggleAutoColorAdjust: (Boolean) -> Unit,
    onChangeRainbowHue: (Float) -> Unit,
    onToggleDynamicFocus: (Boolean) -> Unit,
    onToggleIconColorLoop: (Boolean) -> Unit,
    onTogglePartyMode: (Boolean) -> Unit,
    onToggleMotionDetection: (Boolean) -> Unit,
    onToggleCinematicMode: (Boolean) -> Unit,
    onToggleMusicMode: (Boolean) -> Unit,
    onSelectEdgeSignalMode: (EdgeSignalMode) -> Unit,
    onUpdateEdgeLighting: (Boolean, EdgeLightingStyle?) -> Unit,
    onToggleCrossAppOverlay: (Boolean) -> Unit,
    onSelectDestructionAnimation: (AppDestructionAnimation) -> Unit,
    onToggleLiveWallpaperSound: (Boolean) -> Unit,
    onChangeLiveWallpaperVolume: (Float) -> Unit,
    onToggleBetaLockOnBoot: (Boolean) -> Unit,
    onLockLauncherNow: () -> Unit,
    onChangeBetaPassword: () -> Unit,
    onUpdateModuleVisibility: (
        showClock: Boolean?,
        showBoot: Boolean?,
        showSpeedTest: Boolean?,
        showFloatingQuick: Boolean?,
        showClimate: Boolean?,
        showGemini: Boolean?,
        showPartySwitch: Boolean?,
        showCinemaMusic: Boolean?
    ) -> Unit,
    onToggleDockAppVisible: (String, Boolean) -> Unit,
    onMoveDockApp: (String, Int) -> Unit,
    onResetDockOrder: () -> Unit,
    onSetPerformanceMode: (PerformanceMode) -> Unit,
    onSelectScreenSaverStyle: (ScreenSaverStyle) -> Unit,
    onPreviewScreenSaver: () -> Unit,
    onToggleIconFlowing: (Boolean) -> Unit,
    onOpenCreatorChannel: () -> Unit,
    onOpenSystemSettings: () -> Unit
) {
    var activeSection by remember(initialSection) { mutableStateOf(initialSection) }

    BackHandler {
        when (activeSection) {
            SettingsSectionTab.LIGHT_PARTY_CONTROL -> activeSection = SettingsSectionTab.LAUNCHER_SETTINGS
            SettingsSectionTab.DROPDOWN -> onClose()
            else -> activeSection = SettingsSectionTab.DROPDOWN
        }
    }

    if (activeSection == SettingsSectionTab.DROPDOWN) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x52000000))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose
                )
        ) {
            CleanYourTvQuickSettingsDropdown(
                onSelectSection = { activeSection = it },
                onSpeakFocus = onSpeakFocus,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 74.dp, end = 48.dp)
            )
        }
    } else {
        val firstSectionFocusRequester = remember { FocusRequester() }
        LaunchedEffect(activeSection) {
            delay(50L)
            runCatching { firstSectionFocusRequester.requestFocus() }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0A0A))
                .focusGroup()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("settings_fullscreen_container"),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 980.dp)
                    .padding(horizontal = 56.dp, vertical = 26.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CleanSettingsPillAction(
                        label = "Back",
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        selected = false,
                        onClick = {
                            if (activeSection == SettingsSectionTab.LIGHT_PARTY_CONTROL) {
                                activeSection = SettingsSectionTab.LAUNCHER_SETTINGS
                            } else {
                                activeSection = SettingsSectionTab.DROPDOWN
                            }
                        },
                        modifier = Modifier
                            .focusRequester(firstSectionFocusRequester)
                            .testTag("settings_back_button")
                    )

                    Text(
                        text = when (activeSection) {
                            SettingsSectionTab.LAUNCHER_SETTINGS -> "Launcher settings"
                            SettingsSectionTab.MODULE_CARDS -> "Module cards & Widgets"
                            SettingsSectionTab.EDIT_DOCK -> "Edit dock"
                            SettingsSectionTab.REORDER_APPS -> "Reorder apps"
                            SettingsSectionTab.LIGHT_PARTY_CONTROL -> "Light Control & Party Mode"
                            SettingsSectionTab.DROPDOWN -> "Settings"
                        },
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                when (activeSection) {
                    SettingsSectionTab.LAUNCHER_SETTINGS -> CleanLauncherSettingsContent(
                        settings = settings,
                        channelMonitorStatus = channelMonitorStatus,
                        memoryInfo = memoryInfo,
                        onNavigate = onNavigate,
                        onOpenLightPartyControl = { activeSection = SettingsSectionTab.LIGHT_PARTY_CONTROL },
                        onSpeakFocus = onSpeakFocus,
                        onSetDockColumns = onSetDockColumns,
                        onSetDockOpacity = onSetDockOpacity,
                        onSetClockFormat = onSetClockFormat,
                        onCycleUserProfile = onCycleUserProfile,
                        onSelectVoiceLocale = onSelectVoiceLocale,
                        onToggleBlindVoiceReadout = onToggleBlindVoiceReadout,
                        onOpenAccessibilityVoiceSettings = onOpenAccessibilityVoiceSettings,
                        onToggleBlackAndWhiteTheme = onToggleBlackAndWhiteTheme,
                        onCycleContrastMode = onCycleContrastMode,
                        onChangeContrastBoost = onChangeContrastBoost,
                        onToggleAutoColorAdjust = onToggleAutoColorAdjust,
                        onChangeRainbowHue = onChangeRainbowHue,
                        onToggleDynamicFocus = onToggleDynamicFocus,
                        onToggleIconColorLoop = onToggleIconColorLoop,
                        onSelectDestructionAnimation = onSelectDestructionAnimation,
                        onToggleLiveWallpaperSound = onToggleLiveWallpaperSound,
                        onChangeLiveWallpaperVolume = onChangeLiveWallpaperVolume,
                        onToggleBetaLockOnBoot = onToggleBetaLockOnBoot,
                        onLockLauncherNow = onLockLauncherNow,
                        onChangeBetaPassword = onChangeBetaPassword,
                        onSetPerformanceMode = onSetPerformanceMode,
                        onSelectScreenSaverStyle = onSelectScreenSaverStyle,
                        onPreviewScreenSaver = onPreviewScreenSaver,
                        onToggleIconFlowing = onToggleIconFlowing,
                        onOpenCreatorChannel = onOpenCreatorChannel,
                        onOpenSystemSettings = onOpenSystemSettings
                    )

                    SettingsSectionTab.LIGHT_PARTY_CONTROL -> LightAndPartyControlPanel(
                        settings = settings,
                        overlayPermissionGranted = overlayPermissionGranted,
                        onSpeakFocus = onSpeakFocus,
                        onTogglePartyMode = onTogglePartyMode,
                        onToggleMotionDetection = onToggleMotionDetection,
                        onToggleCinematicMode = onToggleCinematicMode,
                        onToggleMusicMode = onToggleMusicMode,
                        onSelectEdgeSignalMode = onSelectEdgeSignalMode,
                        onUpdateEdgeLighting = onUpdateEdgeLighting,
                        onToggleCrossAppOverlay = onToggleCrossAppOverlay
                    )

                    SettingsSectionTab.MODULE_CARDS -> CleanModuleCardsPanel(
                        settings = settings,
                        onSpeakFocus = onSpeakFocus,
                        onUpdateModuleVisibility = onUpdateModuleVisibility
                    )

                    SettingsSectionTab.EDIT_DOCK -> CleanEditDockPanel(
                        allTvApps = allTvApps,
                        hiddenIds = settings.hiddenDockAppIds,
                        onSpeakFocus = onSpeakFocus,
                        onToggleDockAppVisible = onToggleDockAppVisible
                    )

                    SettingsSectionTab.REORDER_APPS -> CleanReorderAppsPanel(
                        visibleTvApps = visibleTvApps,
                        onSpeakFocus = onSpeakFocus,
                        onMoveDockApp = onMoveDockApp,
                        onResetDockOrder = onResetDockOrder
                    )

                    SettingsSectionTab.DROPDOWN -> Unit
                }

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun CleanYourTvQuickSettingsDropdown(
    onSelectSection: (SettingsSectionTab) -> Unit,
    onSpeakFocus: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val firstItemFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(35L)
        runCatching { firstItemFocus.requestFocus() }
    }

    // EVERY SINGLE DROPDOWN OPTION HAS A CRISP B&W LOGO!
    val entries = listOf(
        Triple(SettingsSectionTab.LAUNCHER_SETTINGS, "Launcher settings", Icons.Rounded.Tune),
        Triple(SettingsSectionTab.LIGHT_PARTY_CONTROL, "Light & Party Mode", Icons.Rounded.Nightlife),
        Triple(SettingsSectionTab.MODULE_CARDS, "Module cards", Icons.Rounded.DashboardCustomize),
        Triple(SettingsSectionTab.EDIT_DOCK, "Edit dock", Icons.Rounded.Apps),
        Triple(SettingsSectionTab.REORDER_APPS, "Reorder apps", Icons.AutoMirrored.Rounded.Sort)
    )

    Surface(
        modifier = modifier
            .width(280.dp)
            .focusGroup()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .testTag("settings_dropdown_card"),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xF8101010),
        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.55f)),
        shadowElevation = 18.dp
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            entries.forEachIndexed { idx, (tab, title, icon) ->
                StaggeredDownwardItem(index = idx, visible = true) {
                    CleanDropdownOptionRow(
                        label = title,
                        icon = icon,
                        onFocused = { onSpeakFocus(title) },
                        onClick = { onSelectSection(tab) },
                        modifier = Modifier
                            .then(if (idx == 0) Modifier.focusRequester(firstItemFocus) else Modifier)
                            .testTag("settings_dropdown_${tab.name.lowercase()}")
                    )
                }
            }
        }
    }
}

@Composable
private fun CleanDropdownOptionRow(
    label: String,
    icon: ImageVector,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isFocused) Color.White else Color(0xFF181818))
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) Color.White else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp)
            )
            .onFocusChanged { if (it.isFocused) onFocused() }
            .focusable(interactionSource = interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isFocused) Color.Black else Color.White,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
            color = if (isFocused) Color.Black else Color.White
        )
    }
}

@Composable
private fun CleanSettingsPillAction(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    isFocused -> Color.White
                    selected -> Color(0xFF2B2B2B)
                    else -> Color(0xFF161616)
                }
            )
            .border(
                width = if (isFocused || selected) 2.dp else 1.dp,
                color = if (isFocused || selected) Color.White else Color.White.copy(alpha = 0.24f),
                shape = RoundedCornerShape(14.dp)
            )
            .focusable(interactionSource = interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isFocused) Color.Black else Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = if (isFocused) Color.Black else Color.White
        )
    }
}

@Composable
private fun SettingsSectionHeading(icon: ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = Color.White)
    }
}

@Composable
private fun CleanLauncherSettingsContent(
    settings: LauncherSettingsState,
    channelMonitorStatus: String,
    memoryInfo: DeviceMemoryInfo,
    onNavigate: (OverlayScreen) -> Unit,
    onOpenLightPartyControl: () -> Unit,
    onSpeakFocus: (String) -> Unit,
    onSetDockColumns: (Int) -> Unit,
    onSetDockOpacity: (Int) -> Unit,
    onSetClockFormat: (Int) -> Unit,
    onCycleUserProfile: (UserProfileMode) -> Unit,
    onSelectVoiceLocale: (VoiceLocaleOption) -> Unit,
    onToggleBlindVoiceReadout: (Boolean) -> Unit,
    onOpenAccessibilityVoiceSettings: () -> Unit,
    onToggleBlackAndWhiteTheme: (Boolean) -> Unit,
    onCycleContrastMode: (ColorContrastMode) -> Unit,
    onChangeContrastBoost: (Float) -> Unit,
    onToggleAutoColorAdjust: (Boolean) -> Unit,
    onChangeRainbowHue: (Float) -> Unit,
    onToggleDynamicFocus: (Boolean) -> Unit,
    onToggleIconColorLoop: (Boolean) -> Unit,
    onSelectDestructionAnimation: (AppDestructionAnimation) -> Unit,
    onToggleLiveWallpaperSound: (Boolean) -> Unit,
    onChangeLiveWallpaperVolume: (Float) -> Unit,
    onToggleBetaLockOnBoot: (Boolean) -> Unit,
    onLockLauncherNow: () -> Unit,
    onChangeBetaPassword: () -> Unit,
    onSetPerformanceMode: (PerformanceMode) -> Unit,
    onSelectScreenSaverStyle: (ScreenSaverStyle) -> Unit,
    onPreviewScreenSaver: () -> Unit,
    onToggleIconFlowing: (Boolean) -> Unit,
    onOpenCreatorChannel: () -> Unit,
    onOpenSystemSettings: () -> Unit
) {
    var step = 0

    // === CORE CLEAN YOUR TV SETTINGS (WITH B&W LOGOS ON EVERY ITEM) ===
    SettingsSectionHeading(icon = Icons.Rounded.GridView, title = "Dock Columns")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(4, 5, 6, 7).forEach { cols ->
            CleanSettingsPillAction(
                label = "$cols",
                icon = Icons.Rounded.GridView,
                selected = settings.dockColumns == cols,
                onClick = { onSetDockColumns(cols) },
                modifier = Modifier.testTag("settings_columns_$cols")
            )
        }
    }

    SettingsSectionHeading(icon = Icons.Rounded.Opacity, title = "Dock Opacity")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(100, 70, 50, 30).forEach { pct ->
            CleanSettingsPillAction(
                label = "$pct%",
                icon = Icons.Rounded.Opacity,
                selected = settings.dockOpacityPercent == pct,
                onClick = { onSetDockOpacity(pct) },
                modifier = Modifier.testTag("settings_dock_opacity_$pct")
            )
        }
    }

    SettingsSectionHeading(icon = Icons.Rounded.Schedule, title = "Clock Format")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(0 to "System", 1 to "12-hour", 2 to "24-hour").forEach { (mode, label) ->
            CleanSettingsPillAction(
                label = label,
                icon = Icons.Rounded.Schedule,
                selected = settings.clockFormatMode == mode,
                onClick = { onSetClockFormat(mode) },
                modifier = Modifier.testTag("settings_clock_format_$mode")
            )
        }
    }

    HorizontalDivider(color = Color.White.copy(alpha = 0.16f), modifier = Modifier.padding(vertical = 6.dp))

    // 1. Wallpapers (Includes Remove Wallpaper, Default Wallpaper & Background 4K Live Video Picker)
    SettingsNavRow(
        index = step++,
        icon = Icons.Rounded.Wallpaper,
        title = "Wallpapers (Remove / Default / CleanYourTV / 4K Live)",
        subtitle = "Set CleanYourTV presets, 4K Live Video wallpaper, Default, or Remove Wallpaper",
        onFocused = { onSpeakFocus("Wallpapers") },
        onClick = { onNavigate(OverlayScreen.WallpaperPicker) },
        testTag = "settings_wallpapers_row"
    )

    // 2. Light Controlling & Party Mode (Motion Detection, Cinema/Music AI, Signal Modes)
    SettingsNavRow(
        index = step++,
        icon = Icons.Rounded.Nightlife,
        title = "Light Controlling, Party Mode & AI Scene Modes",
        subtitle = "Party 1cm breathing edge light, Motion Detection, Music RGB, Police Red-Blue, Cinema & Sad Bass",
        onFocused = { onSpeakFocus("Light controlling and Party Mode") },
        onClick = onOpenLightPartyControl,
        testTag = "settings_light_party_row"
    )

    // 3. Clear Storage TV and Performance (System Tracing, Temp Cleaner & Auto Old Beta APK Remover)
    SettingsNavRow(
        index = step++,
        icon = Icons.Rounded.CleaningServices,
        title = "Clear Storage TV and Performance",
        subtitle = "System tracing lag shield, temp file cleaner & auto old Beta APK remover",
        onFocused = { onSpeakFocus("Clear Storage TV and Performance") },
        onClick = { onNavigate(OverlayScreen.TvCleaner) },
        testTag = "settings_clear_storage_row"
    )

    // 4. Shizuku + Grant & Bloatware Remover (with Gemini AI Safety Guide)
    SettingsNavRow(
        index = step++,
        icon = Icons.Rounded.Shield,
        title = "Shizuku + Grant & Bloatware Remover",
        subtitle = "Detect Shizuku, grant Wireless Debugging, and inspect packages with Gemini AI guide",
        onFocused = { onSpeakFocus("Shizuku and Bloatware Remover") },
        onClick = { onNavigate(OverlayScreen.Debloater) },
        testTag = "settings_debloater_row"
    )

    // 5. App Destruction / Dissolve Animations (2 Selectable Styles + OFF)
    SettingsNavRow(
        index = step++,
        icon = Icons.Rounded.Animation,
        title = "App Launch Animation: ${settings.destructionAnimation.label}",
        subtitle = settings.destructionAnimation.subtitle,
        onFocused = { onSpeakFocus("App launch destruction animation") },
        onClick = {
            val all = AppDestructionAnimation.entries
            val next = all[(all.indexOf(settings.destructionAnimation) + 1) % all.size]
            onSelectDestructionAnimation(next)
        },
        testTag = "settings_destruction_anim_row"
    )

    // 6. Bluetooth Speaker & Mobile Remote Control
    SettingsNavRow(
        index = step++,
        icon = Icons.Rounded.PhoneAndroid,
        title = "Bluetooth Speaker & Mobile Phone Remote",
        subtitle = "Full-time BT speaker auto-monitor + control TV via phone Bluetooth, Wi-Fi, or Hotspot",
        onFocused = { onSpeakFocus("Bluetooth speaker and mobile remote") },
        onClick = { onNavigate(OverlayScreen.MobileControl) },
        testTag = "settings_mobile_control_row"
    )

    // 7. User Profile & 3-Language AI / Single-Click Voice Engine
    SettingsNavRow(
        index = step++,
        icon = Icons.Rounded.Person,
        title = "User Profile: ${settings.userProfile.displayName}",
        subtitle = "Cycle Normal / Blind B&W / Elderly (AI+Voice ON) / Party DJ",
        onFocused = { onSpeakFocus("User profile") },
        onClick = {
            val modes = UserProfileMode.entries
            val next = modes[(modes.indexOf(settings.userProfile) + 1) % modes.size]
            onCycleUserProfile(next)
        },
        testTag = "settings_profile_row"
    )

    SettingsNavRow(
        index = step++,
        icon = Icons.Rounded.Translate,
        title = "AI & Voice Language: ${settings.voiceLocale.label}",
        subtitle = "Cycle English (EN) / മലയാളം (ML) / हिन्दी (HI) for AI & Voice Engine",
        onFocused = { onSpeakFocus("Voice language") },
        onClick = {
            val all = VoiceLocaleOption.entries
            val next = all[(all.indexOf(settings.voiceLocale) + 1) % all.size]
            onSelectVoiceLocale(next)
        },
        testTag = "settings_voice_locale_row"
    )

    SettingsToggleRow(
        index = step++,
        icon = Icons.Rounded.AccessibilityNew,
        title = "Single-Click Voice Readout Engine",
        subtitle = "Reads focused apps & tiles in ML/HI/EN with instant single-click open",
        checked = settings.blindVoiceReadoutEnabled,
        onFocused = { onSpeakFocus("Single click voice readout") },
        onCheckedChange = onToggleBlindVoiceReadout,
        testTag = "settings_blind_voice_switch"
    )

    SettingsNavRow(
        index = step++,
        icon = Icons.Rounded.RecordVoiceOver,
        title = "External App Voice Accessibility (YouTube / SmartTube)",
        subtitle = "Enable iHome Apple Voice Service in Android TV Accessibility to read external video titles",
        onFocused = { onSpeakFocus("External app voice accessibility") },
        onClick = onOpenAccessibilityVoiceSettings,
        testTag = "settings_ext_accessibility_row"
    )

    // 8. Theme, Contrast & Rainbow Picker
    SettingsToggleRow(
        index = step++,
        icon = Icons.Rounded.Contrast,
        title = "Black & White Monochrome Theme (Default)",
        subtitle = "Crisp B&W high-contrast logos, text, and borders across launcher",
        checked = settings.blackAndWhiteThemeEnabled,
        onFocused = { onSpeakFocus("Black and white theme") },
        onCheckedChange = onToggleBlackAndWhiteTheme,
        testTag = "settings_bw_theme_switch"
    )

    SettingsToggleRow(
        index = step++,
        icon = Icons.Rounded.Palette,
        title = "Dynamic Focus Background Shift",
        subtitle = "Ambient background glow smoothly shifts to match the focused app",
        checked = settings.dynamicFocusShiftEnabled,
        onFocused = { onSpeakFocus("Dynamic focus background shift") },
        onCheckedChange = onToggleDynamicFocus,
        testTag = "settings_dynamic_focus_switch"
    )

    SettingsToggleRow(
        index = step++,
        icon = Icons.Rounded.AutoAwesome,
        title = "App Icon Flowing Effect (CleanYourTV Sheen)",
        subtitle = "Smooth monochrome flowing shimmer across TV app icons on Home screen",
        checked = settings.iconFlowingEffectEnabled,
        onFocused = { onSpeakFocus("App icon flowing effect") },
        onCheckedChange = onToggleIconFlowing,
        testTag = "settings_icon_flowing_switch"
    )

    SettingsNavRow(
        index = step++,
        icon = Icons.Rounded.Wallpaper,
        title = "CleanYourTV Screen Saver: ${settings.screenSaverStyle.label}",
        subtitle = "${settings.screenSaverStyle.subtitle} (Tap to cycle style • Auto-starts after idle)",
        onFocused = { onSpeakFocus("CleanYourTV Screen Saver") },
        onClick = {
            val all = ScreenSaverStyle.entries
            val next = all[(all.indexOf(settings.screenSaverStyle) + 1) % all.size]
            onSelectScreenSaverStyle(next)
        },
        testTag = "settings_screensaver_style_row"
    )

    SettingsNavRow(
        index = step++,
        icon = Icons.Rounded.LightMode,
        title = "Start CleanYourTV Screen Saver Now",
        subtitle = "Preview ${settings.screenSaverStyle.label} live on full TV screen",
        onFocused = { onSpeakFocus("Start Screen Saver Now") },
        onClick = onPreviewScreenSaver,
        testTag = "settings_screensaver_preview_row"
    )

    SettingsToggleRow(
        index = step++,
        icon = Icons.Rounded.AutoAwesome,
        title = "Icon Color-Loop Animation",
        subtitle = "Optional subtle prism highlight on utility icons",
        checked = settings.customIconColorLoopEnabled,
        onFocused = { onSpeakFocus("Icon color loop") },
        onCheckedChange = onToggleIconColorLoop,
        testTag = "settings_color_loop_switch"
    )

    SettingsNavRow(
        index = step++,
        icon = Icons.Rounded.Contrast,
        title = "Color Contrast Mode: ${settings.colorContrastMode.label}",
        subtitle = "Cycle Black & White / High Contrast / Standard Frosted",
        onFocused = { onSpeakFocus("Color contrast mode") },
        onClick = {
            val modes = ColorContrastMode.entries
            val next = modes[(modes.indexOf(settings.colorContrastMode) + 1) % modes.size]
            onCycleContrastMode(next)
        },
        testTag = "settings_contrast_mode_row"
    )

    SettingsToggleRow(
        index = step++,
        icon = Icons.Rounded.AutoFixHigh,
        title = "Auto Color Adjustment",
        subtitle = "ON adapts automatically; OFF uses custom Rainbow Picker hue",
        checked = settings.autoColorAdjustEnabled,
        onFocused = { onSpeakFocus("Auto color adjustment") },
        onCheckedChange = onToggleAutoColorAdjust,
        testTag = "settings_auto_color_switch"
    )

    RainbowColorPickerCard(
        hueDegrees = settings.rainbowHueDegrees,
        contrastBoost = settings.contrastBoost,
        onHueChange = onChangeRainbowHue,
        onContrastBoostChange = onChangeContrastBoost
    )

    // 9. Live Wallpaper Audio
    SettingsToggleRow(
        index = step++,
        icon = Icons.AutoMirrored.Rounded.VolumeUp,
        title = "4K Live Wallpaper Audio",
        subtitle = "Play sound for live motion & 4K video wallpapers",
        checked = settings.liveWallpaperSoundEnabled,
        onFocused = { onSpeakFocus("Live wallpaper audio") },
        onCheckedChange = onToggleLiveWallpaperSound,
        testTag = "settings_live_sound_switch"
    )

    if (settings.liveWallpaperSoundEnabled) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF171717),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(
                    text = "Live Wallpaper Volume: ${(settings.liveWallpaperVolume * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
                Slider(
                    value = settings.liveWallpaperVolume,
                    onValueChange = onChangeLiveWallpaperVolume,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White)
                )
            }
        }
    }

    // 10. Button Mapper, Launch on Boot, Guidance Video, Beta Lock, Low-RAM, System Settings
    SettingsNavRow(
        index = step++,
        icon = Icons.Rounded.Gamepad,
        title = "Button Mapper & Launch on Boot",
        subtitle = "Remap TV remote keys safely & choose app to launch automatically on TV boot",
        onFocused = { onSpeakFocus("Button mapper and launch on boot") },
        onClick = { onNavigate(OverlayScreen.ButtonMapper) },
        testTag = "settings_button_mapper_row"
    )

    SettingsNavRow(
        index = step++,
        icon = Icons.Rounded.OndemandVideo,
        title = "Guidance Video (Replay Anytime)",
        subtitle = "Watch official iHome Apple setup video (${CreatorLinks.BUILDER_NAME})",
        onFocused = { onSpeakFocus("Guidance video") },
        onClick = { onNavigate(OverlayScreen.GuidanceVideo) },
        testTag = "settings_guidance_video_row"
    )

    SettingsToggleRow(
        index = step++,
        icon = Icons.Rounded.Lock,
        title = "Prompt Beta Password on Next Launch",
        subtitle = "Normally unlocked one-time (@423); turn ON only if you want to lock next launch",
        checked = !settings.betaUnlockedOnce,
        onFocused = { onSpeakFocus("Beta password lock") },
        onCheckedChange = onToggleBetaLockOnBoot,
        testTag = "settings_beta_lock_switch"
    )

    SettingsNavRow(
        index = step++,
        icon = Icons.Rounded.Key,
        title = "Change Beta Password",
        subtitle = "Set a custom owner password or lock now",
        onFocused = { onSpeakFocus("Change beta password") },
        onClick = onChangeBetaPassword,
        testTag = "settings_change_beta_password_row"
    )

    SettingsNavRow(
        index = step++,
        icon = Icons.Rounded.Lock,
        title = "Lock Launcher Now",
        subtitle = "Show private Beta password screen immediately",
        onFocused = { onSpeakFocus("Lock launcher now") },
        onClick = onLockLauncherNow,
        testTag = "settings_lock_now_row"
    )

    SettingsNavRow(
        index = step++,
        icon = Icons.Rounded.AccessibilityNew,
        title = "Accessibility Number & Combo Shortcuts (1, 2, 3, 00, 0, 9)",
        subtitle = "Instant TV remote digit shortcuts for Live News, Music, Gemini AI, Time & Screen Saver",
        onFocused = { onSpeakFocus("Accessibility Number Shortcuts") },
        onClick = { onNavigate(OverlayScreen.NumberShortcuts) },
        testTag = "settings_number_shortcuts_row"
    )

    // FIXED: Explicit 3-State Performance Mode <-> Safe Mode <-> Auto (never gets stuck in Safe Mode!)
    val effectiveSafe = when (settings.performanceMode) {
        PerformanceMode.PERFORMANCE_MODE -> false
        PerformanceMode.SAFE_MODE -> true
        PerformanceMode.AUTO -> memoryInfo.isLowRamDevice
    }
    SettingsNavRow(
        index = step++,
        icon = Icons.Rounded.Speed,
        title = "Performance Engine: ${settings.performanceMode.label}",
        subtitle = "Active: ${if (effectiveSafe) "Safe Mode" else "Full Performance Mode"} • ${memoryInfo.availableRamMb}MB / ${memoryInfo.totalRamMb}MB • ${memoryInfo.abiSummary} (Tap to switch)",
        onFocused = { onSpeakFocus("Performance Mode Switch") },
        onClick = {
            val all = PerformanceMode.entries
            val next = all[(all.indexOf(settings.performanceMode) + 1) % all.size]
            onSetPerformanceMode(next)
        },
        testTag = "settings_performance_mode_row"
    )

    SettingsNavRow(
        index = step++,
        icon = Icons.Rounded.Settings,
        title = "Android TV System Settings",
        subtitle = "Network, display, Bluetooth, accessibility & default Home app",
        onFocused = { onSpeakFocus("Android TV system settings") },
        onClick = onOpenSystemSettings,
        testTag = "settings_android_system_row"
    )

    // MANDATORY PERMANENT CHANNEL NOTIFICATION STATUS (NO OFF TOGGLE!)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF161616),
        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.42f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_mandatory_channel_notify_card")
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = "Mandatory Channel Notifications",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Channel Upload Notifications • ALWAYS ACTIVE (Permanent)",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(
                    text = "$channelMonitorStatus • Videos & Shorts from ${CreatorLinks.CREATOR_CHANNEL_LABEL} (cannot be disabled)",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCCCCCC)
                )
            }
        }
    }

    SettingsNavRow(
        index = step++,
        icon = Icons.Rounded.Subscriptions,
        title = "Open ${CreatorLinks.CREATOR_CHANNEL_LABEL} YouTube Channel",
        subtitle = "${CreatorLinks.CREATOR_CHANNEL_HANDLE} • Built by ${CreatorLinks.BUILDER_NAME}",
        onFocused = { onSpeakFocus("Open Trucker of Well ROXX channel") },
        onClick = onOpenCreatorChannel,
        testTag = "settings_subscribe_creator_row"
    )
}

@Composable
private fun LightAndPartyControlPanel(
    settings: LauncherSettingsState,
    overlayPermissionGranted: Boolean,
    onSpeakFocus: (String) -> Unit,
    onTogglePartyMode: (Boolean) -> Unit,
    onToggleMotionDetection: (Boolean) -> Unit,
    onToggleCinematicMode: (Boolean) -> Unit,
    onToggleMusicMode: (Boolean) -> Unit,
    onSelectEdgeSignalMode: (EdgeSignalMode) -> Unit,
    onUpdateEdgeLighting: (Boolean, EdgeLightingStyle?) -> Unit,
    onToggleCrossAppOverlay: (Boolean) -> Unit
) {
    var step = 0
    SettingsToggleRow(
        index = step++,
        icon = Icons.Rounded.Nightlife,
        title = "Party Mode & 1cm Breathing Edge Lighting",
        subtitle = "OFF = zero unwanted light over Home wallpaper; ON = 1cm inward fading breathing border",
        checked = settings.partyModeEnabled,
        onFocused = { onSpeakFocus("Party Mode") },
        onCheckedChange = onTogglePartyMode,
        testTag = "light_party_mode_switch"
    )
    SettingsToggleRow(
        index = step++,
        icon = Icons.Rounded.MotionPhotosOn,
        title = "Party Motion Detection Mode",
        subtitle = "Adapts Party & Cinema lighting pulse dynamically to motion / sound activity",
        checked = settings.motionDetectionEnabled,
        onFocused = { onSpeakFocus("Party motion detection") },
        onCheckedChange = onToggleMotionDetection,
        testTag = "light_motion_detect_switch"
    )
    SettingsToggleRow(
        index = step++,
        icon = Icons.Rounded.Movie,
        title = "Cinematic Mode AI (Action Impact + Sad Deep Bass)",
        subtitle = "Enhances movie action impact lighting & deep BassBoost for emotional scenes",
        checked = settings.cinematicModeEnabled,
        onFocused = { onSpeakFocus("Cinematic Mode AI") },
        onCheckedChange = onToggleCinematicMode,
        testTag = "light_cinematic_switch"
    )
    SettingsToggleRow(
        index = step++,
        icon = Icons.Rounded.MusicNote,
        title = "Music Mode AI (Romance Slow-Motion + BT Bass)",
        subtitle = "Smooth slow-motion lighting & boosted Bluetooth speaker bass + contrast",
        checked = settings.musicModeEnabled,
        onFocused = { onSpeakFocus("Music Mode AI") },
        onCheckedChange = onToggleMusicMode,
        testTag = "light_music_switch"
    )
    SettingsNavRow(
        index = step++,
        icon = Icons.Rounded.ColorLens,
        title = "Edge Signal Mode: ${settings.edgeSignalMode.label}",
        subtitle = "${settings.edgeSignalMode.subtitle} (Tap to cycle Music RGB / Police Red-Blue / Romance / Cinema / Sad Bass)",
        onFocused = { onSpeakFocus("Edge signal mode") },
        onClick = {
            val all = EdgeSignalMode.entries
            val next = all[(all.indexOf(settings.edgeSignalMode) + 1) % all.size]
            onSelectEdgeSignalMode(next)
        },
        testTag = "light_signal_mode_row"
    )
    SettingsNavRow(
        index = step++,
        icon = Icons.Rounded.LightMode,
        title = "Edge Lighting Style: ${settings.edgeLightingStyle.label}",
        subtitle = "Cycle Party 1cm Breathing / Dynamic Focus / Prism Loop / Audio Pulse / Rainbow",
        onFocused = { onSpeakFocus("Edge lighting style") },
        onClick = {
            val all = EdgeLightingStyle.entries
            val next = all[(all.indexOf(settings.edgeLightingStyle) + 1) % all.size]
            onUpdateEdgeLighting(true, next)
        },
        testTag = "light_edge_style_row"
    )
    SettingsToggleRow(
        index = step++,
        icon = Icons.Rounded.Layers,
        title = "Cross-App Overlay Edge Glow",
        subtitle = if (overlayPermissionGranted) "Active over SmartTube & external apps when Party/Signal is ON" else "Requires Display Over Other Apps permission",
        checked = settings.crossAppEdgeOverlayEnabled,
        onFocused = { onSpeakFocus("Cross app overlay edge glow") },
        onCheckedChange = onToggleCrossAppOverlay,
        testTag = "light_cross_app_switch"
    )
}

@Composable
private fun RainbowColorPickerCard(
    hueDegrees: Float,
    contrastBoost: Float,
    onHueChange: (Float) -> Unit,
    onContrastBoostChange: (Float) -> Unit
) {
    val currentRainbowColor = Color.hsv(hueDegrees.coerceIn(0f, 360f), 0.90f, 1f)
    val presetSwatches = listOf(
        0f to "Red", 30f to "Orange", 60f to "Gold", 130f to "Green",
        195f to "Cyan", 235f to "Blue", 280f to "Purple", 325f to "Pink"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF161616),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_rainbow_picker_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.ColorLens, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Rainbow Color Picker (${hueDegrees.roundToInt()}°)",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(currentRainbowColor)
                        .border(1.5.dp, Color.White, CircleShape)
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.hsv(0f, 0.95f, 1f),
                            Color.hsv(60f, 0.95f, 1f),
                            Color.hsv(120f, 0.95f, 1f),
                            Color.hsv(180f, 0.95f, 1f),
                            Color.hsv(240f, 0.95f, 1f),
                            Color.hsv(300f, 0.95f, 1f),
                            Color.hsv(360f, 0.95f, 1f)
                        )
                    )
                )
            }

            Slider(
                value = hueDegrees.coerceIn(0f, 360f),
                onValueChange = onHueChange,
                valueRange = 0f..360f,
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presetSwatches.forEach { (swatchHue, name) ->
                    val swatchColor = Color.hsv(swatchHue, 0.92f, 1f)
                    val isSelected = kotlin.math.abs(hueDegrees - swatchHue) < 16f
                    val interaction = remember { MutableInteractionSource() }
                    val focused by interaction.collectIsFocusedAsState()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(swatchColor)
                            .border(
                                width = if (focused || isSelected) 2.5.dp else 1.dp,
                                color = if (focused || isSelected) Color.White else Color(0x40FFFFFF),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .focusable(interactionSource = interaction)
                            .clickable(interactionSource = interaction, indication = null) {
                                onHueChange(swatchHue)
                            }
                            .testTag("rainbow_swatch_${name.lowercase()}")
                    )
                }
            }

            Text(
                text = "Display Contrast Level: ${(contrastBoost * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White
            )
            Slider(
                value = contrastBoost.coerceIn(0.8f, 1.6f),
                onValueChange = onContrastBoostChange,
                valueRange = 0.8f..1.6f,
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White)
            )
        }
    }
}

@Composable
private fun CleanModuleCardsPanel(
    settings: LauncherSettingsState,
    onSpeakFocus: (String) -> Unit,
    onUpdateModuleVisibility: (
        Boolean?, Boolean?, Boolean?, Boolean?, Boolean?, Boolean?, Boolean?, Boolean?
    ) -> Unit
) {
    SettingsToggleRow(
        index = 0,
        icon = Icons.Rounded.Schedule,
        title = "Greeting, Clock & Date HUD",
        subtitle = "Top-left time and date display",
        checked = settings.showClockHudCard,
        onFocused = { onSpeakFocus("Clock HUD card") },
        onCheckedChange = { onUpdateModuleVisibility(it, null, null, null, null, null, null, null) },
        testTag = "module_clock_switch"
    )
    SettingsToggleRow(
        index = 1,
        icon = Icons.Rounded.WbSunny,
        title = "Climate Weather Widget (Beside Clock)",
        subtitle = "Compact live temperature and weather condition pill",
        checked = settings.showClimateWidget,
        onFocused = { onSpeakFocus("Climate widget") },
        onCheckedChange = { onUpdateModuleVisibility(null, null, null, null, it, null, null, null) },
        testTag = "module_climate_switch"
    )
    SettingsToggleRow(
        index = 2,
        icon = Icons.Rounded.AutoAwesome,
        title = "Google Gemini Multitasking Widget",
        subtitle = "Quick 3-language Gemini floating window pill on Home",
        checked = settings.showGeminiWidget,
        onFocused = { onSpeakFocus("Google Gemini widget") },
        onCheckedChange = { onUpdateModuleVisibility(null, null, null, null, null, it, null, null) },
        testTag = "module_gemini_switch"
    )
    SettingsToggleRow(
        index = 3,
        icon = Icons.Rounded.Speed,
        title = "Speedometer Pill Near Wi-Fi",
        subtitle = "Compact internet speed gauge next to Wi-Fi",
        checked = settings.showSpeedTestHud,
        onFocused = { onSpeakFocus("Speedtest pill") },
        onCheckedChange = { onUpdateModuleVisibility(null, null, it, null, null, null, null, null) },
        testTag = "module_speedtest_switch"
    )
    SettingsToggleRow(
        index = 4,
        icon = Icons.Rounded.Nightlife,
        title = "Party Mode Quick Switch on Home",
        subtitle = "One-click Party Mode ON/OFF switch pill below top bar",
        checked = settings.showPartyModeSwitchHud,
        onFocused = { onSpeakFocus("Party mode quick switch") },
        onCheckedChange = { onUpdateModuleVisibility(null, null, null, null, null, null, it, null) },
        testTag = "module_party_switch"
    )
    SettingsToggleRow(
        index = 5,
        icon = Icons.Rounded.Bluetooth,
        title = "Cinematic / Music AI & Bluetooth Switches",
        subtitle = "Quick switches for Cinematic Mode, Music AI, and Bluetooth Speaker status",
        checked = settings.showCinematicMusicSwitches,
        onFocused = { onSpeakFocus("Cinematic and Music switches") },
        onCheckedChange = { onUpdateModuleVisibility(null, null, null, null, null, null, null, it) },
        testTag = "module_cinema_music_switch"
    )
}

@Composable
private fun CleanEditDockPanel(
    allTvApps: List<LauncherAppItem>,
    hiddenIds: Set<String>,
    onSpeakFocus: (String) -> Unit,
    onToggleDockAppVisible: (String, Boolean) -> Unit
) {
    Text(
        text = "Choose which Android TV apps appear on your Home dock (mobile apps stay in Search).",
        style = MaterialTheme.typography.bodyMedium,
        color = Color(0xFFB8B8B8)
    )
    allTvApps.forEachIndexed { idx, app ->
        val visible = app.id !in hiddenIds
        SettingsToggleRow(
            index = idx,
            icon = Icons.Rounded.Apps,
            title = app.label,
            subtitle = if (visible) "Visible on TV Dock" else "Hidden from TV Dock",
            checked = visible,
            onFocused = { onSpeakFocus("${app.label} ${if (visible) "visible" else "hidden"}") },
            onCheckedChange = { onToggleDockAppVisible(app.id, it) },
            testTag = "edit_dock_${app.id}"
        )
    }
}

@Composable
private fun CleanReorderAppsPanel(
    visibleTvApps: List<LauncherAppItem>,
    onSpeakFocus: (String) -> Unit,
    onMoveDockApp: (String, Int) -> Unit,
    onResetDockOrder: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Click an app to move it higher in your TV dock order.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFB8B8B8)
        )
        Button(
            onClick = onResetDockOrder,
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("reorder_reset_button")
        ) {
            Text("Reset Order", style = MaterialTheme.typography.labelLarge)
        }
    }

    visibleTvApps.forEachIndexed { idx, app ->
        TvFocusableRowCard(
            onClick = { onMoveDockApp(app.id, if (idx > 0) -1 else 1) },
            modifier = Modifier
                .onFocusChanged { if (it.isFocused) onSpeakFocus("Position ${idx + 1}: ${app.label}") }
                .testTag("reorder_row_${app.id}")
        ) {
            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "${idx + 1}.",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = app.label,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (idx > 0) "Move Up" else "Move Down",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFD0D0D0)
            )
        }
    }
}

@Composable
private fun SettingsNavRow(
    index: Int,
    icon: ImageVector,
    title: String,
    subtitle: String,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    testTag: String
) {
    StaggeredDownwardItem(index = index.coerceAtMost(8), visible = true) {
        TvFocusableRowCard(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { if (it.isFocused) onFocused() }
                .testTag(testTag)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = Color(0xFFB8B8B8))
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    index: Int,
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onFocused: () -> Unit,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    StaggeredDownwardItem(index = index.coerceAtMost(8), visible = true) {
        TvFocusableRowCard(
            onClick = { onCheckedChange(!checked) },
            selected = checked,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { if (it.isFocused) onFocused() }
                .testTag(testTag)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = Color(0xFFB8B8B8))
            }
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.Black,
                    checkedTrackColor = Color.White,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = Color(0xFF333333)
                )
            )
        }
    }
}
