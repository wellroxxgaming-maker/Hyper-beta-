package com.example.data

import android.view.KeyEvent
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

object CreatorLinks {
    const val GUIDANCE_VIDEO_ID = "SBXaIxqeKCI"
    const val GUIDANCE_VIDEO_URL = "https://youtube.com/watch?v=SBXaIxqeKCI&si=Ucn5Ej0fyiIih8q8"
    const val GUIDANCE_VIDEO_CLEAN_WATCH_URL = "https://youtube.com/watch?v=SBXaIxqeKCI&si=Ucn5Ej0fyiIih8q8"
    const val GUIDANCE_VIDEO_EMBED_URL =
        "https://www.youtube.com/embed/SBXaIxqeKCI?autoplay=1&rel=0&playsinline=1&enablejsapi=1"
    const val CREATOR_CHANNEL_URL = "https://youtube.com/@truckerofwellroxx?si=2JW49bvSAz_I_cQI"
    const val CREATOR_CHANNEL_HANDLE = "@truckerofwellroxx"
    const val CREATOR_CHANNEL_LABEL = "Trucker of Well ROXX"
    const val BUILDER_NAME = "WELL ROXX GAMING"
    const val CHROME_VIDEO_UPLOAD_URL = "https://studio.youtube.com/channel/UC/videos/upload"
    const val DEFAULT_BETA_ACCESS_CODE = "@423"
}

enum class UserProfileMode(
    val displayName: String,
    val subtitle: String,
    val defaultBlindVoiceOn: Boolean,
    val defaultHighContrastBw: Boolean = true,
    val defaultPartyLighting: Boolean = false,
    val defaultAiActive: Boolean = false
) {
    BLIND_ASSIST(
        displayName = "Blind / Low-Vision",
        subtitle = "Single-click voice readout + B&W high contrast, solid black focus box & AI active",
        defaultBlindVoiceOn = true,
        defaultHighContrastBw = true,
        defaultPartyLighting = false,
        defaultAiActive = true
    ),
    NORMAL(
        displayName = "Normal User",
        subtitle = "Clean Black & White sleek TV layout with quiet navigation",
        defaultBlindVoiceOn = false,
        defaultHighContrastBw = true,
        defaultPartyLighting = false,
        defaultAiActive = false
    ),
    ELDERLY(
        displayName = "Elderly / Grandparents",
        subtitle = "Larger B&W high-contrast text, clear voice engine & AI helper ON",
        defaultBlindVoiceOn = true,
        defaultHighContrastBw = true,
        defaultPartyLighting = false,
        defaultAiActive = true
    ),
    PARTY_DJ(
        displayName = "Party / DJ Vibe",
        subtitle = "Activates 1cm breathing edge lighting & music-reactive TV party mode",
        defaultBlindVoiceOn = false,
        defaultHighContrastBw = true,
        defaultPartyLighting = true,
        defaultAiActive = false
    )
}

enum class ColorContrastMode(val label: String) {
    STANDARD("Standard Frosted"),
    HIGH_CONTRAST("High Contrast"),
    BLIND_BW("Black & White (Default)")
}

enum class AppDestructionAnimation(val label: String, val subtitle: String) {
    OFF("Off (Instant Launch)", "Open apps immediately without dissolve animation"),
    PARTICLE_DISSOLVE("Crumble Particle Dissolve", "Tile dissolves into floating monochrome dust sparks"),
    GLASS_SHATTER("Crystal Shatter Burst", "Tile splits into crisp geometric shards before launch")
}

enum class VideoEncodePreset(val label: String, val detail: String, val targetBitrateKbps: Int) {
    TV_1080P("1080p Full HD TV", "Crisp living-room MP4 container remux", 6000),
    BOX_720P("720p TV Box Fast", "Balanced compatibility for arm7/arm64 boxes", 3200),
    LOW_RAM_480P("480p Low-RAM Safe", "Lightweight shareable output for 1–2 GB boxes", 1400)
}

data class VideoEncoderUiState(
    val selectedUri: String? = null,
    val selectedTitle: String = "No video selected",
    val durationSec: Long = 0L,
    val resolutionText: String = "--",
    val preset: VideoEncodePreset = VideoEncodePreset.TV_1080P,
    val includeAudio: Boolean = true,
    val isEncoding: Boolean = false,
    val progress: Float = 0f,
    val lastOutputPath: String? = null,
    val statusMessage: String = "Background 4K/MP4 video engine ready."
)

enum class BuiltInTileAction {
    NONE,
    SMARTTUBE_CINEMA,
    BUTTON_MAPPER,
    FILE_BROWSER,
    VIDEO_PLAYER,
    TV_CLEANER,
    APP_HUB,
    WALLPAPERS,
    VOICE_SEARCH,
    DEBLOATER,
    MOBILE_CONTROL
}

data class LauncherAppItem(
    val id: String,
    val packageName: String,
    val label: String,
    val isTvApp: Boolean,
    val isBuiltInUtility: Boolean = false,
    val builtInAction: BuiltInTileAction = BuiltInTileAction.NONE,
    val accentColor: Long = 0xFFFFFFFF,
    val secondaryColor: Long = 0xFF141414,
    val subtitle: String = ""
)

enum class WallpaperCategory(val displayName: String) {
    DYNAMIC("Default & Dynamic"),
    LIVE_MOTION("4K Live Motion + Sound"),
    AMBIENT_GLASS("CleanYourTV Glass"),
    CHRISTMAS("Christmas"),
    FAMILY("Family"),
    CUSTOM_AI("AI & Custom")
}

enum class AmbientSoundProfile(val label: String) {
    NONE("Silent"),
    ALPINE_WIND("Alpine Breeze"),
    HEARTH_CRACKLE("Fireplace Crackling"),
    NIGHT_LOFI("Midnight Ambient Hum"),
    PRISM_SYNTH("Neon Prism Drone")
}

data class WallpaperPreset(
    val id: String,
    val title: String,
    val category: WallpaperCategory,
    @DrawableRes val drawableRes: Int? = null,
    val gradientStart: Long = 0xFF111111,
    val gradientMid: Long = 0xFF080808,
    val gradientEnd: Long = 0xFF000000,
    val accentHex: Long = 0xFFFFFFFF,
    val isDynamicOnly: Boolean = false,
    val isLiveAnimated: Boolean = false,
    val soundProfile: AmbientSoundProfile = AmbientSoundProfile.NONE
)

object CleanYourTvWallpapers {
    const val ID_DEFAULT = "dynamic_focus"
    const val ID_REMOVED = "removed_bw_obsidian"

    val all: List<WallpaperPreset> = listOf(
        WallpaperPreset(
            id = ID_DEFAULT,
            title = "Default B&W Dynamic Focus",
            category = WallpaperCategory.DYNAMIC,
            gradientStart = 0xFF1A1A1A,
            gradientMid = 0xFF0B0B0B,
            gradientEnd = 0xFF000000,
            accentHex = 0xFFFFFFFF,
            isDynamicOnly = true
        ),
        WallpaperPreset(
            id = ID_REMOVED,
            title = "No Wallpaper (Pure Black)",
            category = WallpaperCategory.DYNAMIC,
            gradientStart = 0xFF000000,
            gradientMid = 0xFF000000,
            gradientEnd = 0xFF000000,
            accentHex = 0xFFE5E5E5,
            isDynamicOnly = false
        ),
        WallpaperPreset(
            id = "live_alps_breeze",
            title = "4K Live Alps Breeze (Audio)",
            category = WallpaperCategory.LIVE_MOTION,
            drawableRes = R.drawable.img_wall_alps_glass_1796629521963,
            accentHex = 0xFF0EA5E9,
            isLiveAnimated = true,
            soundProfile = AmbientSoundProfile.ALPINE_WIND
        ),
        WallpaperPreset(
            id = "live_christmas_hearth",
            title = "4K Live Fireplace Hearth (Audio)",
            category = WallpaperCategory.LIVE_MOTION,
            drawableRes = R.drawable.img_wall_christmas_hearth_1796629521607,
            accentHex = 0xFFF59E0B,
            isLiveAnimated = true,
            soundProfile = AmbientSoundProfile.HEARTH_CRACKLE
        ),
        WallpaperPreset(
            id = "live_starry_night",
            title = "4K Live Starry Night (Audio)",
            category = WallpaperCategory.LIVE_MOTION,
            drawableRes = R.drawable.img_wall_family_night_1796629521743,
            accentHex = 0xFF38BDF8,
            isLiveAnimated = true,
            soundProfile = AmbientSoundProfile.NIGHT_LOFI
        ),
        WallpaperPreset(
            id = "live_prism_wave",
            title = "4K Live Prism Aurora (Audio)",
            category = WallpaperCategory.LIVE_MOTION,
            gradientStart = 0xFF1D4ED8,
            gradientMid = 0xFF312E81,
            gradientEnd = 0xFF040712,
            accentHex = 0xFF6366F1,
            isLiveAnimated = true,
            soundProfile = AmbientSoundProfile.PRISM_SYNTH
        ),
        WallpaperPreset(
            id = "alps_switzerland",
            title = "01 Alps Switzerland",
            category = WallpaperCategory.AMBIENT_GLASS,
            drawableRes = R.drawable.img_wall_alps_glass_1796629521963,
            accentHex = 0xFF0284C7
        ),
        WallpaperPreset(
            id = "emerald_lake",
            title = "04 Emerald Lake",
            category = WallpaperCategory.AMBIENT_GLASS,
            drawableRes = R.drawable.img_wall_emerald_lake_1796629522294,
            accentHex = 0xFF0D9488
        ),
        WallpaperPreset(
            id = "alpine_waterscape",
            title = "06 Alpine Waterscape",
            category = WallpaperCategory.AMBIENT_GLASS,
            gradientStart = 0xFF134E4A,
            gradientMid = 0xFF0F2933,
            gradientEnd = 0xFF071318,
            accentHex = 0xFF14B8A6
        ),
        WallpaperPreset(
            id = "mount_baker",
            title = "07 Mount Baker Autumn",
            category = WallpaperCategory.AMBIENT_GLASS,
            gradientStart = 0xFF9A3412,
            gradientMid = 0xFF451A03,
            gradientEnd = 0xFF120A05,
            accentHex = 0xFFEA580C
        ),
        WallpaperPreset(
            id = "christmas_fireplace",
            title = "02 Christmas Fireplace",
            category = WallpaperCategory.CHRISTMAS,
            drawableRes = R.drawable.img_wall_christmas_hearth_1796629521607,
            accentHex = 0xFFD97706
        ),
        WallpaperPreset(
            id = "christmas_presents",
            title = "03 Tree & Presents",
            category = WallpaperCategory.CHRISTMAS,
            gradientStart = 0xFF991B1B,
            gradientMid = 0xFF3F0D12,
            gradientEnd = 0xFF120608,
            accentHex = 0xFFDC2626
        ),
        WallpaperPreset(
            id = "christmas_market",
            title = "04 Christmas Market",
            category = WallpaperCategory.CHRISTMAS,
            gradientStart = 0xFF78350F,
            gradientMid = 0xFF1E1B2E,
            gradientEnd = 0xFF090B14,
            accentHex = 0xFFF59E0B
        ),
        WallpaperPreset(
            id = "family_evening",
            title = "Family Evening Glow",
            category = WallpaperCategory.FAMILY,
            gradientStart = 0xFF7C2D12,
            gradientMid = 0xFF230E07,
            gradientEnd = 0xFF090504,
            accentHex = 0xFFEA580C
        ),
        WallpaperPreset(
            id = "family_morning",
            title = "Family Morning Gold",
            category = WallpaperCategory.FAMILY,
            gradientStart = 0xFF713F12,
            gradientMid = 0xFF1C1608,
            gradientEnd = 0xFF090804,
            accentHex = 0xFFEAB308
        ),
        WallpaperPreset(
            id = "family_night",
            title = "Family Starry Night",
            category = WallpaperCategory.FAMILY,
            drawableRes = R.drawable.img_wall_family_night_1796629521743,
            accentHex = 0xFF38BDF8
        )
    )

    fun findById(id: String): WallpaperPreset =
        all.firstOrNull { it.id == id } ?: all.first()

    fun hasVisualWallpaper(selectedWallpaperId: String, customWallpaperPath: String?, liveVideoWallpaperUri: String?): Boolean {
        if (selectedWallpaperId == ID_REMOVED) return false
        if (selectedWallpaperId == "custom_ai" && !customWallpaperPath.isNullOrBlank()) return true
        if (selectedWallpaperId == "custom_live_video" && !liveVideoWallpaperUri.isNullOrBlank()) return true
        return selectedWallpaperId != ID_DEFAULT
    }
}

enum class EdgeLightingStyle(val label: String) {
    PARTY_BREATHING("Party 1cm Breathing Fade"),
    DYNAMIC_FOCUS("Follow Focused App"),
    COLOR_LOOP("Prism Color Loop"),
    CYBER_CYAN("Ice Cyan Underglow"),
    AUDIO_PULSE("Party / DJ Music Reactive"),
    RAINBOW_CUSTOM("Custom Rainbow Color")
}

enum class EdgeSignalMode(val label: String, val subtitle: String) {
    NONE("No Special Signal", "Standard edge lighting state"),
    MUSIC_RGB("Music RGB Pulse", "Vibrant full-spectrum RGB music signal"),
    POLICE_RED_BLUE("Police Red & Blue Signal", "High-visibility alternating red and blue edge flash"),
    ROMANCE_SLOW_MOTION("Romance Slow-Motion AI", "AI soft slow-breathing romantic glow & gentle contrast"),
    CINEMA_ACTION_IMPACT("Cinema Action Impact", "High-energy motion impact flashes for action scenes"),
    SAD_BASS_DEEP("Emotional / Sad Deep Bass", "Calm deep-blue breathing border with boosted TV bass")
}

enum class VoiceLocaleOption(val tag: String, val label: String, val shortCode: String) {
    ENGLISH("en-US", "English (US)", "EN"),
    MALAYALAM("ml-IN", "മലയാളം (Malayalam)", "ML"),
    HINDI("hi-IN", "हिन्दी (Hindi)", "HI")
}

enum class MappedActionType(val label: String) {
    NONE("Unassigned"),
    OPEN_SMARTTUBE_CINEMA("Open Inbuilt SmartTube Cinema"),
    OPEN_SEARCH("Open Search & Mobile Apps"),
    OPEN_VOICE("Open Voice Engine"),
    OPEN_AI_STUDIO("Open AI Studio"),
    OPEN_SETTINGS("Open Settings"),
    OPEN_VIDEO_PLAYER("Open Built-In Video Player"),
    OPEN_FILE_BROWSER("Open File Browser"),
    OPEN_TV_CLEANER("Open Clear Storage & Performance"),
    OPEN_APP_HUB("Open Aptoide & SmartTube"),
    OPEN_GUIDANCE_VIDEO("Open Guidance Video"),
    TOGGLE_CINEMA_AI("Toggle AI Cinema Lighting & Bass"),
    TOGGLE_SLOW_MOTION("Toggle SmartTube Slow-Motion"),
    TRIGGER_VEHICLE_CRASH_FX("Test Car-Crash Shake & Action FX"),
    LAUNCH_APP("Launch Installed App")
}

data class ButtonMappingEntry(
    val keyCode: Int,
    val keyName: String,
    val pressCount: Int = 1, // 1 = Single Press, 2 = Double Press, 3 = Triple Press
    val actionType: MappedActionType = MappedActionType.NONE,
    val targetPackage: String = "",
    val targetLabel: String = ""
) {
    val slotId: String get() = "${keyCode}_x${pressCount.coerceIn(1, 3)}"

    fun pressLabel(): String = when (pressCount.coerceIn(1, 3)) {
        1 -> "1x Single Press"
        2 -> "2x Double Press"
        else -> "3x Triple Press"
    }
}

object ProtectedRemoteKeys {
    const val REMAPPER_SCHEMA_VERSION = 2

    val protectedKeyCodes: Set<Int> = setOf(
        KeyEvent.KEYCODE_DPAD_UP,
        KeyEvent.KEYCODE_DPAD_DOWN,
        KeyEvent.KEYCODE_DPAD_LEFT,
        KeyEvent.KEYCODE_DPAD_RIGHT,
        KeyEvent.KEYCODE_DPAD_CENTER,
        KeyEvent.KEYCODE_ENTER,
        KeyEvent.KEYCODE_NUMPAD_ENTER,
        KeyEvent.KEYCODE_BACK,
        KeyEvent.KEYCODE_HOME,
        KeyEvent.KEYCODE_VOLUME_UP,
        KeyEvent.KEYCODE_VOLUME_DOWN,
        KeyEvent.KEYCODE_VOLUME_MUTE,
        KeyEvent.KEYCODE_POWER
    )

    val defaultRemappableKeys: List<ButtonMappingEntry> = listOf(
        ButtonMappingEntry(KeyEvent.KEYCODE_MENU, "MENU Key", pressCount = 1, actionType = MappedActionType.OPEN_SETTINGS),
        ButtonMappingEntry(KeyEvent.KEYCODE_MENU, "MENU Key", pressCount = 2, actionType = MappedActionType.OPEN_SMARTTUBE_CINEMA),
        ButtonMappingEntry(KeyEvent.KEYCODE_SEARCH, "SEARCH / Mic Key", pressCount = 1, actionType = MappedActionType.OPEN_VOICE),
        ButtonMappingEntry(KeyEvent.KEYCODE_INFO, "INFO Key", pressCount = 1, actionType = MappedActionType.TOGGLE_CINEMA_AI),
        ButtonMappingEntry(KeyEvent.KEYCODE_PROG_RED, "RED Button", pressCount = 1, actionType = MappedActionType.OPEN_SMARTTUBE_CINEMA),
        ButtonMappingEntry(KeyEvent.KEYCODE_PROG_RED, "RED Button", pressCount = 2, actionType = MappedActionType.TRIGGER_VEHICLE_CRASH_FX),
        ButtonMappingEntry(KeyEvent.KEYCODE_PROG_GREEN, "GREEN Button", pressCount = 1, actionType = MappedActionType.TOGGLE_SLOW_MOTION),
        ButtonMappingEntry(KeyEvent.KEYCODE_PROG_YELLOW, "YELLOW Button", pressCount = 1, actionType = MappedActionType.OPEN_VIDEO_PLAYER),
        ButtonMappingEntry(KeyEvent.KEYCODE_PROG_BLUE, "BLUE Button", pressCount = 1, actionType = MappedActionType.OPEN_AI_STUDIO),
        ButtonMappingEntry(KeyEvent.KEYCODE_BUTTON_X, "Gamepad X", pressCount = 1, actionType = MappedActionType.OPEN_SEARCH),
        ButtonMappingEntry(KeyEvent.KEYCODE_BUTTON_Y, "Gamepad Y", pressCount = 1, actionType = MappedActionType.OPEN_VOICE)
    )
}

enum class CinemaSceneType(
    val label: String,
    val badge: String,
    val accentHex: Long,
    val secondaryHex: Long,
    val recommendedSlowMoRate: Float,
    val shakeIntensity: Float
) {
    AUTO_STANDARD(
        label = "Cinema Room Surround",
        badge = "CINEMA AI",
        accentHex = 0xFF38BDF8,
        secondaryHex = 0xFF1D4ED8,
        recommendedSlowMoRate = 1.0f,
        shakeIntensity = 0f
    ),
    ROMANTIC_SLOW_MO(
        label = "Romantic Slow-Motion Scene",
        badge = "ROMANCE • 0.75x SLOW-MO",
        accentHex = 0xFFF43F5E,
        secondaryHex = 0xFFF59E0B,
        recommendedSlowMoRate = 0.75f,
        shakeIntensity = 0f
    ),
    ACTION_KILLING(
        label = "Action / Thriller Fight Scene",
        badge = "ACTION • DEEP BASS",
        accentHex = 0xFFEF4444,
        secondaryHex = 0xFF991B1B,
        recommendedSlowMoRate = 0.85f,
        shakeIntensity = 0.42f
    ),
    VEHICLE_CRASH_FLIP(
        label = "Vehicle Flip / Crash Impact",
        badge = "CRASH SHAKE • MAX BASS",
        accentHex = 0xFFFF5722,
        secondaryHex = 0xFFFACC15,
        recommendedSlowMoRate = 0.75f,
        shakeIntensity = 1.0f
    ),
    DRAMATIC_BASS(
        label = "Emotional / Deep Room Bass",
        badge = "DEEP ROOM BASS",
        accentHex = 0xFF6366F1,
        secondaryHex = 0xFF0EA5E9,
        recommendedSlowMoRate = 1.0f,
        shakeIntensity = 0.12f
    )
}

data class CinemaImmersionState(
    val activeScene: CinemaSceneType = CinemaSceneType.AUTO_STANDARD,
    val detectedAppLabel: String = "iHome Apple",
    val detectedMediaTitle: String = "",
    val slowMotionRate: Float = 1.0f,
    val liveShakeIntensity: Float = 0f,
    val liveBassLevel: Float = 0f,
    val aiAnalysisNote: String = "AI Cinema Engine ready — auto-detects Romance, Action, Killing & Vehicle Crash scenes.",
    val isAnalyzingWithGemini: Boolean = false
)

data class AiWidgetCard(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val accentHex: Long,
    val lines: List<String>
)

data class ClimateWeatherState(
    val isLoaded: Boolean = false,
    val temperatureC: Int? = null,
    val conditionLabel: String = "Climate",
    val cityLabel: String = "Living Room",
    val humidityPercent: Int? = null
)

data class ChannelVideoAlert(
    val videoId: String,
    val title: String,
    val url: String,
    val isShort: Boolean,
    val publishedLabel: String
)

data class SpeedTestState(
    val isRunning: Boolean = false,
    val phaseLabel: String = "Ready",
    val progress: Float = 0f,
    val liveMbps: Float = 0f,
    val downloadMbps: Float? = null,
    val pingMs: Int? = null,
    val jitterMs: Int? = null,
    val serverLabel: String = "Cloudflare Edge",
    val errorMessage: String? = null
)

data class LauncherSettingsState(
    val onboardingCompleted: Boolean = false,
    val guidanceVideoShownOnce: Boolean = false,
    val betaUnlockedOnce: Boolean = false,
    val betaLockEnabled: Boolean = true,
    val betaPasswordHash: String = "",
    val betaPasswordSalt: String = "",
    val userProfile: UserProfileMode = UserProfileMode.NORMAL,
    val blindVoiceReadoutEnabled: Boolean = false,
    val aiAssistantActive: Boolean = true,
    val partyModeEnabled: Boolean = false,
    val motionDetectionEnabled: Boolean = false,
    val cinematicModeEnabled: Boolean = false,
    val musicModeEnabled: Boolean = false,
    val bluetoothSpeakerAlwaysOn: Boolean = true,
    val edgeSignalMode: EdgeSignalMode = EdgeSignalMode.NONE,
    val blackAndWhiteThemeEnabled: Boolean = true,
    val destructionAnimation: AppDestructionAnimation = AppDestructionAnimation.PARTICLE_DISSOLVE,
    val showPartyModeSwitchHud: Boolean = true,
    val showClimateWidget: Boolean = true,
    val showGeminiWidget: Boolean = true,
    val showCinematicMusicSwitches: Boolean = true,
    val colorContrastMode: ColorContrastMode = ColorContrastMode.BLIND_BW,
    val contrastBoost: Float = 1.0f,
    val autoColorAdjustEnabled: Boolean = true,
    val rainbowHueDegrees: Float = 195f,
    val dockColumns: Int = 4,
    val dockOpacityPercent: Int = 70,
    val clockFormatMode: Int = 0, // 0 = System, 1 = 12-hour, 2 = 24-hour
    val selectedWallpaperId: String = CleanYourTvWallpapers.ID_DEFAULT,
    val customWallpaperPath: String? = null,
    val liveVideoWallpaperUri: String? = null,
    val liveWallpaperSoundEnabled: Boolean = false,
    val liveWallpaperVolume: Float = 0.45f,
    val dynamicFocusShiftEnabled: Boolean = true,
    val customIconColorLoopEnabled: Boolean = false,
    val edgeLightingEnabled: Boolean = false,
    val crossAppEdgeOverlayEnabled: Boolean = false,
    val edgeLightingStyle: EdgeLightingStyle = EdgeLightingStyle.PARTY_BREATHING,
    val voiceLocale: VoiceLocaleOption = VoiceLocaleOption.ENGLISH,
    val launchOnBootPackage: String = "",
    val launchOnBootLabel: String = "None (Stay on iHome Apple)",
    val lowRamModeOverride: Boolean = false,
    val performanceMode: PerformanceMode = PerformanceMode.PERFORMANCE_MODE,
    val screenSaverStyle: ScreenSaverStyle = ScreenSaverStyle.MINIMAL_CLOCK_DRIFT,
    val screenSaverTimeoutSec: Int = 180,
    val iconFlowingEffectEnabled: Boolean = true,
    val showClockHudCard: Boolean = true,
    val showLaunchOnBootCard: Boolean = false,
    val showSpeedTestHud: Boolean = true,
    val showFloatingQuickActions: Boolean = false,
    val lastNotifiedVideoId: String = "",
    val resolvedChannelId: String = "",
    val hiddenDockAppIds: Set<String> = emptySet(),
    val dockOrderIds: List<String> = emptyList(),
    val cinemaAiAutoEnabled: Boolean = true,
    val cinemaBassPercent: Int = 82,
    val cinemaSurroundPercent: Int = 85,
    val cinemaStereoBalance: Float = 0f, // -1.0 (Left) .. 0.0 (Center) .. +1.0 (Right)
    val cinemaAutoSlowMoEnabled: Boolean = true,
    val cinemaCrashShakeEnabled: Boolean = true,
    val buttonMappings: List<ButtonMappingEntry> = ProtectedRemoteKeys.defaultRemappableKeys,
    val numberShortcuts: List<NumberShortcutEntry> = NumberShortcutDefaults.defaultList,
    val pinnedAiWidget: AiWidgetCard? = null
)

data class NetworkStatus(
    val isConnected: Boolean = false,
    val transportLabel: String = "Wi-Fi",
    val detail: String = "Ready"
)

data class DeviceMemoryInfo(
    val availableRamMb: Long = 0L,
    val totalRamMb: Long = 0L,
    val isLowRamDevice: Boolean = false,
    val availableStorageMb: Long = 0L,
    val totalStorageMb: Long = 0L,
    val abiSummary: String = ""
)

data class ExternalIntegrationStatus(
    val id: String,
    val name: String,
    val tagline: String,
    val installedPackage: String?,
    val fallbackUrl: String,
    val accentColor: Color
)

enum class SettingsSectionTab {
    DROPDOWN,
    LAUNCHER_SETTINGS,
    MODULE_CARDS,
    EDIT_DOCK,
    REORDER_APPS,
    LIGHT_PARTY_CONTROL
}

data class TvOffReminder(
    val id: String,
    val label: String,
    val hour24: Int,
    val minute: Int,
    val turnOffTvNotification: Boolean = true,
    val enabled: Boolean = true,
    val triggeredTodayKey: String = ""
) {
    fun formattedTime(): String {
        val h12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val amPm = if (hour24 < 12) "AM" else "PM"
        return String.format(java.util.Locale.US, "%02d:%02d %s", h12, minute, amPm)
    }
}

data class TvUpdateNotice(
    val versionName: String,
    val message: String,
    val wirelessDebugPort: Int = 5555,
    val receivedAtMillis: Long = System.currentTimeMillis()
)

data class CompanionBridgeState(
    val isServerRunning: Boolean = false,
    val tvIpAddress: String = "Checking Wi-Fi…",
    val port: Int = 42399,
    val pairingCode: String = "423819",
    val connectedPhoneName: String = "Waiting for Companion App",
    val bluetoothVoiceReady: Boolean = false,
    val lastCommandSummary: String = "Ready for Wi-Fi / Bluetooth voice, reminders & updates",
    val activeUpdateNotice: TvUpdateNotice? = null
)

enum class PerformanceMode(val label: String, val subtitle: String) {
    PERFORMANCE_MODE(
        label = "Performance Mode (Full FX)",
        subtitle = "Forces full 60fps animations, icon flowing shimmer & live party lighting even on 1–2 GB TV boxes"
    ),
    SAFE_MODE(
        label = "Safe Mode (Low-RAM)",
        subtitle = "Reduces background effects and memory footprint for ultra-lightweight stability"
    ),
    AUTO(
        label = "Auto (Hardware Guided)",
        subtitle = "Automatically adjusts based on available TV box RAM"
    )
}

enum class ScreenSaverStyle(val label: String, val subtitle: String) {
    OFF("Off", "Disable idle TV screen saver"),
    MINIMAL_CLOCK_DRIFT("CleanYourTV OLED Clock", "Floating large monochrome clock & date that prevents screen burn-in"),
    AMBIENT_GLASS_GALLERY("Ambient Artwork Drift", "Slow cinematic pan across CleanYourTV curated gallery with clock"),
    MONOCHROME_WAVE_FLOW("Monochrome Wave Flow", "Minimalist flowing monochrome light ribbons with live time")
}

enum class NumberShortcutAction(val label: String) {
    YOUTUBE_SEARCH("YouTube / SmartTube Channel"),
    OPEN_APP("Open Installed App"),
    OPEN_GEMINI("Open Google Gemini AI"),
    READ_STATUS("Speak Time & Climate Aloud"),
    TOGGLE_PARTY("Toggle Party Edge Light"),
    START_SCREENSAVER("Start CleanYourTV Screen Saver")
}

data class NumberShortcutEntry(
    val code: String,
    val label: String,
    val actionType: NumberShortcutAction,
    val targetValue: String = ""
)

object NumberShortcutDefaults {
    val defaultList: List<NumberShortcutEntry> = listOf(
        NumberShortcutEntry(
            code = "1",
            label = "Malayalam Live News",
            actionType = NumberShortcutAction.YOUTUBE_SEARCH,
            targetValue = "Malayalam Live News 24 Asianet"
        ),
        NumberShortcutEntry(
            code = "2",
            label = "Live Music & Malayalam Hits",
            actionType = NumberShortcutAction.YOUTUBE_SEARCH,
            targetValue = "Malayalam latest hit songs live"
        ),
        NumberShortcutEntry(
            code = "3",
            label = "Trucker of Well ROXX Channel",
            actionType = NumberShortcutAction.YOUTUBE_SEARCH,
            targetValue = "Trucker of Well ROXX"
        ),
        NumberShortcutEntry(
            code = "00",
            label = "Google Gemini TV Assistant",
            actionType = NumberShortcutAction.OPEN_GEMINI,
            targetValue = ""
        ),
        NumberShortcutEntry(
            code = "0",
            label = "Speak Time & Climate (Blind Assist)",
            actionType = NumberShortcutAction.READ_STATUS,
            targetValue = ""
        ),
        NumberShortcutEntry(
            code = "9",
            label = "CleanYourTV Screen Saver",
            actionType = NumberShortcutAction.START_SCREENSAVER,
            targetValue = ""
        )
    )
}

sealed interface OverlayScreen {
    data object None : OverlayScreen
    data class BetaLock(val isChangePasswordFlow: Boolean = false) : OverlayScreen
    data object Onboarding : OverlayScreen
    data object GuidanceVideo : OverlayScreen
    data class SideSettings(val initialSection: SettingsSectionTab = SettingsSectionTab.DROPDOWN) : OverlayScreen
    data object SpeedTest : OverlayScreen
    data object Search : OverlayScreen
    data object AiStudio : OverlayScreen
    data object VoiceAssistant : OverlayScreen
    data object ButtonMapper : OverlayScreen
    data class VideoPlayer(val uriString: String? = null, val title: String = "Built-In Video Player") : OverlayScreen
    data class SmartTubePlayer(
        val videoId: String = CreatorLinks.GUIDANCE_VIDEO_ID,
        val title: String = "iHome Apple SmartTube Player",
        val isGuidanceFlow: Boolean = false
    ) : OverlayScreen
    data class SmartTubeCinema(
        val initialQuery: String = "",
        val initialVideoId: String = ""
    ) : OverlayScreen
    data object FileBrowser : OverlayScreen
    data object TvCleaner : OverlayScreen
    data object AppHub : OverlayScreen
    data object WallpaperPicker : OverlayScreen
    data object Debloater : OverlayScreen
    data object MobileControl : OverlayScreen
    data object PhoneCompanionMode : OverlayScreen
    data object GeminiFloatingWindow : OverlayScreen
    data object ScreenSaver : OverlayScreen
    data object NumberShortcuts : OverlayScreen
}
