package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiStudioRepository
import com.example.data.AiWidgetCard
import com.example.data.AmbientSoundProfile
import com.example.data.AppDestructionAnimation
import com.example.data.AudioBassSceneEngine
import com.example.data.AudioBeatVisualizerEngine
import com.example.data.BetaPasswordHelper
import com.example.data.BluetoothAudioManager
import com.example.data.BluetoothSpeakerStatus
import com.example.data.BuiltInTileAction
import com.example.data.ButtonMappingEntry
import com.example.data.ChannelVideoAlert
import com.example.data.CinemaImmersionState
import com.example.data.CinemaSceneType
import com.example.data.CleanReport
import com.example.data.CleanYourTvWallpapers
import com.example.data.ClearStoragePerformanceEngine
import com.example.data.ClimateWeatherRepository
import com.example.data.ClimateWeatherState
import com.example.data.ColorContrastMode
import com.example.data.CompanionBridgeState
import com.example.data.CreatorLinks
import com.example.data.DebloatAppCandidate
import com.example.data.DeviceMemoryInfo
import com.example.data.EdgeLightingStyle
import com.example.data.EdgeSignalMode
import com.example.data.ExternalIntegrationStatus
import com.example.data.IncomingCompanionCommand
import com.example.data.InstalledAppsRepository
import com.example.data.LauncherAppItem
import com.example.data.LauncherSettingsState
import com.example.data.LiveWallpaperAudioEngine
import com.example.data.MappedActionType
import com.example.data.NetworkSpeedTester
import com.example.data.NetworkStatus
import com.example.data.NumberShortcutAction
import com.example.data.NumberShortcutDefaults
import com.example.data.NumberShortcutEntry
import com.example.data.OverlayScreen
import com.example.data.PerformanceMode
import com.example.data.PreferencesRepository
import com.example.data.ProtectedRemoteKeys
import com.example.data.ScreenSaverStyle
import com.example.data.SettingsSectionTab
import com.example.data.ShizukuDebloatRepository
import com.example.data.ShizukuEnvironmentStatus
import com.example.data.SpeedTestState
import com.example.data.StoragePerformanceReport
import com.example.data.SystemMetricsRepository
import com.example.data.TvCompanionServer
import com.example.data.UserProfileMode
import com.example.data.VideoEncodePreset
import com.example.data.VideoEncoderHelper
import com.example.data.VideoEncoderUiState
import com.example.data.VoiceEngineManager
import com.example.data.VoiceEngineState
import com.example.data.VoiceLocaleOption
import com.example.service.ChannelNotificationBus
import com.example.service.ChannelNotificationService
import com.example.service.EdgeLightingOverlayService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val TAG = "LauncherViewModel"

data class ClockHudState(
    val greeting: String = "GOOD AFTERNOON",
    val timeText: String = "1:01",
    val amPmText: String = "PM",
    val dateText: String = "SUNDAY 6 DECEMBER"
)

sealed interface AiWidgetGenState {
    data object Idle : AiWidgetGenState
    data object Loading : AiWidgetGenState
    data class Success(val widget: AiWidgetCard) : AiWidgetGenState
    data class Error(val message: String) : AiWidgetGenState
}

sealed interface AiWallpaperGenState {
    data object Idle : AiWallpaperGenState
    data object Loading : AiWallpaperGenState
    data class Success(val filePath: String) : AiWallpaperGenState
    data class Error(val message: String) : AiWallpaperGenState
}

data class TvCleanerUiState(
    val isScanning: Boolean = false,
    val isCleaning: Boolean = false,
    val cacheBytes: Long = 0L,
    val lastReport: CleanReport? = null
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    val preferencesRepository = PreferencesRepository(application)
    val appsRepository = InstalledAppsRepository(application)
    val systemMetricsRepository = SystemMetricsRepository(application)
    private val aiStudioRepository = AiStudioRepository(application)
    private val liveWallpaperAudioEngine = LiveWallpaperAudioEngine()
    private val audioBassSceneEngine = AudioBassSceneEngine()
    private val audioBeatVisualizerEngine = AudioBeatVisualizerEngine()
    private val bluetoothAudioManager = BluetoothAudioManager(application)
    private val climateWeatherRepository = ClimateWeatherRepository()
    private val storagePerformanceEngine = ClearStoragePerformanceEngine(application)
    private val shizukuDebloatRepository = ShizukuDebloatRepository(application)
    private val networkSpeedTester = NetworkSpeedTester()
    private val videoEncoderHelper = VideoEncoderHelper(application)
    private val companionServer = TvCompanionServer(application) { cmd ->
        handleIncomingCompanionCommand(cmd)
    }
    private var speedTestJob: Job? = null
    private var videoEncodeJob: Job? = null
    private var numberBufferJob: Job? = null
    private var wasNetworkConnected: Boolean? = null
    private var lastUserInteractionAtMs: Long = System.currentTimeMillis()

    val settings: StateFlow<LauncherSettingsState> = preferencesRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = LauncherSettingsState()
        )

    private val _clockHud = MutableStateFlow(buildClockState())
    val clockHud: StateFlow<ClockHudState> = _clockHud.asStateFlow()

    private val _climateWeather = MutableStateFlow(ClimateWeatherState())
    val climateWeather: StateFlow<ClimateWeatherState> = _climateWeather.asStateFlow()

    private val _bluetoothStatus = MutableStateFlow(bluetoothAudioManager.inspectStatus())
    val bluetoothStatus: StateFlow<BluetoothSpeakerStatus> = _bluetoothStatus.asStateFlow()

    val channelVideoAlert: StateFlow<ChannelVideoAlert?> = ChannelNotificationBus.latestAlert
    val channelMonitorStatus: StateFlow<String> = ChannelNotificationBus.lastCheckedLabel

    private val _allTvApps = MutableStateFlow<List<LauncherAppItem>>(emptyList())
    val allTvApps: StateFlow<List<LauncherAppItem>> = _allTvApps.asStateFlow()

    val tvApps: StateFlow<List<LauncherAppItem>> = combine(_allTvApps, settings) { rawApps, currentSettings ->
        val orderMap = currentSettings.dockOrderIds.withIndex().associate { (i, id) -> id to i }
        rawApps
            .filter { it.id !in currentSettings.hiddenDockAppIds }
            .sortedWith(
                compareBy<LauncherAppItem> { orderMap[it.id] ?: Int.MAX_VALUE }
            )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

    private val _mobileApps = MutableStateFlow<List<LauncherAppItem>>(emptyList())
    val mobileApps: StateFlow<List<LauncherAppItem>> = _mobileApps.asStateFlow()

    private val _externalIntegrations = MutableStateFlow<List<ExternalIntegrationStatus>>(emptyList())
    val externalIntegrations: StateFlow<List<ExternalIntegrationStatus>> = _externalIntegrations.asStateFlow()

    private val _focusedApp = MutableStateFlow<LauncherAppItem?>(null)
    val focusedApp: StateFlow<LauncherAppItem?> = _focusedApp.asStateFlow()

    private val _activeOverlay = MutableStateFlow<OverlayScreen>(OverlayScreen.None)
    val activeOverlay: StateFlow<OverlayScreen> = _activeOverlay.asStateFlow()

    private val _betaAuthError = MutableStateFlow<String?>(null)
    val betaAuthError: StateFlow<String?> = _betaAuthError.asStateFlow()

    private val _speedTestState = MutableStateFlow(SpeedTestState())
    val speedTestState: StateFlow<SpeedTestState> = _speedTestState.asStateFlow()

    private val _networkStatus = MutableStateFlow(systemMetricsRepository.getNetworkStatus())
    val networkStatus: StateFlow<NetworkStatus> = _networkStatus.asStateFlow()

    private val _memoryInfo = MutableStateFlow(systemMetricsRepository.getDeviceMemoryInfo())
    val memoryInfo: StateFlow<DeviceMemoryInfo> = _memoryInfo.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _aiWidgetState = MutableStateFlow<AiWidgetGenState>(AiWidgetGenState.Idle)
    val aiWidgetState: StateFlow<AiWidgetGenState> = _aiWidgetState.asStateFlow()

    private val _aiWallpaperState = MutableStateFlow<AiWallpaperGenState>(AiWallpaperGenState.Idle)
    val aiWallpaperState: StateFlow<AiWallpaperGenState> = _aiWallpaperState.asStateFlow()

    private val _cleanerState = MutableStateFlow(TvCleanerUiState())
    val cleanerState: StateFlow<TvCleanerUiState> = _cleanerState.asStateFlow()

    private val _storagePerfReport = MutableStateFlow<StoragePerformanceReport?>(null)
    val storagePerfReport: StateFlow<StoragePerformanceReport?> = _storagePerfReport.asStateFlow()

    private val _shizukuStatus = MutableStateFlow(shizukuDebloatRepository.inspectShizukuStatus())
    val shizukuStatus: StateFlow<ShizukuEnvironmentStatus> = _shizukuStatus.asStateFlow()

    private val _debloatCandidates = MutableStateFlow<List<DebloatAppCandidate>>(emptyList())
    val debloatCandidates: StateFlow<List<DebloatAppCandidate>> = _debloatCandidates.asStateFlow()

    private val _debloatScanning = MutableStateFlow(false)
    val debloatScanning: StateFlow<Boolean> = _debloatScanning.asStateFlow()

    private val _debloatAiPackage = MutableStateFlow<String?>(null)
    val debloatAiPackage: StateFlow<String?> = _debloatAiPackage.asStateFlow()

    private val _debloatAiText = MutableStateFlow<String?>(null)
    val debloatAiText: StateFlow<String?> = _debloatAiText.asStateFlow()

    private val _debloatAiLoading = MutableStateFlow(false)
    val debloatAiLoading: StateFlow<Boolean> = _debloatAiLoading.asStateFlow()

    private val _geminiWindowLoading = MutableStateFlow(false)
    val geminiWindowLoading: StateFlow<Boolean> = _geminiWindowLoading.asStateFlow()

    private val _geminiWindowReply = MutableStateFlow("")
    val geminiWindowReply: StateFlow<String> = _geminiWindowReply.asStateFlow()

    private val _destroyingApp = MutableStateFlow<LauncherAppItem?>(null)
    val destroyingApp: StateFlow<LauncherAppItem?> = _destroyingApp.asStateFlow()

    private val _videoEncoderState = MutableStateFlow(VideoEncoderUiState())
    val videoEncoderState: StateFlow<VideoEncoderUiState> = _videoEncoderState.asStateFlow()

    private val _lastCapturedKeyEvent = MutableStateFlow<Pair<Int, String>?>(null)
    val lastCapturedKeyEvent: StateFlow<Pair<Int, String>?> = _lastCapturedKeyEvent.asStateFlow()

    private val _isLauncherForeground = MutableStateFlow(true)
    val isLauncherForeground: StateFlow<Boolean> = _isLauncherForeground.asStateFlow()

    private val _overlayPermissionGranted = MutableStateFlow(
        EdgeLightingOverlayService.canDrawOverlay(application)
    )
    val overlayPermissionGranted: StateFlow<Boolean> = _overlayPermissionGranted.asStateFlow()

    val audioBeatLevel: StateFlow<Float> = audioBeatVisualizerEngine.beatLevel
    val companionBridgeState: StateFlow<CompanionBridgeState> = companionServer.state

    private val _cinemaImmersionState = MutableStateFlow(CinemaImmersionState())
    val cinemaImmersionState: StateFlow<CinemaImmersionState> = _cinemaImmersionState.asStateFlow()

    private val _numberBufferHud = MutableStateFlow<String?>(null)
    val numberBufferHud: StateFlow<String?> = _numberBufferHud.asStateFlow()

    private var multiPressKeyCode: Int = -1
    private var multiPressCount: Int = 0
    private var multiPressJob: Job? = null
    private var cinemaGeminiJob: Job? = null

    private var lastSpokenText: String = ""
    private var lastSpokenAtMs: Long = 0L

    val voiceManager = VoiceEngineManager(application) { spoken ->
        handleVoiceCommand(spoken)
    }
    val voiceState: StateFlow<VoiceEngineState> = voiceManager.state

    init {
        // Always start mandatory Trucker of Well ROXX background channel monitor (cannot be disabled)
        ChannelNotificationService.startMandatory(application, checkImmediately = true)
        // Start Wi-Fi / Hotspot LAN Companion Server (Port 7777 + mDNS _ihome-tv._tcp.) for iHome Remote mobile app
        companionServer.start(viewModelScope)
        refreshInstalledApps()
        startClockAndTelemetryLoop()
        refreshClimateWeather()
        runStartupStorageAndBetaApkCheck()
        checkStartupGate()
        observeAudioAndOverlayState()
    }

    /**
     * Exact one-time first-install sequence:
     * 1. One-time @423 Beta Password Lock (never asks again once unlocked unless re-enabled manually).
     * 2. Immediately plays One-Time Guideline Video (SBXaIxqeKCI).
     * 3. "Let's Go" -> 3-Language AI Active Onboarding & User Profile Setup.
     */
    private fun checkStartupGate() {
        viewModelScope.launch {
            val saved = preferencesRepository.settingsFlow.first()
            when {
                !saved.betaUnlockedOnce -> {
                    _activeOverlay.value = OverlayScreen.BetaLock(isChangePasswordFlow = false)
                }
                !saved.guidanceVideoShownOnce -> {
                    _activeOverlay.value = OverlayScreen.GuidanceVideo
                }
                !saved.onboardingCompleted -> {
                    _activeOverlay.value = OverlayScreen.Onboarding
                }
            }
        }
    }

    private fun runStartupStorageAndBetaApkCheck() {
        viewModelScope.launch {
            val report = storagePerformanceEngine.runFullStorageAndPerformanceBoost()
            _storagePerfReport.value = report
            inspectCache()
            if (report.deletedOldBetaApks > 0) {
                showBanner("Auto-cleaned ${report.deletedOldBetaApks} old Beta APK installer(s) to save TV storage.")
            }
        }
    }

    fun isLowRamSafeActive(current: LauncherSettingsState = settings.value): Boolean {
        return when (current.performanceMode) {
            PerformanceMode.PERFORMANCE_MODE -> false
            PerformanceMode.SAFE_MODE -> true
            PerformanceMode.AUTO -> _memoryInfo.value.isLowRamDevice
        }
    }

    private fun observeAudioAndOverlayState() {
        viewModelScope.launch {
            settings.collect { current ->
                syncLiveWallpaperAudio(current)
                syncCrossAppEdgeOverlay(current)
                syncSceneAudioDsp(current)
                val wantAudioViz = _isLauncherForeground.value && (
                    current.partyModeEnabled ||
                        current.musicModeEnabled ||
                        current.cinematicModeEnabled ||
                        current.cinemaAiAutoEnabled ||
                        _activeOverlay.value is OverlayScreen.SmartTubeCinema
                    )
                audioBeatVisualizerEngine.setActive(wantAudioViz)
            }
        }
        // Live real-time audio-transient Cinema Scene AI collector (Car Crash / Action / Romantic Slow-Mo)
        viewModelScope.launch {
            audioBeatVisualizerEngine.detectedAudioScene.collect { liveScene ->
                val current = settings.value
                if (!current.cinemaAiAutoEnabled) return@collect
                if (liveScene == CinemaSceneType.AUTO_STANDARD) return@collect
                val bass = audioBeatVisualizerEngine.bassImpactLevel.value
                val shake = if (current.cinemaCrashShakeEnabled) liveScene.shakeIntensity else 0f
                val rate = if (current.cinemaAutoSlowMoEnabled) liveScene.recommendedSlowMoRate else 1.0f
                _cinemaImmersionState.value = _cinemaImmersionState.value.copy(
                    activeScene = liveScene,
                    slowMotionRate = rate,
                    liveShakeIntensity = shake,
                    liveBassLevel = bass,
                    aiAnalysisNote = "Live Audio AI detected: ${liveScene.label} (Bass ${(bass * 100).toInt()}%)"
                )
                syncSceneAudioDsp(current)
                syncCrossAppEdgeOverlay(current)
            }
        }
    }

    private fun syncSceneAudioDsp(current: LauncherSettingsState = settings.value) {
        val cinema = _cinemaImmersionState.value
        audioBassSceneEngine.applySceneAudio(
            cinematicMode = current.cinematicModeEnabled || _activeOverlay.value is OverlayScreen.SmartTubeCinema,
            musicMode = current.musicModeEnabled,
            signalMode = current.edgeSignalMode,
            bluetoothSpeakerConnected = _bluetoothStatus.value.isSpeakerConnected,
            cinemaScene = cinema.activeScene,
            bassPercent = current.cinemaBassPercent,
            surroundPercent = current.cinemaSurroundPercent,
            stereoBalance = current.cinemaStereoBalance,
            cinemaAiEnabled = current.cinemaAiAutoEnabled
        )
    }

    private fun syncLiveWallpaperAudio(current: LauncherSettingsState = settings.value) {
        val overlay = _activeOverlay.value
        val allowAmbientSound = _isLauncherForeground.value &&
            overlay !is OverlayScreen.VideoPlayer &&
            overlay !is OverlayScreen.GuidanceVideo &&
            overlay !is OverlayScreen.SmartTubePlayer &&
            overlay !is OverlayScreen.SmartTubeCinema &&
            overlay !is OverlayScreen.VoiceAssistant &&
            overlay !is OverlayScreen.BetaLock

        val preset = CleanYourTvWallpapers.findById(current.selectedWallpaperId)
        val profile = if (current.selectedWallpaperId == "custom_live_video") {
            AmbientSoundProfile.NONE
        } else {
            preset.soundProfile
        }

        liveWallpaperAudioEngine.updateState(
            profile = profile,
            soundEnabled = current.liveWallpaperSoundEnabled,
            volume = current.liveWallpaperVolume,
            isLauncherVisible = allowAmbientSound
        )
    }

    private fun syncCrossAppEdgeOverlay(current: LauncherSettingsState = settings.value) {
        val app = getApplication<Application>()
        val hasPerm = EdgeLightingOverlayService.canDrawOverlay(app)
        _overlayPermissionGranted.value = hasPerm
        val lowRam = isLowRamSafeActive(current)
        val cinema = _cinemaImmersionState.value
        val shouldGlow = hasPerm && (
            (current.crossAppEdgeOverlayEnabled && (current.partyModeEnabled || current.edgeSignalMode != EdgeSignalMode.NONE)) ||
                (current.cinemaAiAutoEnabled && (current.cinematicModeEnabled || current.crossAppEdgeOverlayEnabled))
            )
        val accentArgb = when {
            cinema.activeScene != CinemaSceneType.AUTO_STANDARD -> cinema.activeScene.accentHex.toInt()
            current.edgeLightingStyle == EdgeLightingStyle.RAINBOW_CUSTOM || !current.autoColorAdjustEnabled ->
                AndroidColor.HSVToColor(floatArrayOf(current.rainbowHueDegrees.coerceIn(0f, 360f), 0.90f, 1f))
            else -> (_focusedApp.value?.accentColor ?: 0xFFFFFFFFL).toInt()
        }
        EdgeLightingOverlayService.syncServiceState(
            context = app,
            enabled = shouldGlow,
            style = current.edgeLightingStyle,
            accentColorArgb = accentArgb,
            lowRamSafe = lowRam,
            cinemaScene = cinema.activeScene,
            cinemaAiAuto = current.cinemaAiAutoEnabled,
            crashShakeEnabled = current.cinemaCrashShakeEnabled,
            detectedAppLabel = cinema.detectedAppLabel
        )
    }

    fun setLauncherForeground(isForeground: Boolean) {
        _isLauncherForeground.value = isForeground
        _overlayPermissionGranted.value = EdgeLightingOverlayService.canDrawOverlay(getApplication())
        _bluetoothStatus.value = bluetoothAudioManager.inspectStatus()
        syncLiveWallpaperAudio()
        val current = settings.value
        audioBeatVisualizerEngine.setActive(
            isForeground && (current.partyModeEnabled || current.musicModeEnabled)
        )
        if (isForeground) {
            markUserActivity()
            syncCrossAppEdgeOverlay()
            syncSceneAudioDsp()
        }
    }

    fun markUserActivity() {
        lastUserInteractionAtMs = System.currentTimeMillis()
    }

    private fun startClockAndTelemetryLoop() {
        viewModelScope.launch {
            while (isActive) {
                val curSettings = settings.value
                _clockHud.value = buildClockState(curSettings.clockFormatMode)
                val net = systemMetricsRepository.getNetworkStatus()
                val prev = wasNetworkConnected
                if (prev == false && net.isConnected) {
                    // Subtle tone when Wi-Fi connects cleanly
                    audioBassSceneEngine.playWifiConnectedTone()
                    refreshClimateWeather()
                }
                wasNetworkConnected = net.isConnected
                _networkStatus.value = net
                _memoryInfo.value = systemMetricsRepository.getDeviceMemoryInfo()
                _bluetoothStatus.value = bluetoothAudioManager.inspectStatus()
                syncSceneAudioDsp()

                // Auto-start CleanYourTV Screen Saver after configured idle timeout when on Home
                val timeoutSec = curSettings.screenSaverTimeoutSec
                if (_isLauncherForeground.value &&
                    _activeOverlay.value is OverlayScreen.None &&
                    curSettings.screenSaverStyle != ScreenSaverStyle.OFF &&
                    timeoutSec > 0
                ) {
                    val idleMs = System.currentTimeMillis() - lastUserInteractionAtMs
                    if (idleMs >= timeoutSec * 1000L) {
                        _activeOverlay.value = OverlayScreen.ScreenSaver
                    }
                }
                delay(12_000L)
            }
        }
    }

    fun refreshClimateWeather() {
        viewModelScope.launch {
            _climateWeather.value = climateWeatherRepository.fetchLiveClimate()
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            val bundle = appsRepository.discoverApps()
            _allTvApps.value = bundle.tvApps
            _mobileApps.value = bundle.mobileApps
            _externalIntegrations.value = bundle.externalIntegrations
            if (_focusedApp.value == null && bundle.tvApps.isNotEmpty()) {
                _focusedApp.value = bundle.tvApps.first()
            }
        }
    }

    fun speakIfBlindAssist(announcement: String) {
        if (!settings.value.blindVoiceReadoutEnabled || announcement.isBlank()) return
        val now = System.currentTimeMillis()
        if (announcement == lastSpokenText && (now - lastSpokenAtMs) < 900L) return
        lastSpokenText = announcement
        lastSpokenAtMs = now
        voiceManager.speakFeedback(announcement, settings.value.voiceLocale)
    }

    fun speakGuidanceAlways(text: String) {
        if (text.isBlank()) return
        voiceManager.speakFeedback(text, settings.value.voiceLocale)
    }

    fun onAppFocused(item: LauncherAppItem) {
        _focusedApp.value = item
        speakIfBlindAssist(item.label)
        if (settings.value.crossAppEdgeOverlayEnabled) {
            syncCrossAppEdgeOverlay()
        }
    }

    fun openOverlay(screen: OverlayScreen) {
        _activeOverlay.value = screen
        syncLiveWallpaperAudio()
        if (screen is OverlayScreen.TvCleaner) {
            inspectCache()
        }
        if (screen is OverlayScreen.Debloater) {
            refreshDebloaterScan()
        }
        if (screen is OverlayScreen.SpeedTest && !_speedTestState.value.isRunning && _speedTestState.value.downloadMbps == null) {
            runInternetSpeedTest()
        }
        val spokenTitle = when (screen) {
            is OverlayScreen.SideSettings -> "Settings opened"
            OverlayScreen.SpeedTest -> "Internet speedtest opened"
            is OverlayScreen.BetaLock -> "Beta launcher password lock"
            OverlayScreen.Search -> "Search and mobile apps opened"
            OverlayScreen.AiStudio -> "AI Studio opened"
            OverlayScreen.VoiceAssistant -> "Voice Engine opened"
            OverlayScreen.ButtonMapper -> "Button Mapper opened"
            is OverlayScreen.VideoPlayer -> "Built in video player opened"
            OverlayScreen.FileBrowser -> "File browser opened"
            OverlayScreen.TvCleaner -> "Clear Storage TV and Performance opened"
            OverlayScreen.AppHub -> "Aptoide and SmartTube hub opened"
            OverlayScreen.WallpaperPicker -> "Wallpapers opened"
            OverlayScreen.GuidanceVideo -> "SmartTube Guidance Player opened"
            is OverlayScreen.SmartTubePlayer -> "SmartTube Player opened"
            is OverlayScreen.SmartTubeCinema -> "Inbuilt SmartTube Cinema with AI Scene Lighting and Surround Bass opened"
            OverlayScreen.ScreenSaver -> "CleanYourTV Screen Saver active"
            OverlayScreen.NumberShortcuts -> "Accessibility Number Shortcuts opened"
            OverlayScreen.Onboarding -> "Welcome to iHome Apple. Choose language and user profile."
            OverlayScreen.Debloater -> "Shizuku and Bloatware Remover opened"
            OverlayScreen.MobileControl -> "Mobile Remote and Bluetooth Hub opened"
            OverlayScreen.PhoneCompanionMode -> "Mobile Remote Companion opened"
            OverlayScreen.GeminiFloatingWindow -> "Google Gemini multitasking window opened"
            OverlayScreen.None -> ""
        }
        if (spokenTitle.isNotBlank()) speakIfBlindAssist(spokenTitle)
    }

    fun closeOverlay() {
        voiceManager.stopListening()
        _activeOverlay.value = OverlayScreen.None
        syncLiveWallpaperAudio()
    }

    // One-Time @423 Beta Password Unlock & Setup
    fun setOwnerBetaPassword(newPassword: String) {
        viewModelScope.launch {
            preferencesRepository.saveBetaPassword(newPassword)
            preferencesRepository.setBetaUnlockedOnce(true)
            _betaAuthError.value = null
            showBanner("Owner Beta Password updated!")
            closeOverlay()
        }
    }

    fun submitBetaUnlockPassword(candidate: String) {
        val current = settings.value
        val valid = BetaPasswordHelper.verifyPassword(
            candidate = candidate,
            salt = current.betaPasswordSalt,
            expectedHash = current.betaPasswordHash
        )
        if (valid) {
            viewModelScope.launch {
                preferencesRepository.setBetaUnlockedOnce(true)
                _betaAuthError.value = null
                showBanner("Hyper TV Launcher Beta unlocked!")
                when {
                    !current.guidanceVideoShownOnce -> openOverlay(OverlayScreen.GuidanceVideo)
                    !current.onboardingCompleted -> openOverlay(OverlayScreen.Onboarding)
                    else -> closeOverlay()
                }
            }
        } else {
            _betaAuthError.value = "Incorrect Beta password. Default one-time code is @423."
        }
    }

    fun toggleBetaLockOnBoot(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBetaLockEnabled(enabled)
            preferencesRepository.setBetaUnlockedOnce(!enabled)
            showBanner(if (enabled) "Beta lock will prompt on next launch" else "Beta lock remains one-time unlocked")
        }
    }

    fun lockLauncherNow() {
        _betaAuthError.value = null
        openOverlay(OverlayScreen.BetaLock(isChangePasswordFlow = false))
    }

    // Real Internet Speedtest Checker
    fun runInternetSpeedTest() {
        speedTestJob?.cancel()
        val lowRam = isLowRamSafeActive()
        _networkStatus.value = systemMetricsRepository.getNetworkStatus()
        speedTestJob = viewModelScope.launch {
            networkSpeedTester.runSpeedTest(lowRamSafe = lowRam) { state ->
                _speedTestState.value = state
            }
        }
    }

    // Module Cards, Edit Dock & Reorder Apps
    fun updateModuleVisibility(
        showClock: Boolean? = null,
        showBoot: Boolean? = null,
        showSpeedTest: Boolean? = null,
        showFloatingQuick: Boolean? = null,
        showClimate: Boolean? = null,
        showGemini: Boolean? = null,
        showPartySwitch: Boolean? = null,
        showCinemaMusic: Boolean? = null
    ) {
        viewModelScope.launch {
            preferencesRepository.setModuleVisibility(
                showClock = showClock,
                showBoot = showBoot,
                showSpeedTest = showSpeedTest,
                showFloatingQuick = showFloatingQuick,
                showClimate = showClimate,
                showGemini = showGemini,
                showPartySwitch = showPartySwitch,
                showCinemaMusic = showCinemaMusic
            )
        }
    }

    fun toggleDockAppVisible(appId: String, visible: Boolean) {
        viewModelScope.launch {
            val updated = settings.value.hiddenDockAppIds.toMutableSet()
            if (visible) updated.remove(appId) else updated.add(appId)
            preferencesRepository.setHiddenDockAppIds(updated)
        }
    }

    fun moveDockApp(appId: String, delta: Int) {
        viewModelScope.launch {
            val currentList = tvApps.value.map { it.id }.toMutableList()
            val index = currentList.indexOf(appId)
            if (index < 0) return@launch
            val targetIndex = (index + delta).coerceIn(0, currentList.lastIndex)
            if (targetIndex == index) return@launch
            val moved = currentList.removeAt(index)
            currentList.add(targetIndex, moved)
            preferencesRepository.setDockOrderIds(currentList)
        }
    }

    fun resetDockOrder() {
        viewModelScope.launch {
            preferencesRepository.setDockOrderIds(emptyList())
            showBanner("TV dock app order reset to default.")
        }
    }

    // Party Mode, Motion Detection, Cinematic Mode, Music Mode & Signals
    fun togglePartyMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setPartyModeEnabled(enabled)
            showBanner(
                if (enabled) "Party Mode ON • 1cm Breathing Edge Lighting Active!"
                else "Party Mode OFF • Edge Lighting Disabled"
            )
        }
    }

    fun toggleMotionDetection(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setMotionDetectionEnabled(enabled)
            showBanner(if (enabled) "Party Motion Detection ON" else "Party Motion Detection OFF")
        }
    }

    fun toggleCinematicMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setCinematicModeEnabled(enabled)
            showBanner(
                if (enabled) "Cinematic AI Mode ON • Action Impact & Sad Deep Bass Active"
                else "Cinematic AI Mode OFF"
            )
        }
    }

    fun toggleMusicMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setMusicModeEnabled(enabled)
            val bt = _bluetoothStatus.value.isSpeakerConnected
            showBanner(
                if (enabled) {
                    if (bt) "Music AI Mode ON • Bluetooth Speaker Bass + Contrast Boosted!"
                    else "Music AI Mode ON • Romance Slow-Motion Glow Active"
                } else {
                    "Music AI Mode OFF"
                }
            )
        }
    }

    fun setEdgeSignalMode(signal: EdgeSignalMode) {
        viewModelScope.launch {
            preferencesRepository.setEdgeSignalMode(signal)
            showBanner("Lighting Signal: ${signal.label}")
        }
    }

    fun toggleBluetoothAlwaysOn(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBluetoothSpeakerAlwaysOn(enabled)
            _bluetoothStatus.value = bluetoothAudioManager.inspectStatus()
            showBanner(if (enabled) "Bluetooth Speaker Auto-Monitor ON" else "Bluetooth Speaker Auto-Monitor OFF")
        }
    }

    fun openBluetoothPairingSettings() {
        val res = bluetoothAudioManager.openBluetoothSettings()
        if (res.isFailure) {
            openAndroidSystemSettings()
        }
    }

    fun openAccessibilitySettingsForVoice() {
        try {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            getApplication<Application>().startActivity(intent)
            showBanner("Enable 'iHome Apple Single-Click Voice' to read YouTube titles automatically.")
        } catch (_: Exception) {
            openAndroidSystemSettings()
        }
    }

    fun setDestructionAnimation(animation: AppDestructionAnimation) {
        viewModelScope.launch {
            preferencesRepository.setDestructionAnimation(animation)
            showBanner("App Animation: ${animation.label}")
        }
    }

    fun toggleBlackAndWhiteTheme(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBlackAndWhiteTheme(enabled)
            showBanner(if (enabled) "Black & White Theme ON" else "Standard Color Theme ON")
        }
    }

    // Onboarding & Profile Selection
    fun selectUserProfile(profile: UserProfileMode) {
        viewModelScope.launch {
            preferencesRepository.setUserProfile(profile)
            val locale = settings.value.voiceLocale
            when (profile) {
                UserProfileMode.BLIND_ASSIST -> {
                    voiceManager.speakFeedback(
                        when (locale) {
                            VoiceLocaleOption.MALAYALAM -> "ബ്ലൈൻഡ് അസിസ്റ്റ് മോഡ് ഓൺ ചെയ്തു. വോയിസ് എഞ്ചിനും എഐയും സജീവമാണ്."
                            VoiceLocaleOption.HINDI -> "ब्लाइंड असिस्ट मोड चालू हो गया है। वॉइस और एआई सक्रिय हैं।"
                            VoiceLocaleOption.ENGLISH -> "Blind Assist mode enabled. Single-click voice engine and AI assistant are now active."
                        },
                        locale
                    )
                    showBanner("Blind Mode: B&W High Contrast + Single-Click Voice + AI ON")
                }
                UserProfileMode.ELDERLY -> {
                    voiceManager.speakFeedback(
                        when (locale) {
                            VoiceLocaleOption.MALAYALAM -> "മുതിർന്നവർക്കുള്ള മോഡ് തിരഞ്ഞെടുത്തു. വോയിസും എഐയും ഓൺ ആണ്."
                            VoiceLocaleOption.HINDI -> "वरिष्ठ नागरिक मोड चालू हो गया है। वॉइस और एआई सक्रिय हैं।"
                            VoiceLocaleOption.ENGLISH -> "Elderly mode enabled. Voice readout and AI helper are now active."
                        },
                        locale
                    )
                    showBanner("Elderly / Grandparents Mode: Large B&W + AI + Voice ON")
                }
                UserProfileMode.PARTY_DJ -> {
                    showBanner("Party / DJ Vibe: 1cm Breathing Party Edge Lighting ON!")
                }
                UserProfileMode.NORMAL -> {
                    showBanner("Normal User: Clean Black & White TV Mode")
                }
            }
        }
    }

    fun toggleBlindVoiceReadout(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBlindVoiceReadout(enabled)
            if (enabled) {
                voiceManager.speakFeedback("Single click voice readout enabled", settings.value.voiceLocale)
            }
            showBanner(if (enabled) "Single-Click Voice Readout ON" else "Voice Readout OFF")
        }
    }

    // Color Contrast, Auto Color Adjustment & Rainbow Picker
    fun setColorContrastMode(mode: ColorContrastMode) {
        viewModelScope.launch {
            preferencesRepository.setColorContrastMode(mode)
            showBanner("Contrast: ${mode.label}")
        }
    }

    fun setContrastBoost(boost: Float) {
        viewModelScope.launch { preferencesRepository.setContrastBoost(boost) }
    }

    fun toggleAutoColorAdjust(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoColorAdjust(enabled)
            showBanner(if (enabled) "Auto Color Adjustment ON" else "Manual Rainbow Color Active")
        }
    }

    fun setRainbowHueDegrees(hue: Float) {
        viewModelScope.launch { preferencesRepository.setRainbowHueDegrees(hue) }
    }

    // CleanYourTV Core Layout Settings
    fun setDockColumns(columns: Int) {
        viewModelScope.launch { preferencesRepository.setDockColumns(columns) }
    }

    fun setDockOpacityPercent(percent: Int) {
        viewModelScope.launch { preferencesRepository.setDockOpacityPercent(percent) }
    }

    fun setClockFormatMode(mode: Int) {
        viewModelScope.launch {
            preferencesRepository.setClockFormatMode(mode)
            _clockHud.value = buildClockState(mode)
        }
    }

    // Background 4K Video Engine (Hidden from Settings UI, used by Wallpapers / Video Player)
    fun onPickUploadVideo(uriStr: String) {
        viewModelScope.launch {
            val uri = Uri.parse(uriStr)
            val (name, durationSec, resolution) = videoEncoderHelper.inspectVideoUri(uri)
            _videoEncoderState.value = _videoEncoderState.value.copy(
                selectedUri = uriStr,
                selectedTitle = name,
                durationSec = durationSec,
                resolutionText = resolution,
                progress = 0f,
                statusMessage = "Loaded $name ($resolution)."
            )
            showBanner("Selected video: $name")
        }
    }

    fun selectEncoderPreset(preset: VideoEncodePreset) {
        _videoEncoderState.value = _videoEncoderState.value.copy(preset = preset)
    }

    fun toggleEncoderAudio(include: Boolean) {
        _videoEncoderState.value = _videoEncoderState.value.copy(includeAudio = include)
    }

    fun startVideoEncode() {
        val current = _videoEncoderState.value
        val uriStr = current.selectedUri ?: return
        videoEncodeJob?.cancel()
        videoEncodeJob = viewModelScope.launch {
            _videoEncoderState.value = current.copy(isEncoding = true, progress = 0.05f)
            val result = videoEncoderHelper.encodeToTvMp4(
                sourceUri = Uri.parse(uriStr),
                preset = current.preset,
                includeAudio = current.includeAudio,
                durationSec = current.durationSec
            ) { progress ->
                _videoEncoderState.value = _videoEncoderState.value.copy(progress = progress)
            }
            if (result.isSuccess) {
                val outFile = result.getOrThrow()
                _videoEncoderState.value = _videoEncoderState.value.copy(
                    isEncoding = false,
                    progress = 1f,
                    lastOutputPath = outFile.absolutePath,
                    statusMessage = "Encoded MP4 ready: ${outFile.name}"
                )
            } else {
                _videoEncoderState.value = _videoEncoderState.value.copy(isEncoding = false, progress = 0f)
            }
        }
    }

    // One-time Guidance Video -> "Let's Go" -> 3-Language AI Onboarding -> TV Home
    fun onLetsGoFromOnboarding() {
        viewModelScope.launch {
            val alreadyShown = settings.value.guidanceVideoShownOnce
            preferencesRepository.setOnboardingCompleted(true)
            if (!alreadyShown) {
                preferencesRepository.setGuidanceVideoShownOnce(true)
                openOverlay(OverlayScreen.GuidanceVideo)
            } else {
                closeOverlay()
            }
        }
    }

    fun finishOnboardingOrGuidance() {
        viewModelScope.launch {
            val currentOverlay = _activeOverlay.value
            val saved = settings.value
            if (currentOverlay is OverlayScreen.GuidanceVideo) {
                preferencesRepository.setGuidanceVideoShownOnce(true)
                if (!saved.onboardingCompleted) {
                    openOverlay(OverlayScreen.Onboarding)
                    return@launch
                }
            }
            preferencesRepository.setOnboardingCompleted(true)
            closeOverlay()
        }
    }

    fun showBanner(message: String) {
        viewModelScope.launch {
            _statusBanner.value = message
            delay(3_200L)
            if (_statusBanner.value == message) {
                _statusBanner.value = null
            }
        }
    }

    fun onTileActivated(item: LauncherAppItem) {
        speakIfBlindAssist("Opening ${item.label}")
        if (item.isBuiltInUtility) {
            when (item.builtInAction) {
                BuiltInTileAction.SMARTTUBE_CINEMA -> openOverlay(OverlayScreen.SmartTubeCinema())
                BuiltInTileAction.BUTTON_MAPPER -> openOverlay(OverlayScreen.ButtonMapper)
                BuiltInTileAction.FILE_BROWSER -> openOverlay(OverlayScreen.FileBrowser)
                BuiltInTileAction.VIDEO_PLAYER -> openOverlay(OverlayScreen.VideoPlayer())
                BuiltInTileAction.TV_CLEANER -> openOverlay(OverlayScreen.TvCleaner)
                BuiltInTileAction.APP_HUB -> openOverlay(OverlayScreen.AppHub)
                BuiltInTileAction.WALLPAPERS -> openOverlay(OverlayScreen.WallpaperPicker)
                BuiltInTileAction.VOICE_SEARCH -> openOverlay(OverlayScreen.VoiceAssistant)
                BuiltInTileAction.DEBLOATER -> openOverlay(OverlayScreen.Debloater)
                BuiltInTileAction.MOBILE_CONTROL -> openOverlay(OverlayScreen.MobileControl)
                BuiltInTileAction.NONE -> Unit
            }
            return
        }

        val anim = settings.value.destructionAnimation
        if (anim != AppDestructionAnimation.OFF) {
            viewModelScope.launch {
                _destroyingApp.value = item
                delay(420L)
                _destroyingApp.value = null
                launchExternalAppSafe(item)
            }
        } else {
            launchExternalAppSafe(item)
        }
    }

    private fun launchExternalAppSafe(item: LauncherAppItem) {
        val current = settings.value
        if (current.cinemaAiAutoEnabled || current.cinematicModeEnabled) {
            _cinemaImmersionState.value = _cinemaImmersionState.value.copy(
                detectedAppLabel = item.label,
                aiAnalysisNote = "AI Cinema Immersion active for ${item.label} (Surround Bass + Edge Lighting + Crash Shake)"
            )
            syncSceneAudioDsp(current)
            syncCrossAppEdgeOverlay(current)
            analyzeCinemaMediaWithGemini(mediaTitle = "${item.label} streaming session", appLabel = item.label)
        }
        val result = appsRepository.launchApp(item.packageName)
        if (result.isFailure) {
            showBanner("Unable to launch ${item.label}: ${result.exceptionOrNull()?.localizedMessage ?: "App unavailable"}")
        }
    }

    // Real Google Gemini AI Scene & App Analyzer for SmartTube Cinema + Launched Streaming Apps
    fun analyzeCinemaMediaWithGemini(mediaTitle: String, appLabel: String = "SmartTube Cinema") {
        val cleanTitle = mediaTitle.trim()
        if (cleanTitle.isBlank()) return
        cinemaGeminiJob?.cancel()
        cinemaGeminiJob = viewModelScope.launch {
            _cinemaImmersionState.value = _cinemaImmersionState.value.copy(
                detectedAppLabel = appLabel,
                detectedMediaTitle = cleanTitle,
                isAnalyzingWithGemini = true
            )
            val current = settings.value
            val quickLocalScene = quickClassifyTitleLocally(cleanTitle)
            if (quickLocalScene != CinemaSceneType.AUTO_STANDARD) {
                applyCinemaSceneInternal(
                    scene = quickLocalScene,
                    slowMoRate = if (current.cinemaAutoSlowMoEnabled) quickLocalScene.recommendedSlowMoRate else 1.0f,
                    shake = if (current.cinemaCrashShakeEnabled) quickLocalScene.shakeIntensity else 0f,
                    note = "Instant AI Scene Match: ${quickLocalScene.label} ($cleanTitle)"
                )
            }
            runCatching {
                aiStudioRepository.analyzeCinemaSceneWithGemini(
                    mediaTitle = cleanTitle,
                    appLabel = appLabel,
                    localeTag = current.voiceLocale.tag
                )
            }.onSuccess { profile ->
                val latest = settings.value
                applyCinemaSceneInternal(
                    scene = profile.sceneType,
                    slowMoRate = if (latest.cinemaAutoSlowMoEnabled) profile.slowMoRate else 1.0f,
                    shake = if (latest.cinemaCrashShakeEnabled) profile.shakeIntensity else 0f,
                    note = "Gemini AI: ${profile.reason}"
                )
            }.onFailure {
                _cinemaImmersionState.value = _cinemaImmersionState.value.copy(isAnalyzingWithGemini = false)
            }
        }
    }

    private fun quickClassifyTitleLocally(title: String): CinemaSceneType {
        val lower = title.lowercase()
        return when {
            lower.contains("crash") || lower.contains("car flip") || lower.contains("accident") ||
                lower.contains("chase") || lower.contains("stunt") || lower.contains("vandi") ||
                title.contains("വണ്ടി") -> CinemaSceneType.VEHICLE_CRASH_FLIP
            lower.contains("kill") || lower.contains("fight") || lower.contains("action") ||
                lower.contains("thriller") || lower.contains("war") || lower.contains("shoot") ->
                CinemaSceneType.ACTION_KILLING
            lower.contains("roman") || lower.contains("love") || lower.contains("slow") ||
                lower.contains("melody") || lower.contains("kiss") -> CinemaSceneType.ROMANTIC_SLOW_MO
            else -> CinemaSceneType.AUTO_STANDARD
        }
    }

    fun selectCinemaScene(scene: CinemaSceneType) {
        val current = settings.value
        val slowMo = if (current.cinemaAutoSlowMoEnabled) scene.recommendedSlowMoRate else 1.0f
        val shake = if (current.cinemaCrashShakeEnabled) scene.shakeIntensity else 0f
        applyCinemaSceneInternal(
            scene = scene,
            slowMoRate = slowMo,
            shake = shake,
            note = "Active Scene: ${scene.label} • Bass ${current.cinemaBassPercent}% • Surround ${current.cinemaSurroundPercent}%"
        )
        showBanner("Cinema AI: ${scene.badge}")
    }

    private fun applyCinemaSceneInternal(
        scene: CinemaSceneType,
        slowMoRate: Float,
        shake: Float,
        note: String
    ) {
        _cinemaImmersionState.value = _cinemaImmersionState.value.copy(
            activeScene = scene,
            slowMotionRate = slowMoRate.coerceIn(0.5f, 1.25f),
            liveShakeIntensity = shake.coerceIn(0f, 1f),
            aiAnalysisNote = note,
            isAnalyzingWithGemini = false
        )
        syncSceneAudioDsp()
        syncCrossAppEdgeOverlay()
    }

    fun setCinemaSlowMotionRate(rate: Float) {
        val clamped = rate.coerceIn(0.5f, 1.25f)
        _cinemaImmersionState.value = _cinemaImmersionState.value.copy(
            slowMotionRate = clamped,
            aiAnalysisNote = if (clamped < 0.95f) "Cinematic Slow-Motion active (${clamped}x)" else "Normal playback speed (1.0x)"
        )
        showBanner("SmartTube Speed: ${clamped}x")
    }

    fun updateCinemaAudioSettings(
        aiAutoEnabled: Boolean? = null,
        bassPercent: Int? = null,
        surroundPercent: Int? = null,
        stereoBalance: Float? = null,
        autoSlowMoEnabled: Boolean? = null,
        crashShakeEnabled: Boolean? = null
    ) {
        viewModelScope.launch {
            preferencesRepository.saveCinemaAudioSettings(
                aiAutoEnabled = aiAutoEnabled,
                bassPercent = bassPercent,
                surroundPercent = surroundPercent,
                stereoBalance = stereoBalance,
                autoSlowMoEnabled = autoSlowMoEnabled,
                crashShakeEnabled = crashShakeEnabled
            )
            if (crashShakeEnabled == false) {
                _cinemaImmersionState.value = _cinemaImmersionState.value.copy(liveShakeIntensity = 0f)
            }
            syncSceneAudioDsp()
            syncCrossAppEdgeOverlay()
        }
    }

    fun openCreatorChannel() {
        val res = appsRepository.openExternalUrl(CreatorLinks.CREATOR_CHANNEL_URL)
        if (res.isFailure) {
            showBanner("Visit ${CreatorLinks.CREATOR_CHANNEL_LABEL}: ${CreatorLinks.CREATOR_CHANNEL_URL}")
        } else {
            showBanner("Opening ${CreatorLinks.CREATOR_CHANNEL_LABEL} YouTube Channel")
        }
    }

    fun openChannelVideoAlert(alert: ChannelVideoAlert) {
        ChannelNotificationBus.dismissBanner()
        appsRepository.openExternalUrl(alert.url)
    }

    fun dismissChannelVideoAlert() {
        ChannelNotificationBus.dismissBanner()
    }

    fun openGuidanceVideoExternally() {
        val res = appsRepository.openExternalUrl(CreatorLinks.GUIDANCE_VIDEO_CLEAN_WATCH_URL)
        if (res.isFailure) {
            showBanner("Open YouTube/SmartTube video: ${CreatorLinks.GUIDANCE_VIDEO_CLEAN_WATCH_URL}")
        } else {
            showBanner("Opening guidance video in YouTube / SmartTube / Browser")
        }
    }

    fun toggleCrossAppEdgeOverlay(enabled: Boolean) {
        val app = getApplication<Application>()
        if (enabled && !EdgeLightingOverlayService.canDrawOverlay(app)) {
            openOverlayPermissionSettings()
            viewModelScope.launch { preferencesRepository.setCrossAppEdgeOverlay(true) }
            return
        }
        viewModelScope.launch {
            preferencesRepository.setCrossAppEdgeOverlay(enabled)
            syncCrossAppEdgeOverlay(settings.value.copy(crossAppEdgeOverlayEnabled = enabled))
            showBanner(if (enabled) "Cross-app Overlay Edge Lighting ON" else "Cross-app Overlay Edge Lighting OFF")
        }
    }

    fun openOverlayPermissionSettings() {
        val app = getApplication<Application>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${app.packageName}")
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                app.startActivity(intent)
                showBanner("Enable \"Display over other apps\" for iHome Apple.")
            } catch (_: Exception) {
                showBanner("Overlay permission restricted on this TV box.")
            }
        }
    }

    fun openSystemWifiSettings() {
        try {
            val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            getApplication<Application>().startActivity(intent)
        } catch (_: Exception) {
            openAndroidSystemSettings()
        }
    }

    fun openAndroidSystemSettings() {
        try {
            val intent = Intent(Settings.ACTION_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            getApplication<Application>().startActivity(intent)
        } catch (_: Exception) {
            showBanner("System Settings unavailable on this device.")
        }
    }

    // Shizuku + Grant + Bloatware Remover
    fun refreshDebloaterScan() {
        viewModelScope.launch {
            _debloatScanning.value = true
            _shizukuStatus.value = shizukuDebloatRepository.inspectShizukuStatus()
            _debloatCandidates.value = shizukuDebloatRepository.scanInstalledCandidates()
            _debloatScanning.value = false
        }
    }

    fun openShizukuApp() {
        val res = shizukuDebloatRepository.openShizukuOrDownload()
        if (res.isFailure) showBanner("Unable to open Shizuku. Install Shizuku via Aptoide TV.")
    }

    fun openWirelessDebugGrant() {
        shizukuDebloatRepository.openWirelessDebuggingSettings()
        showBanner("Enable Wireless Debugging to grant Shizuku permissions.")
    }

    fun askAiDebloatGuide(candidate: DebloatAppCandidate) {
        if (!_networkStatus.value.isConnected) {
            _debloatAiPackage.value = candidate.packageName
            _debloatAiText.value = "Offline — ${candidate.shortNote}"
            return
        }
        viewModelScope.launch {
            _debloatAiPackage.value = candidate.packageName
            _debloatAiLoading.value = true
            try {
                val summary = aiStudioRepository.analyzePackageForDebloat(
                    packageName = candidate.packageName,
                    appLabel = candidate.label,
                    localeTag = settings.value.voiceLocale.tag
                )
                _debloatAiText.value = summary
                speakIfBlindAssist(summary)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _debloatAiText.value = "AI Guide fallback: ${candidate.shortNote}"
            } finally {
                _debloatAiLoading.value = false
            }
        }
    }

    fun removeDebloatCandidate(candidate: DebloatAppCandidate) {
        val res = shizukuDebloatRepository.requestUninstallOrDisable(candidate.packageName, candidate.isSystemApp)
        if (res.isFailure) {
            showBanner("Could not open uninstall/disable screen for ${candidate.label}.")
        }
    }

    // Google Gemini Full-Time Active Controller (3 Languages: ML / HI / EN + Structured TV Actions)
    fun askGeminiFloatingWindow(prompt: String) {
        if (prompt.isBlank()) return
        if (!_networkStatus.value.isConnected) {
            _geminiWindowReply.value = "Offline — connect Wi-Fi or Ethernet to talk with Google Gemini."
            return
        }
        viewModelScope.launch {
            _geminiWindowLoading.value = true
            try {
                val installedLabels = (_allTvApps.value + _mobileApps.value).map { it.label }.distinct()
                val cmdResult = aiStudioRepository.interpretTvCommandWithGemini(
                    userPrompt = prompt.trim(),
                    installedApps = installedLabels,
                    localeTag = settings.value.voiceLocale.tag
                )
                _geminiWindowReply.value = cmdResult.replyText
                voiceManager.speakFeedback(cmdResult.replyText, settings.value.voiceLocale)
                executeGeminiTvAction(cmdResult)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Fallback to direct text answer if structured action failed
                try {
                    val reply = aiStudioRepository.askTvAssistant(prompt.trim(), settings.value.voiceLocale.tag)
                    _geminiWindowReply.value = reply
                    voiceManager.speakFeedback(reply, settings.value.voiceLocale)
                } catch (inner: Exception) {
                    _geminiWindowReply.value = "Gemini could not respond right now: ${inner.localizedMessage ?: "Retry"}"
                }
            } finally {
                _geminiWindowLoading.value = false
            }
        }
    }

    private fun executeGeminiTvAction(result: AiStudioRepository.GeminiTvCommandResult) {
        when (result.action) {
            "OPEN_APP" -> {
                if (result.targetApp.isNotBlank()) {
                    val allApps = _allTvApps.value + _mobileApps.value
                    val matched = allApps.firstOrNull {
                        it.label.equals(result.targetApp, ignoreCase = true) ||
                            it.label.lowercase().contains(result.targetApp.lowercase())
                    }
                    if (matched != null) {
                        closeOverlay()
                        onTileActivated(matched)
                    }
                }
            }
            "SEARCH_YOUTUBE" -> {
                if (result.searchQuery.isNotBlank()) {
                    launchMediaSearchDirectly(result.searchQuery, preferNetflix = false)
                }
            }
            "SEARCH_NETFLIX" -> {
                if (result.searchQuery.isNotBlank()) {
                    launchMediaSearchDirectly(result.searchQuery, preferNetflix = true)
                }
            }
            "OPEN_SETTINGS" -> openOverlay(OverlayScreen.SideSettings(SettingsSectionTab.LAUNCHER_SETTINGS))
            "TOGGLE_PARTY" -> togglePartyMode(!settings.value.partyModeEnabled)
            "TOGGLE_PERFORMANCE" -> setPerformanceMode(PerformanceMode.PERFORMANCE_MODE)
            "OPEN_SCREENSAVER" -> startScreenSaverNow()
            "CLEAN_TV" -> openOverlay(OverlayScreen.TvCleaner)
            "OPEN_REMAPPER" -> openOverlay(OverlayScreen.ButtonMapper)
            "OPEN_DEBLOATER" -> openOverlay(OverlayScreen.Debloater)
            "OPEN_SHORTCUTS" -> openOverlay(OverlayScreen.NumberShortcuts)
            else -> Unit
        }
    }

    // Handle live commands received from iHome Remote Mobile Companion over Wi-Fi / Hotspot LAN
    private fun handleIncomingCompanionCommand(cmd: IncomingCompanionCommand) {
        viewModelScope.launch {
            markUserActivity()
            when (cmd.type.uppercase()) {
                "VOICE_COMMAND" -> {
                    val spoken = cmd.text.trim()
                    if (spoken.isNotBlank()) {
                        showBanner("Mobile Voice: $spoken")
                        handleVoiceCommand(spoken)
                    }
                }
                "REMOTE_KEY" -> {
                    when (cmd.code.uppercase()) {
                        "HOME" -> closeOverlay()
                        "BACK" -> if (_activeOverlay.value !is OverlayScreen.None) closeOverlay()
                        "SETTINGS" -> openOverlay(OverlayScreen.SideSettings(SettingsSectionTab.DROPDOWN))
                        "GEMINI" -> openOverlay(OverlayScreen.GeminiFloatingWindow)
                        "VOICE" -> openOverlay(OverlayScreen.VoiceAssistant)
                        "SCREENSAVER" -> startScreenSaverNow()
                        "PARTY" -> togglePartyMode(!settings.value.partyModeEnabled)
                        else -> showBanner("Remote key received: ${cmd.code}")
                    }
                }
                "POWER_OFF" -> {
                    showBanner("Sleep / TV Off reminder received from iHome Remote — activating Screen Saver")
                    voiceManager.speakFeedback("Time to turn off the TV. Activating screen saver.", settings.value.voiceLocale)
                    startScreenSaverNow()
                }
                "WIRELESS_APK_UPDATE" -> {
                    showBanner("Wireless Update ${cmd.version.ifBlank { "ready" }} pushed from iHome Remote")
                    if (cmd.apkUrl.isNotBlank()) {
                        appsRepository.openExternalUrl(cmd.apkUrl)
                    }
                }
            }
        }
    }

    // Button Mapper + Screen Saver Wake + Accessibility Number Shortcuts (1, 2, 3, 00, 0, 9)
    // STRICTLY preserves D-pad navigation & key repeats!
    fun handleRemoteKeyEvent(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN) return false
        markUserActivity()

        // Any key wakes up CleanYourTV Screen Saver cleanly
        if (_activeOverlay.value is OverlayScreen.ScreenSaver) {
            wakeScreenSaver()
            return true
        }

        if (_activeOverlay.value is OverlayScreen.BetaLock) return false
        val code = event.keyCode
        if (code in ProtectedRemoteKeys.protectedKeyCodes) return false
        if (event.repeatCount > 0) return false

        val keyLabel = KeyEvent.keyCodeToString(code).removePrefix("KEYCODE_")
        _lastCapturedKeyEvent.value = code to keyLabel

        if (_activeOverlay.value is OverlayScreen.ButtonMapper) return false

        // Accessibility Remote Digit Shortcuts (0-9 & 00) when on Home screen
        val digit = keyCodeToDigit(code)
        if (digit != null && _activeOverlay.value is OverlayScreen.None) {
            handleAccessibilityDigitKey(digit)
            return true
        }

        if (code == KeyEvent.KEYCODE_VOICE_ASSIST || code == KeyEvent.KEYCODE_ASSIST) {
            openOverlay(OverlayScreen.VoiceAssistant)
            return true
        }

        val matchingKeyEntries = settings.value.buttonMappings.filter {
            it.keyCode == code && it.actionType != MappedActionType.NONE
        }
        if (matchingKeyEntries.isNotEmpty()) {
            val hasMultiPress = matchingKeyEntries.any { it.pressCount > 1 }
            if (!hasMultiPress) {
                executeMappedAction(matchingKeyEntries.first())
                return true
            }
            // Rock-solid 420ms Multi-Press (1x / 2x / 3x) accumulator!
            if (multiPressKeyCode == code) {
                multiPressCount = (multiPressCount + 1).coerceAtMost(3)
            } else {
                multiPressKeyCode = code
                multiPressCount = 1
            }
            multiPressJob?.cancel()
            val maxConfigured = matchingKeyEntries.maxOf { it.pressCount }
            if (multiPressCount >= maxConfigured) {
                val chosen = matchingKeyEntries.firstOrNull { it.pressCount == multiPressCount }
                    ?: matchingKeyEntries.first()
                multiPressKeyCode = -1
                multiPressCount = 0
                executeMappedAction(chosen)
            } else {
                val capturedCode = code
                val capturedCount = multiPressCount
                multiPressJob = viewModelScope.launch {
                    delay(420L)
                    multiPressKeyCode = -1
                    multiPressCount = 0
                    val chosen = settings.value.buttonMappings.firstOrNull {
                        it.keyCode == capturedCode && it.pressCount == capturedCount && it.actionType != MappedActionType.NONE
                    } ?: settings.value.buttonMappings.firstOrNull {
                        it.keyCode == capturedCode && it.actionType != MappedActionType.NONE
                    }
                    if (chosen != null) executeMappedAction(chosen)
                }
            }
            return true
        }

        if (code == KeyEvent.KEYCODE_SEARCH &&
            _activeOverlay.value !is OverlayScreen.Search &&
            _activeOverlay.value !is OverlayScreen.VoiceAssistant
        ) {
            openOverlay(OverlayScreen.VoiceAssistant)
            return true
        }
        return false
    }

    private fun keyCodeToDigit(keyCode: Int): String? = when (keyCode) {
        KeyEvent.KEYCODE_0, KeyEvent.KEYCODE_NUMPAD_0 -> "0"
        KeyEvent.KEYCODE_1, KeyEvent.KEYCODE_NUMPAD_1 -> "1"
        KeyEvent.KEYCODE_2, KeyEvent.KEYCODE_NUMPAD_2 -> "2"
        KeyEvent.KEYCODE_3, KeyEvent.KEYCODE_NUMPAD_3 -> "3"
        KeyEvent.KEYCODE_4, KeyEvent.KEYCODE_NUMPAD_4 -> "4"
        KeyEvent.KEYCODE_5, KeyEvent.KEYCODE_NUMPAD_5 -> "5"
        KeyEvent.KEYCODE_6, KeyEvent.KEYCODE_NUMPAD_6 -> "6"
        KeyEvent.KEYCODE_7, KeyEvent.KEYCODE_NUMPAD_7 -> "7"
        KeyEvent.KEYCODE_8, KeyEvent.KEYCODE_NUMPAD_8 -> "8"
        KeyEvent.KEYCODE_9, KeyEvent.KEYCODE_NUMPAD_9 -> "9"
        else -> null
    }

    private fun handleAccessibilityDigitKey(digit: String) {
        val currentBuf = (_numberBufferHud.value ?: "") + digit
        _numberBufferHud.value = currentBuf
        speakIfBlindAssist(digit)
        numberBufferJob?.cancel()

        val shortcuts = settings.value.numberShortcuts
        val hasLongerPrefix = shortcuts.any { it.code.length > currentBuf.length && it.code.startsWith(currentBuf) }
        val exactMatch = shortcuts.firstOrNull { it.code == currentBuf }

        if (exactMatch != null && !hasLongerPrefix) {
            _numberBufferHud.value = null
            executeNumberShortcut(exactMatch)
            return
        }

        numberBufferJob = viewModelScope.launch {
            delay(900L)
            val buffered = _numberBufferHud.value.orEmpty()
            _numberBufferHud.value = null
            val entry = settings.value.numberShortcuts.firstOrNull { it.code == buffered }
            if (entry != null) {
                executeNumberShortcut(entry)
            } else if (buffered.isNotBlank()) {
                showBanner("No shortcut mapped to key $buffered")
            }
        }
    }

    fun executeNumberShortcut(entry: NumberShortcutEntry) {
        val locale = settings.value.voiceLocale
        when (entry.actionType) {
            NumberShortcutAction.OPEN_GEMINI -> {
                openOverlay(OverlayScreen.GeminiFloatingWindow)
                voiceManager.speakFeedback("Google Gemini ready", locale)
            }
            NumberShortcutAction.YOUTUBE_SEARCH -> {
                val query = entry.targetValue.ifBlank { entry.label }
                voiceManager.speakFeedback("Opening ${entry.label}", locale)
                if (query.contains("Trucker of Well ROXX", ignoreCase = true)) {
                    openCreatorChannel()
                } else {
                    launchMediaSearchDirectly(query, preferNetflix = false)
                }
            }
            NumberShortcutAction.READ_STATUS -> {
                val clk = _clockHud.value
                val weather = _climateWeather.value
                val temp = weather.temperatureC?.let { "$it degrees Celsius, ${weather.conditionLabel}" } ?: weather.conditionLabel
                val report = "The time is ${clk.timeText} ${clk.amPmText}. ${clk.dateText}. Weather is $temp."
                showBanner(report)
                voiceManager.speakFeedback(report, locale)
            }
            NumberShortcutAction.TOGGLE_PARTY -> {
                togglePartyMode(!settings.value.partyModeEnabled)
            }
            NumberShortcutAction.START_SCREENSAVER -> {
                startScreenSaverNow()
            }
            NumberShortcutAction.OPEN_APP -> {
                if (entry.targetValue.isNotBlank()) {
                    closeOverlay()
                    val res = appsRepository.launchApp(entry.targetValue)
                    if (res.isFailure) {
                        showBanner("${entry.label.ifBlank { entry.targetValue }} is not installed.")
                    } else {
                        voiceManager.speakFeedback("Opening ${entry.label}", locale)
                    }
                } else {
                    showBanner("Assign an app for key ${entry.code} in Number Shortcuts.")
                }
            }
        }
    }

    fun updateNumberShortcut(updated: NumberShortcutEntry) {
        viewModelScope.launch {
            val list = settings.value.numberShortcuts.toMutableList()
            val idx = list.indexOfFirst { it.code == updated.code }
            if (idx >= 0) list[idx] = updated else list.add(updated)
            preferencesRepository.saveNumberShortcuts(list)
            showBanner("Saved shortcut [${updated.code}] -> ${updated.label.ifBlank { updated.actionType.label }}")
        }
    }

    fun resetNumberShortcuts() {
        viewModelScope.launch {
            preferencesRepository.saveNumberShortcuts(NumberShortcutDefaults.defaultList)
            showBanner("Accessibility Number Shortcuts reset to defaults.")
        }
    }

    private fun executeMappedAction(mapping: ButtonMappingEntry) {
        when (mapping.actionType) {
            MappedActionType.OPEN_SMARTTUBE_CINEMA -> openOverlay(OverlayScreen.SmartTubeCinema())
            MappedActionType.OPEN_SEARCH -> openOverlay(OverlayScreen.Search)
            MappedActionType.OPEN_VOICE -> openOverlay(OverlayScreen.VoiceAssistant)
            MappedActionType.OPEN_AI_STUDIO -> openOverlay(OverlayScreen.AiStudio)
            MappedActionType.OPEN_SETTINGS -> openOverlay(OverlayScreen.SideSettings(SettingsSectionTab.DROPDOWN))
            MappedActionType.OPEN_VIDEO_PLAYER -> openOverlay(OverlayScreen.VideoPlayer())
            MappedActionType.OPEN_FILE_BROWSER -> openOverlay(OverlayScreen.FileBrowser)
            MappedActionType.OPEN_TV_CLEANER -> openOverlay(OverlayScreen.TvCleaner)
            MappedActionType.OPEN_APP_HUB -> openOverlay(OverlayScreen.AppHub)
            MappedActionType.OPEN_GUIDANCE_VIDEO -> openOverlay(OverlayScreen.GuidanceVideo)
            MappedActionType.TOGGLE_CINEMA_AI -> {
                val next = !settings.value.cinemaAiAutoEnabled
                updateCinemaAudioSettings(aiAutoEnabled = next)
                showBanner(if (next) "AI Cinema Lighting, Bass & Scene Engine ON" else "AI Cinema Engine OFF")
            }
            MappedActionType.TOGGLE_SLOW_MOTION -> {
                val cur = _cinemaImmersionState.value.slowMotionRate
                setCinemaSlowMotionRate(if (cur < 0.95f) 1.0f else 0.75f)
            }
            MappedActionType.TRIGGER_VEHICLE_CRASH_FX -> {
                val next = if (_cinemaImmersionState.value.activeScene == CinemaSceneType.VEHICLE_CRASH_FLIP) {
                    CinemaSceneType.AUTO_STANDARD
                } else {
                    CinemaSceneType.VEHICLE_CRASH_FLIP
                }
                selectCinemaScene(next)
            }
            MappedActionType.LAUNCH_APP -> {
                if (mapping.targetPackage.isBlank()) {
                    showBanner("No target app set for ${mapping.keyName} (${mapping.pressLabel()}).")
                } else {
                    val result = appsRepository.launchApp(mapping.targetPackage)
                    if (result.isFailure) {
                        showBanner("${mapping.targetLabel.ifBlank { mapping.targetPackage }} is not installed.")
                    }
                }
            }
            MappedActionType.NONE -> Unit
        }
    }

    // Wallpaper & Live Audio Settings (Includes Remove Wallpaper & Default Wallpaper!)
    fun selectWallpaper(id: String, customPath: String? = null, liveVideoUri: String? = null) {
        viewModelScope.launch {
            preferencesRepository.selectWallpaper(id, customPath, liveVideoUri)
            val label = when (id) {
                CleanYourTvWallpapers.ID_REMOVED -> "Wallpaper Removed (Pure Black B&W)"
                CleanYourTvWallpapers.ID_DEFAULT -> "Default Wallpaper Applied"
                "custom_live_video" -> "4K Live Video Wallpaper applied!"
                "custom_ai" -> "Custom / AI Wallpaper applied!"
                else -> "Wallpaper: ${CleanYourTvWallpapers.findById(id).title}"
            }
            showBanner(label)
        }
    }

    fun removeWallpaper() {
        selectWallpaper(CleanYourTvWallpapers.ID_REMOVED)
    }

    fun applyDefaultWallpaper() {
        selectWallpaper(CleanYourTvWallpapers.ID_DEFAULT)
    }

    fun toggleLiveWallpaperSound(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setLiveWallpaperSound(enabled)
            showBanner(if (enabled) "Live Wallpaper audio ON" else "Live Wallpaper audio muted")
        }
    }

    fun setLiveWallpaperVolume(volume: Float) {
        viewModelScope.launch { preferencesRepository.setLiveWallpaperVolume(volume) }
    }

    fun toggleDynamicFocusShift(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDynamicFocusShift(enabled) }
    }

    fun toggleCustomIconColorLoop(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setCustomIconColorLoop(enabled) }
    }

    fun updateEdgeLighting(enabled: Boolean, style: EdgeLightingStyle? = null) {
        viewModelScope.launch { preferencesRepository.setEdgeLighting(enabled, style) }
    }

    fun setVoiceLocale(locale: VoiceLocaleOption) {
        viewModelScope.launch {
            preferencesRepository.setVoiceLocale(locale)
            showBanner("Language set: ${locale.label}")
        }
    }

    fun setLaunchOnBootApp(packageName: String, label: String) {
        viewModelScope.launch {
            preferencesRepository.setLaunchOnBoot(packageName, label)
            showBanner("Launch on Boot set to $label")
        }
    }

    fun setPerformanceMode(mode: PerformanceMode) {
        viewModelScope.launch {
            preferencesRepository.setPerformanceMode(mode)
            showBanner("Performance Engine: ${mode.label}")
        }
    }

    fun setLowRamModeOverride(enabled: Boolean) {
        setPerformanceMode(if (enabled) PerformanceMode.SAFE_MODE else PerformanceMode.PERFORMANCE_MODE)
    }

    fun setScreenSaverStyle(style: ScreenSaverStyle) {
        viewModelScope.launch {
            preferencesRepository.setScreenSaverStyle(style)
            showBanner("Screen Saver: ${style.label}")
        }
    }

    fun setScreenSaverTimeoutSec(seconds: Int) {
        viewModelScope.launch {
            preferencesRepository.setScreenSaverTimeoutSec(seconds)
            showBanner("Screen Saver idle timeout: ${seconds / 60} min")
        }
    }

    fun startScreenSaverNow() {
        val style = settings.value.screenSaverStyle
        if (style == ScreenSaverStyle.OFF) {
            viewModelScope.launch {
                preferencesRepository.setScreenSaverStyle(ScreenSaverStyle.MINIMAL_CLOCK_DRIFT)
            }
        }
        openOverlay(OverlayScreen.ScreenSaver)
    }

    fun wakeScreenSaver() {
        markUserActivity()
        if (_activeOverlay.value is OverlayScreen.ScreenSaver) {
            closeOverlay()
        }
    }

    fun toggleIconFlowingEffect(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setIconFlowingEffectEnabled(enabled)
            showBanner(if (enabled) "App Icon Flowing Effect ON" else "App Icon Flowing Effect OFF")
        }
    }

    fun updateButtonMapping(updated: ButtonMappingEntry) {
        if (updated.keyCode in ProtectedRemoteKeys.protectedKeyCodes) {
            showBanner("Core D-pad and system keys are protected.")
            return
        }
        viewModelScope.launch {
            val current = settings.value.buttonMappings.toMutableList()
            val idx = current.indexOfFirst { it.slotId == updated.slotId }
            if (idx >= 0) current[idx] = updated else current.add(updated)
            preferencesRepository.saveButtonMappings(current)
            showBanner("Saved ${updated.keyName} (${updated.pressLabel()}) -> ${updated.targetLabel.ifBlank { updated.actionType.label }}")
        }
    }

    fun deleteButtonMapping(target: ButtonMappingEntry) {
        viewModelScope.launch {
            val current = settings.value.buttonMappings.filterNot { it.slotId == target.slotId }
            preferencesRepository.saveButtonMappings(current)
            showBanner("Removed ${target.keyName} (${target.pressLabel()})")
        }
    }

    fun resetButtonMappings() {
        viewModelScope.launch {
            preferencesRepository.saveButtonMappings(ProtectedRemoteKeys.defaultRemappableKeys)
            preferencesRepository.setLaunchOnBoot("", "None (Stay on iHome Apple)")
            showBanner("Multi-Press Button mappings & Launch on Boot reset to defaults.")
        }
    }

    // 3-Language Alexa-Style Voice Command Router (Malayalam, Hindi, English)
    fun handleVoiceCommand(rawCommand: String) {
        val text = rawCommand.trim()
        val lower = text.lowercase()
        val locale = settings.value.voiceLocale

        // 1. Instant 3-Language Switching by voice
        when {
            lower.contains("malayalam") && (lower.contains("language") || lower.contains("switch") || lower == "malayalam") ||
                text == "മലയാളം" -> {
                setVoiceLocale(VoiceLocaleOption.MALAYALAM)
                voiceManager.speakFeedback("മലയാളം തിരഞ്ഞെടുത്തു.", VoiceLocaleOption.MALAYALAM)
                return
            }
            lower.contains("hindi") && (lower.contains("language") || lower.contains("switch") || lower == "hindi") ||
                text.contains("हिन्दी") || text.contains("हिंदी") -> {
                setVoiceLocale(VoiceLocaleOption.HINDI)
                voiceManager.speakFeedback("हिन्दी भाषा चुनी गई है।", VoiceLocaleOption.HINDI)
                return
            }
            lower == "english" || (lower.contains("english") && lower.contains("language")) -> {
                setVoiceLocale(VoiceLocaleOption.ENGLISH)
                voiceManager.speakFeedback("English language selected.", VoiceLocaleOption.ENGLISH)
                return
            }
        }

        // 2. Direct Music / Movie / Actor Play Commands (opens YouTube / SmartTube / Netflix search directly!)
        val isPlayRequest = lower.startsWith("play ") || lower.contains("go to play") ||
            lower.contains("relaxing music") || lower.contains("movie") || lower.contains("song") ||
            text.contains("പാട്ട്") || text.contains("സിനിമ") || text.contains("गाना") || text.contains("फिल्म")
        if (isPlayRequest && !lower.contains("video player")) {
            val cleanedQuery = text
                .replace(Regex("(?i)^(hey\\s+ai|alexa|ok\\s+gemini|go\\s+to\\s+play|play|watch)\\s*"), "")
                .trim()
                .ifBlank { text }
            val preferNetflix = lower.contains("netflix")
            launchMediaSearchDirectly(cleanedQuery, preferNetflix)
            voiceManager.speakFeedback(
                when (locale) {
                    VoiceLocaleOption.MALAYALAM -> "$cleanedQuery പ്ലേ ചെയ്യുന്നു"
                    VoiceLocaleOption.HINDI -> "$cleanedQuery चला रहा हूँ"
                    VoiceLocaleOption.ENGLISH -> "Playing $cleanedQuery"
                },
                locale
            )
            return
        }

        when {
            lower.contains("speed") || lower.contains("internet") -> {
                openOverlay(OverlayScreen.SpeedTest)
                voiceManager.speakFeedback("Opening internet speed test", locale)
            }
            lower.contains("gemini") -> {
                openOverlay(OverlayScreen.GeminiFloatingWindow)
                if (lower.contains("feature") || lower.contains("what can")) {
                    askGeminiFloatingWindow("Explain all Google Gemini features available on this smart TV launcher.")
                }
            }
            lower.contains("shizuku") || lower.contains("bloat") || lower.contains("debloat") -> {
                openOverlay(OverlayScreen.Debloater)
                voiceManager.speakFeedback("Opening Shizuku and Bloatware Remover", locale)
            }
            lower.contains("bluetooth") || lower.contains("mobile") || lower.contains("speaker") -> {
                openOverlay(OverlayScreen.MobileControl)
                voiceManager.speakFeedback("Opening Bluetooth and Mobile Remote Hub", locale)
            }
            lower.contains("cinema") || lower.contains("action") -> {
                toggleCinematicMode(true)
                voiceManager.speakFeedback("Cinematic AI mode activated", locale)
            }
            lower.contains("sad") || lower.contains("bass") -> {
                setEdgeSignalMode(EdgeSignalMode.SAD_BASS_DEEP)
                voiceManager.speakFeedback("Deep bass emotional mode activated", locale)
            }
            lower.contains("police") -> {
                setEdgeSignalMode(EdgeSignalMode.POLICE_RED_BLUE)
                voiceManager.speakFeedback("Police red and blue light signal activated", locale)
            }
            lower.contains("romance") || lower.contains("music mode") -> {
                toggleMusicMode(true)
                voiceManager.speakFeedback("Music slow motion lighting mode activated", locale)
            }
            lower.contains("guide") || lower.contains("tutorial") -> {
                openOverlay(OverlayScreen.GuidanceVideo)
                voiceManager.speakFeedback("Opening guidance video", locale)
            }
            lower.contains("subscribe") || lower.contains("channel") || lower.contains("trucker") -> {
                openCreatorChannel()
                voiceManager.speakFeedback("Opening Trucker of Well ROXX channel", locale)
            }
            lower.contains("setting") || text.contains("സെറ്റിംഗ്സ്") || text.contains("सेटिंग") -> {
                openOverlay(OverlayScreen.SideSettings(SettingsSectionTab.DROPDOWN))
                voiceManager.speakFeedback(
                    when (locale) {
                        VoiceLocaleOption.MALAYALAM -> "സെറ്റിംഗ്സ് തുറക്കുന്നു"
                        VoiceLocaleOption.HINDI -> "सेटिंग्स खोल रहा हूँ"
                        VoiceLocaleOption.ENGLISH -> "Opening settings"
                    },
                    locale
                )
            }
            lower.contains("clean") || lower.contains("storage") || lower.contains("ram") ||
                text.contains("ക്ലീൻ") || text.contains("स्टोरेज") -> {
                openOverlay(OverlayScreen.TvCleaner)
                voiceManager.speakFeedback("Opening Clear Storage TV and Performance", locale)
            }
            lower.contains("file") || lower.contains("usb") || text.contains("ഫയൽ") -> {
                openOverlay(OverlayScreen.FileBrowser)
                voiceManager.speakFeedback("Opening file browser", locale)
            }
            lower.contains("video player") || text.contains("വീഡിയോ") -> {
                openOverlay(OverlayScreen.VideoPlayer())
                voiceManager.speakFeedback("Opening video player", locale)
            }
            lower.contains("wallpaper") || text.contains("വാൾപേപ്പർ") -> {
                openOverlay(OverlayScreen.WallpaperPicker)
                voiceManager.speakFeedback("Opening wallpapers", locale)
            }
            lower.contains("ai") || lower.contains("widget") || text.contains("എഐ") -> {
                openOverlay(OverlayScreen.AiStudio)
                voiceManager.speakFeedback("Opening AI studio", locale)
            }
            lower.contains("aptoide") || lower.contains("smarttube") -> {
                openOverlay(OverlayScreen.AppHub)
                voiceManager.speakFeedback("Opening Aptoide and SmartTube hub", locale)
            }
            lower.contains("party") || lower.contains("dj") || lower.contains("dance") -> {
                togglePartyMode(true)
                voiceManager.speakFeedback("Party mode activated", locale)
            }
            lower.contains("screen saver") || lower.contains("screensaver") || lower.contains("sleep") -> {
                startScreenSaverNow()
                voiceManager.speakFeedback("Starting CleanYourTV Screen Saver", locale)
            }
            lower.contains("performance mode") || lower.contains("boost") -> {
                setPerformanceMode(PerformanceMode.PERFORMANCE_MODE)
                voiceManager.speakFeedback("Full Performance Mode enabled", locale)
            }
            lower.contains("safe mode") || lower.contains("low ram") -> {
                setPerformanceMode(PerformanceMode.SAFE_MODE)
                voiceManager.speakFeedback("Safe Mode enabled", locale)
            }
            lower.contains("shortcut") || lower.contains("number key") -> {
                openOverlay(OverlayScreen.NumberShortcuts)
                voiceManager.speakFeedback("Opening Accessibility Number Shortcuts", locale)
            }
            lower.contains("blind") || lower.contains("contrast") -> {
                selectUserProfile(UserProfileMode.BLIND_ASSIST)
            }
            lower.contains("elderly") || lower.contains("grand") -> {
                selectUserProfile(UserProfileMode.ELDERLY)
            }
            lower.contains("button") || lower.contains("remap") -> {
                openOverlay(OverlayScreen.ButtonMapper)
                voiceManager.speakFeedback("Opening button mapper", locale)
            }
            else -> {
                val allApps = _allTvApps.value + _mobileApps.value
                val matched = allApps.firstOrNull { app ->
                    lower.contains(app.label.lowercase()) && app.label.length >= 3
                }
                if (matched != null) {
                    closeOverlay()
                    onTileActivated(matched)
                    voiceManager.speakFeedback(
                        when (locale) {
                            VoiceLocaleOption.MALAYALAM -> "${matched.label} തുറക്കുന്നു"
                            VoiceLocaleOption.HINDI -> "${matched.label} खोल रहा हूँ"
                            VoiceLocaleOption.ENGLISH -> "Opening ${matched.label}"
                        },
                        locale
                    )
                } else {
                    // Send open-ended voice questions directly to Google Gemini Window!
                    openOverlay(OverlayScreen.GeminiFloatingWindow)
                    askGeminiFloatingWindow(text)
                }
            }
        }
    }

    private fun launchMediaSearchDirectly(query: String, preferNetflix: Boolean) {
        val encoded = runCatching { URLEncoder.encode(query, "UTF-8") }.getOrDefault(query)
        val url = if (preferNetflix) {
            "https://www.netflix.com/search?q=$encoded"
        } else {
            "https://www.youtube.com/results?search_query=$encoded"
        }
        val res = appsRepository.openExternalUrl(url)
        if (res.isFailure) {
            openOverlay(OverlayScreen.Search)
        } else {
            closeOverlay()
            showBanner("Searching TV media: $query")
        }
    }

    // AI Studio — Firebase AI Logic (Real Gemini Inference)
    fun generateAiWidget(prompt: String) {
        if (prompt.isBlank()) return
        if (!_networkStatus.value.isConnected) {
            _aiWidgetState.value = AiWidgetGenState.Error("Offline — connect Wi-Fi or Ethernet to generate live Gemini widgets.")
            return
        }
        viewModelScope.launch {
            _aiWidgetState.value = AiWidgetGenState.Loading
            try {
                val widget = aiStudioRepository.generateAiWidget(prompt.trim())
                _aiWidgetState.value = AiWidgetGenState.Success(widget)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI widget generation timed out", e)
                _aiWidgetState.value = AiWidgetGenState.Error("AI widget generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI widget generation failed", e)
                _aiWidgetState.value = AiWidgetGenState.Error(e.localizedMessage ?: "Failed to generate AI widget.")
            }
        }
    }

    fun pinAiWidget(widget: AiWidgetCard?) {
        viewModelScope.launch {
            preferencesRepository.savePinnedAiWidget(widget)
            showBanner(if (widget != null) "Pinned \"${widget.title}\" to Home HUD." else "Removed pinned AI widget.")
        }
    }

    fun generateAiWallpaper(prompt: String) {
        if (prompt.isBlank()) return
        if (!_networkStatus.value.isConnected) {
            _aiWallpaperState.value = AiWallpaperGenState.Error("Offline — connect Wi-Fi or Ethernet to generate AI wallpapers.")
            return
        }
        val lowRam = isLowRamSafeActive()
        viewModelScope.launch {
            _aiWallpaperState.value = AiWallpaperGenState.Loading
            try {
                val file = aiStudioRepository.generateAndCacheWallpaper(prompt.trim(), lowRamSafe = lowRam)
                _aiWallpaperState.value = AiWallpaperGenState.Success(file.absolutePath)
                preferencesRepository.selectWallpaper("custom_ai", customPath = file.absolutePath)
                showBanner("AI Wallpaper generated & applied!")
            } catch (e: TimeoutCancellationException) {
                _aiWallpaperState.value = AiWallpaperGenState.Error("Wallpaper generation timed out after 60s. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiWallpaperState.value = AiWallpaperGenState.Error(e.localizedMessage ?: "AI wallpaper generation failed.")
            }
        }
    }

    // Clear Storage TV & Performance
    fun inspectCache() {
        viewModelScope.launch {
            _cleanerState.value = _cleanerState.value.copy(isScanning = true)
            val bytes = systemMetricsRepository.inspectSafeCacheBytes()
            _memoryInfo.value = systemMetricsRepository.getDeviceMemoryInfo()
            _cleanerState.value = _cleanerState.value.copy(isScanning = false, cacheBytes = bytes)
        }
    }

    fun runTvClean() {
        viewModelScope.launch {
            _cleanerState.value = _cleanerState.value.copy(isCleaning = true)
            delay(350L)
            val perf = storagePerformanceEngine.runFullStorageAndPerformanceBoost()
            val baseReport = systemMetricsRepository.runSafeTvClean()
            val remaining = systemMetricsRepository.inspectSafeCacheBytes()
            _memoryInfo.value = systemMetricsRepository.getDeviceMemoryInfo()
            _storagePerfReport.value = perf
            val combinedMsg = buildString {
                append(baseReport.message)
                if (perf.deletedOldBetaApks > 0) {
                    append(" • Removed ${perf.deletedOldBetaApks} old Beta APK(s).")
                }
                append(" • ${perf.tracedStatus}")
            }
            val finalReport = baseReport.copy(message = combinedMsg)
            _cleanerState.value = TvCleanerUiState(
                isScanning = false,
                isCleaning = false,
                cacheBytes = remaining,
                lastReport = finalReport
            )
            showBanner(combinedMsg)
        }
    }

    fun launchOrGuideExternalApp(status: ExternalIntegrationStatus) {
        if (status.installedPackage != null) {
            val res = appsRepository.launchApp(status.installedPackage)
            if (res.isFailure) {
                showBanner("Could not launch ${status.name}. Try opening its official page.")
            }
        } else {
            val res = appsRepository.openExternalUrl(status.fallbackUrl)
            if (res.isFailure) {
                showBanner("${status.name} not installed. Visit ${status.fallbackUrl} in a TV browser.")
            } else {
                showBanner("Opening official ${status.name} page in browser.")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        liveWallpaperAudioEngine.stop()
        audioBassSceneEngine.releaseDsp()
        audioBeatVisualizerEngine.stop()
        companionServer.stop()
        voiceManager.release()
    }

    private fun buildClockState(clockFormatMode: Int = 0): ClockHudState {
        val now = Date()
        val cal = Calendar.getInstance()
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val greeting = when (hour) {
            in 5..11 -> "GOOD MORNING"
            in 12..16 -> "GOOD AFTERNOON"
            in 17..20 -> "GOOD EVENING"
            else -> "GOOD NIGHT"
        }
        val use24 = when (clockFormatMode) {
            2 -> true
            1 -> false
            else -> android.text.format.DateFormat.is24HourFormat(getApplication())
        }
        val timeFmt = SimpleDateFormat(if (use24) "HH:mm" else "h:mm", Locale.getDefault())
        val amPmFmt = SimpleDateFormat("a", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEEE d MMMM", Locale.getDefault())
        return ClockHudState(
            greeting = greeting,
            timeText = timeFmt.format(now),
            amPmText = if (use24) "" else amPmFmt.format(now).uppercase(Locale.getDefault()),
            dateText = dateFmt.format(now).uppercase(Locale.getDefault())
        )
    }
}
