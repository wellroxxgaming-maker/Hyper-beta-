package com.example

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.data.CleanYourTvWallpapers
import com.example.data.ColorContrastMode
import com.example.data.OverlayScreen
import com.example.data.PerformanceMode
import com.example.data.SettingsSectionTab
import com.example.data.UserProfileMode
import com.example.ui.components.AppDestructionAnimationOverlay
import com.example.ui.components.DynamicBackgroundLayer
import com.example.ui.components.EdgeLightingOverlay
import com.example.ui.home.HomeScreen
import com.example.ui.overlays.AiStudioOverlay
import com.example.ui.overlays.AppHubOverlay
import com.example.ui.overlays.BetaPasswordOverlay
import com.example.ui.overlays.ButtonMapperOverlay
import com.example.ui.overlays.DebloaterOverlay
import com.example.ui.overlays.FileBrowserOverlay
import com.example.ui.overlays.GeminiFloatingWindowOverlay
import com.example.ui.overlays.GuidanceVideoOverlay
import com.example.ui.overlays.MobileControlOverlay
import com.example.ui.overlays.NumberShortcutsOverlay
import com.example.ui.overlays.OnboardingOverlay
import com.example.ui.overlays.ScreenSaverOverlay
import com.example.ui.overlays.SearchOverlay
import com.example.ui.overlays.SideSettingsMenu
import com.example.ui.overlays.SmartTubeCinemaOverlay
import com.example.ui.overlays.SpeedTestOverlay
import com.example.ui.overlays.TvCleanerOverlay
import com.example.ui.overlays.VideoPlayerOverlay
import com.example.ui.overlays.VoiceAssistantOverlay
import com.example.ui.overlays.WallpaperPickerOverlay
import com.example.ui.theme.IHomeAppleTheme
import com.example.viewmodel.LauncherViewModel

class MainActivity : ComponentActivity() {

    private val launcherViewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Preserve Firebase App Check initialization first for full-time Google Gemini
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            IHomeAppleTvLauncherRoot(viewModel = launcherViewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        launcherViewModel.markUserActivity()
        val overlay = launcherViewModel.activeOverlay.value
        if (overlay !is OverlayScreen.BetaLock &&
            overlay !is OverlayScreen.GuidanceVideo &&
            overlay !is OverlayScreen.Onboarding
        ) {
            launcherViewModel.closeOverlay()
        }
    }

    override fun onResume() {
        super.onResume()
        launcherViewModel.setLauncherForeground(true)
        launcherViewModel.refreshInstalledApps()
    }

    override fun onPause() {
        super.onPause()
        launcherViewModel.setLauncherForeground(false)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (launcherViewModel.handleRemoteKeyEvent(event)) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }
}

@Composable
private fun IHomeAppleTvLauncherRoot(viewModel: LauncherViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val clockHud by viewModel.clockHud.collectAsStateWithLifecycle()
    val climateWeather by viewModel.climateWeather.collectAsStateWithLifecycle()
    val bluetoothStatus by viewModel.bluetoothStatus.collectAsStateWithLifecycle()
    val channelAlert by viewModel.channelVideoAlert.collectAsStateWithLifecycle()
    val channelMonitorStatus by viewModel.channelMonitorStatus.collectAsStateWithLifecycle()
    val allTvApps by viewModel.allTvApps.collectAsStateWithLifecycle()
    val tvApps by viewModel.tvApps.collectAsStateWithLifecycle()
    val mobileApps by viewModel.mobileApps.collectAsStateWithLifecycle()
    val externalIntegrations by viewModel.externalIntegrations.collectAsStateWithLifecycle()
    val focusedApp by viewModel.focusedApp.collectAsStateWithLifecycle()
    val activeOverlay by viewModel.activeOverlay.collectAsStateWithLifecycle()
    val betaAuthError by viewModel.betaAuthError.collectAsStateWithLifecycle()
    val speedTestState by viewModel.speedTestState.collectAsStateWithLifecycle()
    val networkStatus by viewModel.networkStatus.collectAsStateWithLifecycle()
    val memoryInfo by viewModel.memoryInfo.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val aiWidgetState by viewModel.aiWidgetState.collectAsStateWithLifecycle()
    val aiWallpaperState by viewModel.aiWallpaperState.collectAsStateWithLifecycle()
    val cleanerState by viewModel.cleanerState.collectAsStateWithLifecycle()
    val storagePerfReport by viewModel.storagePerfReport.collectAsStateWithLifecycle()
    val shizukuStatus by viewModel.shizukuStatus.collectAsStateWithLifecycle()
    val debloatCandidates by viewModel.debloatCandidates.collectAsStateWithLifecycle()
    val debloatScanning by viewModel.debloatScanning.collectAsStateWithLifecycle()
    val debloatAiPackage by viewModel.debloatAiPackage.collectAsStateWithLifecycle()
    val debloatAiText by viewModel.debloatAiText.collectAsStateWithLifecycle()
    val debloatAiLoading by viewModel.debloatAiLoading.collectAsStateWithLifecycle()
    val geminiWindowLoading by viewModel.geminiWindowLoading.collectAsStateWithLifecycle()
    val geminiWindowReply by viewModel.geminiWindowReply.collectAsStateWithLifecycle()
    val destroyingApp by viewModel.destroyingApp.collectAsStateWithLifecycle()
    val lastCapturedKey by viewModel.lastCapturedKeyEvent.collectAsStateWithLifecycle()
    val isLauncherForeground by viewModel.isLauncherForeground.collectAsStateWithLifecycle()
    val overlayPermissionGranted by viewModel.overlayPermissionGranted.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val audioBeatLevel by viewModel.audioBeatLevel.collectAsStateWithLifecycle()
    val companionBridge by viewModel.companionBridgeState.collectAsStateWithLifecycle()
    val cinemaImmersionState by viewModel.cinemaImmersionState.collectAsStateWithLifecycle()
    val numberBufferHud by viewModel.numberBufferHud.collectAsStateWithLifecycle()

    // FIXED Safe Mode <-> Performance Mode Switch:
    // PERFORMANCE_MODE unconditionally overrides hardware isLowRamDevice detection!
    val lowRamSafe = when (settings.performanceMode) {
        PerformanceMode.PERFORMANCE_MODE -> false
        PerformanceMode.SAFE_MODE -> true
        PerformanceMode.AUTO -> memoryInfo.isLowRamDevice
    }

    val effectiveContrastMode = when {
        settings.userProfile == UserProfileMode.BLIND_ASSIST -> ColorContrastMode.BLIND_BW
        settings.blackAndWhiteThemeEnabled -> ColorContrastMode.BLIND_BW
        else -> settings.colorContrastMode
    }

    val focusedAccentColor = when {
        !settings.autoColorAdjustEnabled -> Color.hsv(settings.rainbowHueDegrees.coerceIn(0f, 360f), 0.90f, 1f)
        effectiveContrastMode == ColorContrastMode.BLIND_BW -> Color.White
        focusedApp != null -> Color(focusedApp!!.accentColor)
        else -> Color.White
    }

    val hasVisualWallpaper = settings.selectedWallpaperId != CleanYourTvWallpapers.ID_REMOVED

    IHomeAppleTheme(
        contrastMode = effectiveContrastMode,
        accentColor = focusedAccentColor
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // 1. Dynamic CleanYourTV & 4K Live Video Wallpaper Layer
            DynamicBackgroundLayer(
                selectedWallpaperId = settings.selectedWallpaperId,
                customWallpaperPath = settings.customWallpaperPath,
                liveVideoWallpaperUri = settings.liveVideoWallpaperUri,
                liveWallpaperSoundEnabled = settings.liveWallpaperSoundEnabled,
                liveWallpaperVolume = settings.liveWallpaperVolume,
                isLauncherForeground = isLauncherForeground && activeOverlay !is OverlayScreen.ScreenSaver,
                focusedAccentColor = focusedAccentColor,
                dynamicFocusShiftEnabled = settings.dynamicFocusShiftEnabled,
                lowRamSafe = lowRamSafe
            )

            // 2. Full-Bleed Real Audio-Reactive Party & Scene Edge Lighting
            EdgeLightingOverlay(
                partyModeEnabled = settings.partyModeEnabled,
                hasVisualWallpaper = hasVisualWallpaper,
                signalMode = settings.edgeSignalMode,
                style = settings.edgeLightingStyle,
                focusedAccentColor = focusedAccentColor,
                customRainbowHue = settings.rainbowHueDegrees,
                lowRamSafe = lowRamSafe,
                beatLevel = audioBeatLevel
            )

            // 3. CleanYourTV Minimalist Apple TV Home Screen (D-pad Focus Safe)
            HomeScreen(
                clockHud = clockHud,
                climateWeather = climateWeather,
                bluetoothStatus = bluetoothStatus,
                channelAlert = channelAlert,
                networkStatus = networkStatus,
                speedTestState = speedTestState,
                settings = settings,
                isSettingsOpen = activeOverlay is OverlayScreen.SideSettings,
                focusEnabled = activeOverlay is OverlayScreen.None,
                lowRamSafe = lowRamSafe,
                numberBufferHud = numberBufferHud,
                tvApps = tvApps,
                focusedApp = focusedApp,
                bannerProvider = { pkg -> viewModel.appsRepository.getAppBannerBitmap(pkg) },
                iconProvider = { pkg -> viewModel.appsRepository.getAppIconBitmap(pkg) },
                onAppFocused = viewModel::onAppFocused,
                onAppClicked = viewModel::onTileActivated,
                onSpeakFocus = viewModel::speakIfBlindAssist,
                onOpenGeminiWindow = { viewModel.openOverlay(OverlayScreen.GeminiFloatingWindow) },
                onOpenAiStudio = { viewModel.openOverlay(OverlayScreen.AiStudio) },
                onOpenSpeedTest = { viewModel.openOverlay(OverlayScreen.SpeedTest) },
                onOpenWifi = viewModel::openSystemWifiSettings,
                onOpenSettings = { viewModel.openOverlay(OverlayScreen.SideSettings(SettingsSectionTab.DROPDOWN)) },
                onOpenSearch = { viewModel.openOverlay(OverlayScreen.Search) },
                onTogglePartyMode = viewModel::togglePartyMode,
                onToggleCinematicMode = viewModel::toggleCinematicMode,
                onToggleMusicMode = viewModel::toggleMusicMode,
                onOpenMobileControl = { viewModel.openOverlay(OverlayScreen.MobileControl) },
                onOpenChannelAlert = viewModel::openChannelVideoAlert,
                onDismissChannelAlert = viewModel::dismissChannelVideoAlert,
                onDismissAiWidget = { viewModel.pinAiWidget(null) }
            )

            // 4. App Launch Destruction / Dissolve Animation Overlay
            AppDestructionAnimationOverlay(
                app = destroyingApp,
                animationType = settings.destructionAnimation
            )

            // 5. Full Overlay Router
            when (val screen = activeOverlay) {
                OverlayScreen.None -> Unit

                is OverlayScreen.SideSettings -> SideSettingsMenu(
                    initialSection = screen.initialSection,
                    settings = settings,
                    channelMonitorStatus = channelMonitorStatus,
                    allTvApps = allTvApps,
                    visibleTvApps = tvApps,
                    memoryInfo = memoryInfo,
                    overlayPermissionGranted = overlayPermissionGranted,
                    onClose = viewModel::closeOverlay,
                    onNavigate = viewModel::openOverlay,
                    onSpeakFocus = viewModel::speakIfBlindAssist,
                    onSetDockColumns = viewModel::setDockColumns,
                    onSetDockOpacity = viewModel::setDockOpacityPercent,
                    onSetClockFormat = viewModel::setClockFormatMode,
                    onCycleUserProfile = viewModel::selectUserProfile,
                    onSelectVoiceLocale = viewModel::setVoiceLocale,
                    onToggleBlindVoiceReadout = viewModel::toggleBlindVoiceReadout,
                    onOpenAccessibilityVoiceSettings = viewModel::openAccessibilitySettingsForVoice,
                    onToggleBlackAndWhiteTheme = viewModel::toggleBlackAndWhiteTheme,
                    onCycleContrastMode = viewModel::setColorContrastMode,
                    onChangeContrastBoost = viewModel::setContrastBoost,
                    onToggleAutoColorAdjust = viewModel::toggleAutoColorAdjust,
                    onChangeRainbowHue = viewModel::setRainbowHueDegrees,
                    onToggleDynamicFocus = viewModel::toggleDynamicFocusShift,
                    onToggleIconColorLoop = viewModel::toggleCustomIconColorLoop,
                    onTogglePartyMode = viewModel::togglePartyMode,
                    onToggleMotionDetection = viewModel::toggleMotionDetection,
                    onToggleCinematicMode = viewModel::toggleCinematicMode,
                    onToggleMusicMode = viewModel::toggleMusicMode,
                    onSelectEdgeSignalMode = viewModel::setEdgeSignalMode,
                    onUpdateEdgeLighting = viewModel::updateEdgeLighting,
                    onToggleCrossAppOverlay = viewModel::toggleCrossAppEdgeOverlay,
                    onSelectDestructionAnimation = viewModel::setDestructionAnimation,
                    onToggleLiveWallpaperSound = viewModel::toggleLiveWallpaperSound,
                    onChangeLiveWallpaperVolume = viewModel::setLiveWallpaperVolume,
                    onToggleBetaLockOnBoot = viewModel::toggleBetaLockOnBoot,
                    onLockLauncherNow = viewModel::lockLauncherNow,
                    onChangeBetaPassword = {
                        viewModel.openOverlay(OverlayScreen.BetaLock(isChangePasswordFlow = true))
                    },
                    onUpdateModuleVisibility = viewModel::updateModuleVisibility,
                    onToggleDockAppVisible = viewModel::toggleDockAppVisible,
                    onMoveDockApp = viewModel::moveDockApp,
                    onResetDockOrder = viewModel::resetDockOrder,
                    onSetPerformanceMode = viewModel::setPerformanceMode,
                    onSelectScreenSaverStyle = viewModel::setScreenSaverStyle,
                    onPreviewScreenSaver = viewModel::startScreenSaverNow,
                    onToggleIconFlowing = viewModel::toggleIconFlowingEffect,
                    onOpenCreatorChannel = viewModel::openCreatorChannel,
                    onOpenSystemSettings = viewModel::openAndroidSystemSettings
                )

                is OverlayScreen.BetaLock -> BetaPasswordOverlay(
                    hasPasswordConfigured = settings.betaPasswordHash.isNotBlank(),
                    isChangePasswordFlow = screen.isChangePasswordFlow,
                    errorMessage = betaAuthError,
                    onSetOwnerPassword = viewModel::setOwnerBetaPassword,
                    onSubmitUnlockPassword = viewModel::submitBetaUnlockPassword,
                    onCancelChangeFlow = viewModel::closeOverlay
                )

                OverlayScreen.GuidanceVideo -> GuidanceVideoOverlay(
                    isOnline = networkStatus.isConnected,
                    onOpenExternalVideo = viewModel::openGuidanceVideoExternally,
                    onOpenCreatorChannel = viewModel::openCreatorChannel,
                    onSpeakSlide = viewModel::speakGuidanceAlways,
                    onFinish = viewModel::finishOnboardingOrGuidance
                )

                is OverlayScreen.SmartTubePlayer -> GuidanceVideoOverlay(
                    isOnline = networkStatus.isConnected,
                    videoId = screen.videoId,
                    playerTitle = screen.title,
                    onOpenExternalVideo = viewModel::openGuidanceVideoExternally,
                    onOpenCreatorChannel = viewModel::openCreatorChannel,
                    onSpeakSlide = viewModel::speakGuidanceAlways,
                    onFinish = viewModel::closeOverlay
                )

                is OverlayScreen.SmartTubeCinema -> SmartTubeCinemaOverlay(
                    initialQuery = screen.initialQuery,
                    initialVideoId = screen.initialVideoId,
                    settings = settings,
                    cinemaState = cinemaImmersionState,
                    onAnalyzeMediaWithGemini = { title -> viewModel.analyzeCinemaMediaWithGemini(title) },
                    onSelectCinemaScene = viewModel::selectCinemaScene,
                    onUpdateCinemaAudio = viewModel::updateCinemaAudioSettings,
                    onSetSlowMotionRate = viewModel::setCinemaSlowMotionRate,
                    onOpenButtonMapper = { viewModel.openOverlay(OverlayScreen.ButtonMapper) },
                    onClose = viewModel::closeOverlay
                )

                OverlayScreen.Onboarding -> OnboardingOverlay(
                    selectedProfile = settings.userProfile,
                    selectedLocale = settings.voiceLocale,
                    colorLoopEnabled = settings.customIconColorLoopEnabled,
                    guidanceAlreadyShown = settings.guidanceVideoShownOnce,
                    onSelectLocale = viewModel::setVoiceLocale,
                    onSelectProfile = viewModel::selectUserProfile,
                    onSpeakPrompt = viewModel::speakGuidanceAlways,
                    onStartVoicePick = { viewModel.openOverlay(OverlayScreen.VoiceAssistant) },
                    onLetsGoWatchGuidance = viewModel::onLetsGoFromOnboarding,
                    onSkipToLauncher = viewModel::finishOnboardingOrGuidance,
                    onOpenCreatorChannel = viewModel::openCreatorChannel
                )

                OverlayScreen.ScreenSaver -> ScreenSaverOverlay(
                    style = settings.screenSaverStyle,
                    clockHud = clockHud,
                    climateWeather = climateWeather,
                    onWake = viewModel::wakeScreenSaver
                )

                OverlayScreen.NumberShortcuts -> NumberShortcutsOverlay(
                    shortcuts = settings.numberShortcuts,
                    installedApps = allTvApps + mobileApps,
                    onUpdateShortcut = viewModel::updateNumberShortcut,
                    onTestShortcut = viewModel::executeNumberShortcut,
                    onResetDefaults = viewModel::resetNumberShortcuts,
                    onClose = viewModel::closeOverlay
                )

                OverlayScreen.Search -> SearchOverlay(
                    tvApps = tvApps,
                    mobileApps = mobileApps,
                    iconProvider = { pkg -> viewModel.appsRepository.getAppIconBitmap(pkg) },
                    onAppSelected = { app ->
                        viewModel.closeOverlay()
                        viewModel.onTileActivated(app)
                    },
                    onOpenVoice = { viewModel.openOverlay(OverlayScreen.VoiceAssistant) },
                    onClose = viewModel::closeOverlay
                )

                OverlayScreen.SpeedTest -> SpeedTestOverlay(
                    speedState = speedTestState,
                    networkStatus = networkStatus,
                    onRunTest = viewModel::runInternetSpeedTest,
                    onOpenWifiSettings = viewModel::openSystemWifiSettings,
                    onClose = viewModel::closeOverlay
                )

                OverlayScreen.AiStudio -> AiStudioOverlay(
                    widgetState = aiWidgetState,
                    wallpaperState = aiWallpaperState,
                    pinnedWidget = settings.pinnedAiWidget,
                    isLowRamSafe = lowRamSafe,
                    isOnline = networkStatus.isConnected,
                    onGenerateWidget = viewModel::generateAiWidget,
                    onPinWidget = viewModel::pinAiWidget,
                    onGenerateWallpaper = viewModel::generateAiWallpaper,
                    onClose = viewModel::closeOverlay
                )

                OverlayScreen.VoiceAssistant -> VoiceAssistantOverlay(
                    voiceState = voiceState,
                    selectedLocale = settings.voiceLocale,
                    onSelectLocale = viewModel::setVoiceLocale,
                    onStartListening = { viewModel.voiceManager.startListening(settings.voiceLocale) },
                    onStopListening = { viewModel.voiceManager.stopListening() },
                    onSubmitTextCommand = viewModel::handleVoiceCommand,
                    onClose = viewModel::closeOverlay
                )

                OverlayScreen.ButtonMapper -> ButtonMapperOverlay(
                    mappings = settings.buttonMappings,
                    launchOnBootLabel = settings.launchOnBootLabel,
                    launchOnBootPackage = settings.launchOnBootPackage,
                    installedApps = allTvApps + mobileApps,
                    lastCapturedKey = lastCapturedKey,
                    onUpdateMapping = viewModel::updateButtonMapping,
                    onDeleteMapping = viewModel::deleteButtonMapping,
                    onSetLaunchOnBoot = viewModel::setLaunchOnBootApp,
                    onOpenSmartTubeCinema = { viewModel.openOverlay(OverlayScreen.SmartTubeCinema()) },
                    onResetDefaults = viewModel::resetButtonMappings,
                    onClose = viewModel::closeOverlay
                )

                is OverlayScreen.VideoPlayer -> VideoPlayerOverlay(
                    initialUriString = screen.uriString,
                    initialTitle = screen.title,
                    onClose = viewModel::closeOverlay
                )

                OverlayScreen.FileBrowser -> FileBrowserOverlay(
                    metricsRepository = viewModel.systemMetricsRepository,
                    onPlayVideo = { uri, title ->
                        viewModel.openOverlay(OverlayScreen.VideoPlayer(uriString = uri, title = title))
                    },
                    onApplyImageWallpaper = { path ->
                        viewModel.selectWallpaper("custom_ai", customPath = path)
                        viewModel.closeOverlay()
                    },
                    onStatusMessage = viewModel::showBanner,
                    onClose = viewModel::closeOverlay
                )

                OverlayScreen.TvCleaner -> TvCleanerOverlay(
                    memoryInfo = memoryInfo,
                    cleanerState = cleanerState,
                    performanceReport = storagePerfReport,
                    onRescan = viewModel::inspectCache,
                    onRunClean = viewModel::runTvClean,
                    onClose = viewModel::closeOverlay
                )

                OverlayScreen.AppHub -> AppHubOverlay(
                    integrations = externalIntegrations,
                    onActionClicked = viewModel::launchOrGuideExternalApp,
                    onOpenCreatorChannel = viewModel::openCreatorChannel,
                    onRefreshDetection = viewModel::refreshInstalledApps,
                    onClose = viewModel::closeOverlay
                )

                OverlayScreen.WallpaperPicker -> WallpaperPickerOverlay(
                    selectedWallpaperId = settings.selectedWallpaperId,
                    liveSoundEnabled = settings.liveWallpaperSoundEnabled,
                    liveVolume = settings.liveWallpaperVolume,
                    onSelectWallpaper = { id -> viewModel.selectWallpaper(id) },
                    onRemoveWallpaper = viewModel::removeWallpaper,
                    onApplyDefaultWallpaper = viewModel::applyDefaultWallpaper,
                    onSelectLiveVideoWallpaper = { uri ->
                        viewModel.selectWallpaper("custom_live_video", liveVideoUri = uri)
                    },
                    onToggleLiveSound = viewModel::toggleLiveWallpaperSound,
                    onChangeLiveVolume = viewModel::setLiveWallpaperVolume,
                    onOpenAiWallpaperStudio = { viewModel.openOverlay(OverlayScreen.AiStudio) },
                    onClose = viewModel::closeOverlay
                )

                OverlayScreen.Debloater -> DebloaterOverlay(
                    shizukuStatus = shizukuStatus,
                    candidates = debloatCandidates,
                    isScanning = debloatScanning,
                    aiGuidePackage = debloatAiPackage,
                    aiGuideText = debloatAiText,
                    isAiLoading = debloatAiLoading,
                    onRefreshScan = viewModel::refreshDebloaterScan,
                    onOpenShizuku = viewModel::openShizukuApp,
                    onOpenWirelessDebug = viewModel::openWirelessDebugGrant,
                    onAskAiGuide = viewModel::askAiDebloatGuide,
                    onRemoveApp = viewModel::removeDebloatCandidate,
                    onClose = viewModel::closeOverlay
                )

                OverlayScreen.MobileControl, OverlayScreen.PhoneCompanionMode -> MobileControlOverlay(
                    bluetoothStatus = bluetoothStatus,
                    networkStatus = networkStatus,
                    companionBridge = companionBridge,
                    bluetoothAlwaysOn = settings.bluetoothSpeakerAlwaysOn,
                    onToggleBluetoothAlwaysOn = viewModel::toggleBluetoothAlwaysOn,
                    onOpenBluetoothSettings = viewModel::openBluetoothPairingSettings,
                    onOpenWifiSettings = viewModel::openSystemWifiSettings,
                    onClose = viewModel::closeOverlay
                )

                OverlayScreen.GeminiFloatingWindow -> GeminiFloatingWindowOverlay(
                    currentLocale = settings.voiceLocale,
                    isLoading = geminiWindowLoading,
                    lastResponse = geminiWindowReply,
                    onSelectLocale = viewModel::setVoiceLocale,
                    onAskGemini = viewModel::askGeminiFloatingWindow,
                    onStartVoiceAsk = { viewModel.openOverlay(OverlayScreen.VoiceAssistant) },
                    onClose = viewModel::closeOverlay
                )
            }

            // 6. Clean B&W Floating Status Toast Banner
            AnimatedVisibility(
                visible = statusBanner != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, Color.Black),
                    shadowElevation = 10.dp,
                    modifier = Modifier.testTag("launcher_status_banner")
                ) {
                    Text(
                        text = statusBanner.orEmpty(),
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}
