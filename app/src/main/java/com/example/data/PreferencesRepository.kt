package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ihome_apple_tv_prefs"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val GUIDANCE_SHOWN_ONCE = booleanPreferencesKey("guidance_video_shown_once")
        val BETA_UNLOCKED_ONCE = booleanPreferencesKey("beta_unlocked_once")
        val BETA_LOCK_ENABLED = booleanPreferencesKey("beta_lock_enabled")
        val BETA_PASSWORD_HASH = stringPreferencesKey("beta_password_hash")
        val BETA_PASSWORD_SALT = stringPreferencesKey("beta_password_salt")
        val USER_PROFILE = stringPreferencesKey("user_profile")
        val BLIND_VOICE_READOUT = booleanPreferencesKey("blind_voice_readout")
        val AI_ASSISTANT_ACTIVE = booleanPreferencesKey("ai_assistant_active")
        val PARTY_MODE_ENABLED = booleanPreferencesKey("party_mode_enabled")
        val MOTION_DETECTION_ENABLED = booleanPreferencesKey("motion_detection_enabled")
        val CINEMATIC_MODE_ENABLED = booleanPreferencesKey("cinematic_mode_enabled")
        val MUSIC_MODE_ENABLED = booleanPreferencesKey("music_mode_enabled")
        val BT_SPEAKER_ALWAYS_ON = booleanPreferencesKey("bt_speaker_always_on")
        val EDGE_SIGNAL_MODE = stringPreferencesKey("edge_signal_mode")
        val BW_THEME_ENABLED = booleanPreferencesKey("bw_theme_enabled")
        val DESTRUCTION_ANIMATION = stringPreferencesKey("destruction_animation")
        val SHOW_PARTY_SWITCH_HUD = booleanPreferencesKey("show_party_switch_hud")
        val SHOW_CLIMATE_WIDGET = booleanPreferencesKey("show_climate_widget")
        val SHOW_GEMINI_WIDGET = booleanPreferencesKey("show_gemini_widget")
        val SHOW_CINEMA_MUSIC_SWITCHES = booleanPreferencesKey("show_cinema_music_switches")
        val LAST_NOTIFIED_VIDEO_ID = stringPreferencesKey("last_notified_video_id")
        val RESOLVED_CHANNEL_ID = stringPreferencesKey("resolved_channel_id")
        val COLOR_CONTRAST_MODE = stringPreferencesKey("color_contrast_mode")
        val CONTRAST_BOOST = floatPreferencesKey("contrast_boost")
        val AUTO_COLOR_ADJUST = booleanPreferencesKey("auto_color_adjust")
        val RAINBOW_HUE_DEGREES = floatPreferencesKey("rainbow_hue_degrees")
        val WALLPAPER_ID = stringPreferencesKey("wallpaper_id")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val LIVE_VIDEO_WALLPAPER_URI = stringPreferencesKey("live_video_wallpaper_uri")
        val LIVE_WALLPAPER_SOUND_ENABLED = booleanPreferencesKey("live_wallpaper_sound_enabled")
        val LIVE_WALLPAPER_VOLUME = floatPreferencesKey("live_wallpaper_volume")
        val DYNAMIC_FOCUS_SHIFT = booleanPreferencesKey("dynamic_focus_shift")
        val ICON_COLOR_LOOP = booleanPreferencesKey("icon_color_loop")
        val EDGE_LIGHTING_ENABLED = booleanPreferencesKey("edge_lighting_enabled")
        val CROSS_APP_EDGE_OVERLAY = booleanPreferencesKey("cross_app_edge_overlay")
        val EDGE_LIGHTING_STYLE = stringPreferencesKey("edge_lighting_style")
        val VOICE_LOCALE = stringPreferencesKey("voice_locale")
        val BOOT_PACKAGE = stringPreferencesKey("boot_package")
        val BOOT_LABEL = stringPreferencesKey("boot_label")
        val LOW_RAM_OVERRIDE = booleanPreferencesKey("low_ram_override")
        val PERFORMANCE_MODE = stringPreferencesKey("performance_mode")
        val SCREENSAVER_STYLE = stringPreferencesKey("screensaver_style")
        val SCREENSAVER_TIMEOUT_SEC = intPreferencesKey("screensaver_timeout_sec")
        val ICON_FLOWING_EFFECT = booleanPreferencesKey("icon_flowing_effect")
        val SHOW_CLOCK_HUD = booleanPreferencesKey("show_clock_hud")
        val SHOW_BOOT_CARD = booleanPreferencesKey("show_boot_card")
        val SHOW_SPEEDTEST_HUD = booleanPreferencesKey("show_speedtest_hud")
        val SHOW_FLOATING_QUICK = booleanPreferencesKey("show_floating_quick")
        val DOCK_COLUMNS = intPreferencesKey("dock_columns")
        val DOCK_OPACITY_PERCENT = intPreferencesKey("dock_opacity_percent")
        val CLOCK_FORMAT_MODE = intPreferencesKey("clock_format_mode")
        val HIDDEN_DOCK_IDS = stringPreferencesKey("hidden_dock_ids")
        val DOCK_ORDER_IDS = stringPreferencesKey("dock_order_ids")
        val CINEMA_AI_AUTO = booleanPreferencesKey("cinema_ai_auto")
        val CINEMA_BASS_PERCENT = intPreferencesKey("cinema_bass_percent")
        val CINEMA_SURROUND_PERCENT = intPreferencesKey("cinema_surround_percent")
        val CINEMA_STEREO_BALANCE = floatPreferencesKey("cinema_stereo_balance")
        val CINEMA_AUTO_SLOW_MO = booleanPreferencesKey("cinema_auto_slow_mo")
        val CINEMA_CRASH_SHAKE = booleanPreferencesKey("cinema_crash_shake")
        val BUTTON_MAPPINGS_JSON = stringPreferencesKey("button_mappings_json")
        val NUMBER_SHORTCUTS_JSON = stringPreferencesKey("number_shortcuts_json")
        val PINNED_AI_WIDGET_JSON = stringPreferencesKey("pinned_ai_widget_json")
    }

    val settingsFlow: Flow<LauncherSettingsState> = context.launcherDataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { prefs ->
            val styleName = prefs[Keys.EDGE_LIGHTING_STYLE] ?: EdgeLightingStyle.PARTY_BREATHING.name
            val style = EdgeLightingStyle.entries.firstOrNull { it.name == styleName }
                ?: EdgeLightingStyle.PARTY_BREATHING

            val signalName = prefs[Keys.EDGE_SIGNAL_MODE] ?: EdgeSignalMode.NONE.name
            val signalMode = EdgeSignalMode.entries.firstOrNull { it.name == signalName }
                ?: EdgeSignalMode.NONE

            val destructionName = prefs[Keys.DESTRUCTION_ANIMATION] ?: AppDestructionAnimation.PARTICLE_DISSOLVE.name
            val destructionAnim = AppDestructionAnimation.entries.firstOrNull { it.name == destructionName }
                ?: AppDestructionAnimation.PARTICLE_DISSOLVE

            val localeTag = prefs[Keys.VOICE_LOCALE] ?: VoiceLocaleOption.ENGLISH.tag
            val locale = VoiceLocaleOption.entries.firstOrNull { it.tag == localeTag }
                ?: VoiceLocaleOption.ENGLISH

            val profileName = prefs[Keys.USER_PROFILE] ?: UserProfileMode.NORMAL.name
            val profile = UserProfileMode.entries.firstOrNull { it.name == profileName }
                ?: UserProfileMode.NORMAL

            val contrastName = prefs[Keys.COLOR_CONTRAST_MODE] ?: ColorContrastMode.BLIND_BW.name
            val contrastMode = ColorContrastMode.entries.firstOrNull { it.name == contrastName }
                ?: ColorContrastMode.BLIND_BW

            val hiddenDockIds = prefs[Keys.HIDDEN_DOCK_IDS]
                ?.split("|")
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: emptySet()

            val dockOrderIds = prefs[Keys.DOCK_ORDER_IDS]
                ?.split("|")
                ?.filter { it.isNotBlank() }
                ?: emptyList()

            LauncherSettingsState(
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                guidanceVideoShownOnce = prefs[Keys.GUIDANCE_SHOWN_ONCE] ?: false,
                betaUnlockedOnce = prefs[Keys.BETA_UNLOCKED_ONCE] ?: false,
                betaLockEnabled = prefs[Keys.BETA_LOCK_ENABLED] ?: true,
                betaPasswordHash = prefs[Keys.BETA_PASSWORD_HASH] ?: "",
                betaPasswordSalt = prefs[Keys.BETA_PASSWORD_SALT] ?: "",
                userProfile = profile,
                blindVoiceReadoutEnabled = prefs[Keys.BLIND_VOICE_READOUT] ?: profile.defaultBlindVoiceOn,
                aiAssistantActive = prefs[Keys.AI_ASSISTANT_ACTIVE] ?: true,
                partyModeEnabled = prefs[Keys.PARTY_MODE_ENABLED] ?: profile.defaultPartyLighting,
                motionDetectionEnabled = prefs[Keys.MOTION_DETECTION_ENABLED] ?: false,
                cinematicModeEnabled = prefs[Keys.CINEMATIC_MODE_ENABLED] ?: false,
                musicModeEnabled = prefs[Keys.MUSIC_MODE_ENABLED] ?: false,
                bluetoothSpeakerAlwaysOn = prefs[Keys.BT_SPEAKER_ALWAYS_ON] ?: true,
                edgeSignalMode = signalMode,
                blackAndWhiteThemeEnabled = prefs[Keys.BW_THEME_ENABLED] ?: true,
                destructionAnimation = destructionAnim,
                showPartyModeSwitchHud = prefs[Keys.SHOW_PARTY_SWITCH_HUD] ?: true,
                showClimateWidget = prefs[Keys.SHOW_CLIMATE_WIDGET] ?: true,
                showGeminiWidget = prefs[Keys.SHOW_GEMINI_WIDGET] ?: true,
                showCinematicMusicSwitches = prefs[Keys.SHOW_CINEMA_MUSIC_SWITCHES] ?: true,
                colorContrastMode = contrastMode,
                contrastBoost = (prefs[Keys.CONTRAST_BOOST] ?: 1.0f).coerceIn(0.8f, 1.6f),
                autoColorAdjustEnabled = prefs[Keys.AUTO_COLOR_ADJUST] ?: true,
                rainbowHueDegrees = (prefs[Keys.RAINBOW_HUE_DEGREES] ?: 195f).coerceIn(0f, 360f),
                dockColumns = (prefs[Keys.DOCK_COLUMNS] ?: 4).coerceIn(4, 7),
                dockOpacityPercent = (prefs[Keys.DOCK_OPACITY_PERCENT] ?: 70).coerceIn(30, 100),
                clockFormatMode = (prefs[Keys.CLOCK_FORMAT_MODE] ?: 0).coerceIn(0, 2),
                selectedWallpaperId = prefs[Keys.WALLPAPER_ID] ?: CleanYourTvWallpapers.ID_DEFAULT,
                customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH]?.takeIf { it.isNotBlank() },
                liveVideoWallpaperUri = prefs[Keys.LIVE_VIDEO_WALLPAPER_URI]?.takeIf { it.isNotBlank() },
                liveWallpaperSoundEnabled = prefs[Keys.LIVE_WALLPAPER_SOUND_ENABLED] ?: false,
                liveWallpaperVolume = (prefs[Keys.LIVE_WALLPAPER_VOLUME] ?: 0.45f).coerceIn(0f, 1f),
                dynamicFocusShiftEnabled = prefs[Keys.DYNAMIC_FOCUS_SHIFT] ?: true,
                customIconColorLoopEnabled = prefs[Keys.ICON_COLOR_LOOP] ?: false,
                edgeLightingEnabled = prefs[Keys.EDGE_LIGHTING_ENABLED] ?: false,
                crossAppEdgeOverlayEnabled = prefs[Keys.CROSS_APP_EDGE_OVERLAY] ?: false,
                edgeLightingStyle = style,
                voiceLocale = locale,
                launchOnBootPackage = prefs[Keys.BOOT_PACKAGE] ?: "",
                launchOnBootLabel = prefs[Keys.BOOT_LABEL] ?: "None (Stay on iHome Apple)",
                lowRamModeOverride = (prefs[Keys.PERFORMANCE_MODE]?.let { it == PerformanceMode.SAFE_MODE.name })
                    ?: (prefs[Keys.LOW_RAM_OVERRIDE] ?: false),
                performanceMode = prefs[Keys.PERFORMANCE_MODE]
                    ?.let { name -> PerformanceMode.entries.firstOrNull { it.name == name } }
                    ?: if (prefs[Keys.LOW_RAM_OVERRIDE] == true) PerformanceMode.SAFE_MODE else PerformanceMode.PERFORMANCE_MODE,
                screenSaverStyle = prefs[Keys.SCREENSAVER_STYLE]
                    ?.let { name -> ScreenSaverStyle.entries.firstOrNull { it.name == name } }
                    ?: ScreenSaverStyle.MINIMAL_CLOCK_DRIFT,
                screenSaverTimeoutSec = (prefs[Keys.SCREENSAVER_TIMEOUT_SEC] ?: 180).coerceIn(30, 1800),
                iconFlowingEffectEnabled = prefs[Keys.ICON_FLOWING_EFFECT] ?: true,
                showClockHudCard = prefs[Keys.SHOW_CLOCK_HUD] ?: true,
                showLaunchOnBootCard = prefs[Keys.SHOW_BOOT_CARD] ?: false,
                showSpeedTestHud = prefs[Keys.SHOW_SPEEDTEST_HUD] ?: true,
                showFloatingQuickActions = prefs[Keys.SHOW_FLOATING_QUICK] ?: false,
                lastNotifiedVideoId = prefs[Keys.LAST_NOTIFIED_VIDEO_ID] ?: "",
                resolvedChannelId = prefs[Keys.RESOLVED_CHANNEL_ID] ?: "",
                hiddenDockAppIds = hiddenDockIds,
                dockOrderIds = dockOrderIds,
                cinemaAiAutoEnabled = prefs[Keys.CINEMA_AI_AUTO] ?: true,
                cinemaBassPercent = (prefs[Keys.CINEMA_BASS_PERCENT] ?: 82).coerceIn(0, 100),
                cinemaSurroundPercent = (prefs[Keys.CINEMA_SURROUND_PERCENT] ?: 85).coerceIn(0, 100),
                cinemaStereoBalance = (prefs[Keys.CINEMA_STEREO_BALANCE] ?: 0f).coerceIn(-1f, 1f),
                cinemaAutoSlowMoEnabled = prefs[Keys.CINEMA_AUTO_SLOW_MO] ?: true,
                cinemaCrashShakeEnabled = prefs[Keys.CINEMA_CRASH_SHAKE] ?: true,
                buttonMappings = parseMappings(prefs[Keys.BUTTON_MAPPINGS_JSON]),
                numberShortcuts = parseNumberShortcuts(prefs[Keys.NUMBER_SHORTCUTS_JSON]),
                pinnedAiWidget = parseAiWidget(prefs[Keys.PINNED_AI_WIDGET_JSON])
            )
        }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.launcherDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setGuidanceVideoShownOnce(shown: Boolean) {
        context.launcherDataStore.edit { it[Keys.GUIDANCE_SHOWN_ONCE] = shown }
    }

    suspend fun setBetaUnlockedOnce(unlocked: Boolean) {
        context.launcherDataStore.edit { it[Keys.BETA_UNLOCKED_ONCE] = unlocked }
    }

    suspend fun saveBetaPassword(password: String) {
        val salt = BetaPasswordHelper.generateSalt()
        val hash = BetaPasswordHelper.hashPassword(password, salt)
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.BETA_PASSWORD_SALT] = salt
            prefs[Keys.BETA_PASSWORD_HASH] = hash
            prefs[Keys.BETA_LOCK_ENABLED] = true
        }
    }

    suspend fun setBetaLockEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.BETA_LOCK_ENABLED] = enabled }
    }

    suspend fun setColorContrastMode(mode: ColorContrastMode) {
        context.launcherDataStore.edit { it[Keys.COLOR_CONTRAST_MODE] = mode.name }
    }

    suspend fun setContrastBoost(boost: Float) {
        context.launcherDataStore.edit { it[Keys.CONTRAST_BOOST] = boost.coerceIn(0.8f, 1.6f) }
    }

    suspend fun setAutoColorAdjust(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.AUTO_COLOR_ADJUST] = enabled }
    }

    suspend fun setRainbowHueDegrees(hue: Float) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.RAINBOW_HUE_DEGREES] = hue.coerceIn(0f, 360f)
            prefs[Keys.AUTO_COLOR_ADJUST] = false
        }
    }

    suspend fun setDockColumns(columns: Int) {
        context.launcherDataStore.edit { it[Keys.DOCK_COLUMNS] = columns.coerceIn(4, 7) }
    }

    suspend fun setDockOpacityPercent(percent: Int) {
        context.launcherDataStore.edit { it[Keys.DOCK_OPACITY_PERCENT] = percent.coerceIn(30, 100) }
    }

    suspend fun setClockFormatMode(mode: Int) {
        context.launcherDataStore.edit { it[Keys.CLOCK_FORMAT_MODE] = mode.coerceIn(0, 2) }
    }

    suspend fun setModuleVisibility(
        showClock: Boolean? = null,
        showBoot: Boolean? = null,
        showSpeedTest: Boolean? = null,
        showFloatingQuick: Boolean? = null,
        showClimate: Boolean? = null,
        showGemini: Boolean? = null,
        showPartySwitch: Boolean? = null,
        showCinemaMusic: Boolean? = null
    ) {
        context.launcherDataStore.edit { prefs ->
            if (showClock != null) prefs[Keys.SHOW_CLOCK_HUD] = showClock
            if (showBoot != null) prefs[Keys.SHOW_BOOT_CARD] = showBoot
            if (showSpeedTest != null) prefs[Keys.SHOW_SPEEDTEST_HUD] = showSpeedTest
            if (showFloatingQuick != null) prefs[Keys.SHOW_FLOATING_QUICK] = showFloatingQuick
            if (showClimate != null) prefs[Keys.SHOW_CLIMATE_WIDGET] = showClimate
            if (showGemini != null) prefs[Keys.SHOW_GEMINI_WIDGET] = showGemini
            if (showPartySwitch != null) prefs[Keys.SHOW_PARTY_SWITCH_HUD] = showPartySwitch
            if (showCinemaMusic != null) prefs[Keys.SHOW_CINEMA_MUSIC_SWITCHES] = showCinemaMusic
        }
    }

    suspend fun setHiddenDockAppIds(ids: Set<String>) {
        context.launcherDataStore.edit { it[Keys.HIDDEN_DOCK_IDS] = ids.joinToString("|") }
    }

    suspend fun setDockOrderIds(ids: List<String>) {
        context.launcherDataStore.edit { it[Keys.DOCK_ORDER_IDS] = ids.joinToString("|") }
    }

    suspend fun setPartyModeEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.PARTY_MODE_ENABLED] = enabled
            prefs[Keys.EDGE_LIGHTING_ENABLED] = enabled
            if (enabled) {
                prefs[Keys.EDGE_LIGHTING_STYLE] = EdgeLightingStyle.PARTY_BREATHING.name
            } else {
                prefs[Keys.EDGE_SIGNAL_MODE] = EdgeSignalMode.NONE.name
            }
        }
    }

    suspend fun setMotionDetectionEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.MOTION_DETECTION_ENABLED] = enabled }
    }

    suspend fun setCinematicModeEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.CINEMATIC_MODE_ENABLED] = enabled
            if (enabled) {
                prefs[Keys.MUSIC_MODE_ENABLED] = false
                prefs[Keys.EDGE_SIGNAL_MODE] = EdgeSignalMode.CINEMA_ACTION_IMPACT.name
            } else if (prefs[Keys.EDGE_SIGNAL_MODE] == EdgeSignalMode.CINEMA_ACTION_IMPACT.name ||
                prefs[Keys.EDGE_SIGNAL_MODE] == EdgeSignalMode.SAD_BASS_DEEP.name
            ) {
                prefs[Keys.EDGE_SIGNAL_MODE] = EdgeSignalMode.NONE.name
            }
        }
    }

    suspend fun setMusicModeEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.MUSIC_MODE_ENABLED] = enabled
            if (enabled) {
                prefs[Keys.CINEMATIC_MODE_ENABLED] = false
                prefs[Keys.EDGE_SIGNAL_MODE] = EdgeSignalMode.ROMANCE_SLOW_MOTION.name
            } else if (prefs[Keys.EDGE_SIGNAL_MODE] == EdgeSignalMode.ROMANCE_SLOW_MOTION.name ||
                prefs[Keys.EDGE_SIGNAL_MODE] == EdgeSignalMode.MUSIC_RGB.name
            ) {
                prefs[Keys.EDGE_SIGNAL_MODE] = EdgeSignalMode.NONE.name
            }
        }
    }

    suspend fun setBluetoothSpeakerAlwaysOn(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.BT_SPEAKER_ALWAYS_ON] = enabled }
    }

    suspend fun setBlackAndWhiteTheme(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.BW_THEME_ENABLED] = enabled
            prefs[Keys.COLOR_CONTRAST_MODE] = if (enabled) ColorContrastMode.BLIND_BW.name else ColorContrastMode.STANDARD.name
        }
    }

    suspend fun setDestructionAnimation(animation: AppDestructionAnimation) {
        context.launcherDataStore.edit { it[Keys.DESTRUCTION_ANIMATION] = animation.name }
    }

    suspend fun saveChannelNotificationState(channelId: String, lastVideoId: String) {
        context.launcherDataStore.edit { prefs ->
            if (channelId.isNotBlank()) prefs[Keys.RESOLVED_CHANNEL_ID] = channelId
            if (lastVideoId.isNotBlank()) prefs[Keys.LAST_NOTIFIED_VIDEO_ID] = lastVideoId
        }
    }

    suspend fun setEdgeSignalMode(signal: EdgeSignalMode) {
        context.launcherDataStore.edit { it[Keys.EDGE_SIGNAL_MODE] = signal.name }
    }

    suspend fun setAiAssistantActive(active: Boolean) {
        context.launcherDataStore.edit { it[Keys.AI_ASSISTANT_ACTIVE] = active }
    }

    suspend fun setShowPartyModeSwitchHud(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_PARTY_SWITCH_HUD] = show }
    }

    suspend fun setUserProfile(profile: UserProfileMode) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.USER_PROFILE] = profile.name
            prefs[Keys.BLIND_VOICE_READOUT] = profile.defaultBlindVoiceOn
            prefs[Keys.AI_ASSISTANT_ACTIVE] = profile.defaultAiActive
            prefs[Keys.BW_THEME_ENABLED] = true
            prefs[Keys.COLOR_CONTRAST_MODE] = ColorContrastMode.BLIND_BW.name
            prefs[Keys.PARTY_MODE_ENABLED] = profile.defaultPartyLighting
            prefs[Keys.EDGE_LIGHTING_ENABLED] = profile.defaultPartyLighting
            if (profile.defaultPartyLighting) {
                prefs[Keys.EDGE_LIGHTING_STYLE] = EdgeLightingStyle.PARTY_BREATHING.name
            } else {
                prefs[Keys.EDGE_SIGNAL_MODE] = EdgeSignalMode.NONE.name
            }
        }
    }

    suspend fun setBlindVoiceReadout(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.BLIND_VOICE_READOUT] = enabled }
    }

    suspend fun selectWallpaper(wallpaperId: String, customPath: String? = null, liveVideoUri: String? = null) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.WALLPAPER_ID] = wallpaperId
            if (customPath != null) {
                prefs[Keys.CUSTOM_WALLPAPER_PATH] = customPath
            } else if (wallpaperId != "custom_ai") {
                prefs.remove(Keys.CUSTOM_WALLPAPER_PATH)
            }
            if (liveVideoUri != null) {
                prefs[Keys.LIVE_VIDEO_WALLPAPER_URI] = liveVideoUri
            } else if (wallpaperId != "custom_live_video") {
                prefs.remove(Keys.LIVE_VIDEO_WALLPAPER_URI)
            }
        }
    }

    suspend fun setLiveWallpaperSound(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.LIVE_WALLPAPER_SOUND_ENABLED] = enabled }
    }

    suspend fun setLiveWallpaperVolume(volume: Float) {
        context.launcherDataStore.edit { it[Keys.LIVE_WALLPAPER_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setDynamicFocusShift(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.DYNAMIC_FOCUS_SHIFT] = enabled }
    }

    suspend fun setCustomIconColorLoop(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.ICON_COLOR_LOOP] = enabled }
    }

    suspend fun setEdgeLighting(enabled: Boolean, style: EdgeLightingStyle? = null) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.EDGE_LIGHTING_ENABLED] = enabled
            if (style != null) {
                prefs[Keys.EDGE_LIGHTING_STYLE] = style.name
            }
        }
    }

    suspend fun setCrossAppEdgeOverlay(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.CROSS_APP_EDGE_OVERLAY] = enabled }
    }

    suspend fun setVoiceLocale(locale: VoiceLocaleOption) {
        context.launcherDataStore.edit { it[Keys.VOICE_LOCALE] = locale.tag }
    }

    suspend fun setLaunchOnBoot(packageName: String, label: String) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.BOOT_PACKAGE] = packageName
            prefs[Keys.BOOT_LABEL] = label
        }
    }

    suspend fun setLowRamModeOverride(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.LOW_RAM_OVERRIDE] = enabled }
    }

    suspend fun saveButtonMappings(mappings: List<ButtonMappingEntry>) {
        val array = JSONArray()
        mappings.forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("keyCode", entry.keyCode)
                    put("keyName", entry.keyName)
                    put("pressCount", entry.pressCount.coerceIn(1, 3))
                    put("actionType", entry.actionType.name)
                    put("targetPackage", entry.targetPackage)
                    put("targetLabel", entry.targetLabel)
                }
            )
        }
        context.launcherDataStore.edit { it[Keys.BUTTON_MAPPINGS_JSON] = array.toString() }
    }

    suspend fun saveCinemaAudioSettings(
        aiAutoEnabled: Boolean? = null,
        bassPercent: Int? = null,
        surroundPercent: Int? = null,
        stereoBalance: Float? = null,
        autoSlowMoEnabled: Boolean? = null,
        crashShakeEnabled: Boolean? = null
    ) {
        context.launcherDataStore.edit { prefs ->
            if (aiAutoEnabled != null) prefs[Keys.CINEMA_AI_AUTO] = aiAutoEnabled
            if (bassPercent != null) prefs[Keys.CINEMA_BASS_PERCENT] = bassPercent.coerceIn(0, 100)
            if (surroundPercent != null) prefs[Keys.CINEMA_SURROUND_PERCENT] = surroundPercent.coerceIn(0, 100)
            if (stereoBalance != null) prefs[Keys.CINEMA_STEREO_BALANCE] = stereoBalance.coerceIn(-1f, 1f)
            if (autoSlowMoEnabled != null) prefs[Keys.CINEMA_AUTO_SLOW_MO] = autoSlowMoEnabled
            if (crashShakeEnabled != null) prefs[Keys.CINEMA_CRASH_SHAKE] = crashShakeEnabled
        }
    }

    fun exportMappingsJson(mappings: List<ButtonMappingEntry>): String {
        val root = JSONObject().apply {
            put("schemaVersion", ProtectedRemoteKeys.REMAPPER_SCHEMA_VERSION)
            val arr = JSONArray()
            mappings.forEach { entry ->
                arr.put(
                    JSONObject().apply {
                        put("keyCode", entry.keyCode)
                        put("keyName", entry.keyName)
                        put("pressCount", entry.pressCount.coerceIn(1, 3))
                        put("actionType", entry.actionType.name)
                        put("targetPackage", entry.targetPackage)
                        put("targetLabel", entry.targetLabel)
                    }
                )
            }
            put("mappings", arr)
        }
        return root.toString()
    }

    suspend fun importMappingsJson(raw: String): Int {
        val parsed = runCatching {
            val trimmed = raw.trim()
            val arrayJson = if (trimmed.startsWith("{")) {
                JSONObject(trimmed).optJSONArray("mappings")?.toString()
            } else {
                trimmed
            }
            parseMappings(arrayJson)
        }.getOrNull() ?: return 0
        saveButtonMappings(parsed)
        return parsed.size
    }

    suspend fun savePinnedAiWidget(widget: AiWidgetCard?) {
        context.launcherDataStore.edit { prefs ->
            if (widget == null) {
                prefs.remove(Keys.PINNED_AI_WIDGET_JSON)
            } else {
                val obj = JSONObject().apply {
                    put("id", widget.id)
                    put("title", widget.title)
                    put("subtitle", widget.subtitle)
                    put("badge", widget.badge)
                    put("accentHex", widget.accentHex)
                    put("lines", JSONArray(widget.lines))
                }
                prefs[Keys.PINNED_AI_WIDGET_JSON] = obj.toString()
            }
        }
    }

    private fun parseMappings(raw: String?): List<ButtonMappingEntry> {
        if (raw.isNullOrBlank()) return ProtectedRemoteKeys.defaultRemappableKeys
        return try {
            val array = JSONArray(raw)
            val result = mutableListOf<ButtonMappingEntry>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val keyCode = obj.optInt("keyCode", -1)
                if (keyCode <= 0 || keyCode in ProtectedRemoteKeys.protectedKeyCodes) continue
                val actionName = obj.optString("actionType", MappedActionType.NONE.name)
                val action = MappedActionType.entries.firstOrNull { it.name == actionName }
                    ?: MappedActionType.NONE
                result.add(
                    ButtonMappingEntry(
                        keyCode = keyCode,
                        keyName = obj.optString("keyName", "Key $keyCode"),
                        pressCount = obj.optInt("pressCount", 1).coerceIn(1, 3),
                        actionType = action,
                        targetPackage = obj.optString("targetPackage", ""),
                        targetLabel = obj.optString("targetLabel", "")
                    )
                )
            }
            if (result.isEmpty()) ProtectedRemoteKeys.defaultRemappableKeys else result
        } catch (_: Exception) {
            ProtectedRemoteKeys.defaultRemappableKeys
        }
    }

    private fun parseAiWidget(raw: String?): AiWidgetCard? {
        if (raw.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(raw)
            val linesArray = obj.optJSONArray("lines") ?: JSONArray()
            val lines = (0 until linesArray.length()).map { linesArray.optString(it) }.filter { it.isNotBlank() }
            AiWidgetCard(
                id = obj.optString("id", "widget_1"),
                title = obj.optString("title", "AI Widget"),
                subtitle = obj.optString("subtitle", ""),
                badge = obj.optString("badge", "AI"),
                accentHex = obj.optLong("accentHex", 0xFF38BDF8),
                lines = lines
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun setPerformanceMode(mode: PerformanceMode) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.PERFORMANCE_MODE] = mode.name
            prefs[Keys.LOW_RAM_OVERRIDE] = (mode == PerformanceMode.SAFE_MODE)
        }
    }

    suspend fun setScreenSaverStyle(style: ScreenSaverStyle) {
        context.launcherDataStore.edit { it[Keys.SCREENSAVER_STYLE] = style.name }
    }

    suspend fun setScreenSaverTimeoutSec(seconds: Int) {
        context.launcherDataStore.edit { it[Keys.SCREENSAVER_TIMEOUT_SEC] = seconds.coerceIn(30, 1800) }
    }

    suspend fun setIconFlowingEffectEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.ICON_FLOWING_EFFECT] = enabled }
    }

    suspend fun saveNumberShortcuts(shortcuts: List<NumberShortcutEntry>) {
        val array = JSONArray()
        shortcuts.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("code", item.code)
                    put("label", item.label)
                    put("actionType", item.actionType.name)
                    put("targetValue", item.targetValue)
                }
            )
        }
        context.launcherDataStore.edit { it[Keys.NUMBER_SHORTCUTS_JSON] = array.toString() }
    }

    private fun parseNumberShortcuts(raw: String?): List<NumberShortcutEntry> {
        if (raw.isNullOrBlank()) return NumberShortcutDefaults.defaultList
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<NumberShortcutEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val code = obj.optString("code").trim()
                if (code.isBlank()) continue
                val action = NumberShortcutAction.entries.firstOrNull {
                    it.name == obj.optString("actionType")
                } ?: NumberShortcutAction.YOUTUBE_SEARCH
                result.add(
                    NumberShortcutEntry(
                        code = code,
                        label = obj.optString("label", "Shortcut $code"),
                        actionType = action,
                        targetValue = obj.optString("targetValue", "")
                    )
                )
            }
            if (result.isEmpty()) NumberShortcutDefaults.defaultList else result
        } catch (_: Exception) {
            NumberShortcutDefaults.defaultList
        }
    }
}
