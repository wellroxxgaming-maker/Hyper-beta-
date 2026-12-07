package com.example

import android.content.Context
import android.view.KeyEvent
import androidx.test.core.app.ApplicationProvider
import com.example.data.CleanYourTvWallpapers
import com.example.data.ProtectedRemoteKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches iHome Apple branding`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("iHome Apple", appName)
    }

    @Test
    fun `button mapper strictly protects core D-pad navigation keys`() {
        val coreKeys = listOf(
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_BACK,
            KeyEvent.KEYCODE_HOME
        )
        coreKeys.forEach { keyCode ->
            assertTrue(
                "Core key $keyCode must remain protected from remapping",
                keyCode in ProtectedRemoteKeys.protectedKeyCodes
            )
        }
    }

    @Test
    fun `CleanYourTV wallpaper catalog loads all curated presets`() {
        assertTrue(CleanYourTvWallpapers.all.size >= 10)
        assertEquals("dynamic_focus", CleanYourTvWallpapers.findById("unknown").id)
    }
}
