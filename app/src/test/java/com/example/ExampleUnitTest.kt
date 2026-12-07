package com.example

import android.view.KeyEvent
import com.example.data.ButtonMappingEntry
import com.example.data.CinemaSceneType
import com.example.data.CreatorLinks
import com.example.data.LauncherSettingsState
import com.example.data.MappedActionType
import com.example.data.NumberShortcutAction
import com.example.data.NumberShortcutDefaults
import com.example.data.PerformanceMode
import com.example.data.ProtectedRemoteKeys
import com.example.data.ScreenSaverStyle
import com.example.data.VoiceLocaleOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleUnitTest {

    @Test
    fun creatorLinksAndBetaDefaultsArePreserved() {
        assertEquals("@423", CreatorLinks.DEFAULT_BETA_ACCESS_CODE)
        assertEquals("SBXaIxqeKCI", CreatorLinks.GUIDANCE_VIDEO_ID)
        assertEquals("https://youtube.com/@truckerofwellroxx?si=2JW49bvSAz_I_cQI", CreatorLinks.CREATOR_CHANNEL_URL)
        assertEquals("WELL ROXX GAMING", CreatorLinks.BUILDER_NAME)
    }

    @Test
    fun performanceModeAndCinemaAiDefaultsAreConfigured() {
        val settings = LauncherSettingsState()
        assertEquals(PerformanceMode.PERFORMANCE_MODE, settings.performanceMode)
        assertEquals(ScreenSaverStyle.MINIMAL_CLOCK_DRIFT, settings.screenSaverStyle)
        assertTrue(settings.iconFlowingEffectEnabled)
        assertTrue(settings.aiAssistantActive)
        assertTrue(settings.cinemaAiAutoEnabled)
        assertTrue(settings.cinemaAutoSlowMoEnabled)
        assertTrue(settings.cinemaCrashShakeEnabled)
        assertTrue(settings.cinemaBassPercent >= 80)
        assertTrue(settings.cinemaSurroundPercent >= 80)
    }

    @Test
    fun multiPressButtonRemapperDistinguishesSingleDoubleAndTriplePresses() {
        val single = ButtonMappingEntry(KeyEvent.KEYCODE_PROG_RED, "RED", pressCount = 1, actionType = MappedActionType.OPEN_SMARTTUBE_CINEMA)
        val double = ButtonMappingEntry(KeyEvent.KEYCODE_PROG_RED, "RED", pressCount = 2, actionType = MappedActionType.TRIGGER_VEHICLE_CRASH_FX)
        val triple = ButtonMappingEntry(KeyEvent.KEYCODE_PROG_RED, "RED", pressCount = 3, actionType = MappedActionType.OPEN_SETTINGS)

        assertNotEquals(single.slotId, double.slotId)
        assertNotEquals(double.slotId, triple.slotId)
        assertEquals("1x Single Press", single.pressLabel())
        assertEquals("2x Double Press", double.pressLabel())
        assertEquals("3x Triple Press", triple.pressLabel())
        assertTrue(ProtectedRemoteKeys.defaultRemappableKeys.any { it.actionType == MappedActionType.OPEN_SMARTTUBE_CINEMA })
    }

    @Test
    fun cinemaScenesProvideSlowMoAndCrashShakeProfiles() {
        assertEquals(0.75f, CinemaSceneType.ROMANTIC_SLOW_MO.recommendedSlowMoRate, 0.01f)
        assertEquals(0f, CinemaSceneType.ROMANTIC_SLOW_MO.shakeIntensity, 0.01f)
        assertEquals(1.0f, CinemaSceneType.VEHICLE_CRASH_FLIP.shakeIntensity, 0.01f)
        assertTrue(CinemaSceneType.ACTION_KILLING.shakeIntensity > 0.3f)
    }

    @Test
    fun voiceEngineSupportsEnglishMalayalamAndHindi() {
        assertEquals(3, VoiceLocaleOption.entries.size)
        assertEquals("en-US", VoiceLocaleOption.ENGLISH.tag)
        assertEquals("ml-IN", VoiceLocaleOption.MALAYALAM.tag)
        assertEquals("hi-IN", VoiceLocaleOption.HINDI.tag)
    }

    @Test
    fun accessibilityNumberShortcutsIncludeNewsMusicCreatorAndGemini() {
        val shortcuts = NumberShortcutDefaults.defaultList
        assertTrue(shortcuts.any { it.code == "1" && it.actionType == NumberShortcutAction.YOUTUBE_SEARCH })
        assertTrue(shortcuts.any { it.code == "2" && it.actionType == NumberShortcutAction.YOUTUBE_SEARCH })
        assertTrue(shortcuts.any { it.code == "3" && it.targetValue.contains("Trucker of Well ROXX", ignoreCase = true) })
        assertTrue(shortcuts.any { it.code == "00" && it.actionType == NumberShortcutAction.OPEN_GEMINI })
        assertTrue(shortcuts.any { it.code == "0" && it.actionType == NumberShortcutAction.READ_STATUS })
        assertTrue(shortcuts.any { it.code == "9" && it.actionType == NumberShortcutAction.START_SCREENSAVER })
    }
}
