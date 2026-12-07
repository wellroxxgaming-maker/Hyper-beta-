package com.example

import com.example.data.CreatorLinks
import com.example.data.LauncherSettingsState
import com.example.data.NumberShortcutAction
import com.example.data.NumberShortcutDefaults
import com.example.data.PerformanceMode
import com.example.data.ScreenSaverStyle
import com.example.data.VoiceLocaleOption
import org.junit.Assert.assertEquals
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
    fun performanceModeDefaultsAllowFullFxOnTvBoxes() {
        val settings = LauncherSettingsState()
        assertEquals(PerformanceMode.PERFORMANCE_MODE, settings.performanceMode)
        assertEquals(ScreenSaverStyle.MINIMAL_CLOCK_DRIFT, settings.screenSaverStyle)
        assertTrue(settings.iconFlowingEffectEnabled)
        assertTrue(settings.aiAssistantActive)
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
