package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.data.CinemaSceneType
import com.example.data.EdgeLightingStyle
import com.example.data.PreferencesRepository
import com.example.data.VoiceLocaleOption
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Dual-Purpose Android TV Accessibility Service:
 * 1. Single-Click Voice Readout for Blind/Elderly users inside external apps (ML/HI/EN).
 * 2. Live Foreground App Detector for the iHome Apple AI Cinema Engine — detects which movie/media
 *    app is opened (SmartTube, YouTube, Netflix, Prime, Hotstar, MX Player) and notifies the
 *    Cross-App Cinema Lighting, Surround Bass & Screen-Shake service automatically!
 */
class VoiceReadoutAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var isVoiceEnabledByUser = false
    private var isCinemaAiAutoEnabled = true
    private var isCrossAppEdgeEnabled = false
    private var crashShakeEnabled = true
    private var edgeStyle: EdgeLightingStyle = EdgeLightingStyle.DYNAMIC_FOCUS
    private var activeLocale: VoiceLocaleOption = VoiceLocaleOption.ENGLISH
    private var lastAnnouncement = ""
    private var lastTimestampMs = 0L
    private var lastForegroundPkg = ""

    override fun onServiceConnected() {
        super.onServiceConnected()
        tts = TextToSpeech(applicationContext) { status ->
            ttsReady = (status == TextToSpeech.SUCCESS)
        }
        val repo = PreferencesRepository(applicationContext)
        scope.launch {
            repo.settingsFlow.collect { settings ->
                isVoiceEnabledByUser = settings.blindVoiceReadoutEnabled
                isCinemaAiAutoEnabled = settings.cinemaAiAutoEnabled
                isCrossAppEdgeEnabled = settings.crossAppEdgeOverlayEnabled || settings.cinematicModeEnabled
                crashShakeEnabled = settings.cinemaCrashShakeEnabled
                edgeStyle = settings.edgeLightingStyle
                activeLocale = settings.voiceLocale
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString().orEmpty()
        if (pkg.isBlank() || pkg == packageName) return

        // 1. Detect foreground media/streaming app switches for AI Cinema Auto-Immersion
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && pkg != lastForegroundPkg) {
            lastForegroundPkg = pkg
            val appLabel = resolveAppLabel(pkg)
            sendBroadcast(
                Intent(ACTION_FOREGROUND_APP_DETECTED).apply {
                    setPackage(packageName)
                    putExtra(EXTRA_FOREGROUND_PKG, pkg)
                    putExtra(EXTRA_FOREGROUND_LABEL, appLabel)
                }
            )
            if (isCinemaAiAutoEnabled && isCrossAppEdgeEnabled && EdgeLightingOverlayService.canDrawOverlay(this)) {
                val suggestedScene = guessInitialSceneForApp(pkg)
                EdgeLightingOverlayService.syncServiceState(
                    context = applicationContext,
                    enabled = true,
                    style = edgeStyle,
                    accentColorArgb = suggestedScene.accentHex.toInt(),
                    lowRamSafe = false,
                    cinemaScene = suggestedScene,
                    cinemaAiAuto = true,
                    crashShakeEnabled = crashShakeEnabled,
                    detectedAppLabel = appLabel
                )
            }
        }

        // 2. Single-Click Blind/Elderly Voice Readout inside external TV apps
        if (!isVoiceEnabledByUser || !ttsReady) return
        val type = event.eventType
        if (type != AccessibilityEvent.TYPE_VIEW_FOCUSED &&
            type != AccessibilityEvent.TYPE_VIEW_SELECTED &&
            type != AccessibilityEvent.TYPE_VIEW_HOVER_ENTER
        ) {
            return
        }

        val spoken = extractReadableTitle(event)
        if (spoken.isBlank()) return

        val now = System.currentTimeMillis()
        if (spoken == lastAnnouncement && (now - lastTimestampMs) < 1_000L) return
        lastAnnouncement = spoken
        lastTimestampMs = now

        val targetLocale = when (activeLocale) {
            VoiceLocaleOption.MALAYALAM -> Locale("ml", "IN")
            VoiceLocaleOption.HINDI -> Locale("hi", "IN")
            VoiceLocaleOption.ENGLISH -> Locale.US
        }
        runCatching {
            tts?.language = targetLocale
            tts?.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, "ihome_ext_readout")
        }
    }

    private fun resolveAppLabel(pkg: String): String {
        return runCatching {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
        }.getOrDefault(pkg)
    }

    private fun guessInitialSceneForApp(pkg: String): CinemaSceneType {
        val lower = pkg.lowercase()
        return when {
            "netflix" in lower || "amazon.avod" in lower || "hotstar" in lower || "disney" in lower ->
                CinemaSceneType.DRAMATIC_BASS
            "smarttube" in lower || "youtube" in lower || "mxtech" in lower || "vlc" in lower ->
                CinemaSceneType.AUTO_STANDARD
            else -> CinemaSceneType.AUTO_STANDARD
        }
    }

    private fun extractReadableTitle(event: AccessibilityEvent): String {
        val desc = event.contentDescription?.toString()?.trim().orEmpty()
        if (desc.isNotBlank()) return desc.take(120)

        val eventText = event.text?.joinToString(" ") { it?.toString().orEmpty().trim() }?.trim().orEmpty()
        if (eventText.isNotBlank()) return eventText.take(120)

        val source = event.source ?: return ""
        return try {
            findTextInNode(source, depth = 0).take(120)
        } finally {
            runCatching { source.recycle() }
        }
    }

    private fun findTextInNode(node: AccessibilityNodeInfo, depth: Int): String {
        if (depth > 3) return ""
        val ownDesc = node.contentDescription?.toString()?.trim().orEmpty()
        if (ownDesc.isNotBlank()) return ownDesc
        val ownText = node.text?.toString()?.trim().orEmpty()
        if (ownText.isNotBlank()) return ownText
        for (i in 0 until node.childCount.coerceAtMost(6)) {
            val child = node.getChild(i) ?: continue
            val found = findTextInNode(child, depth + 1)
            runCatching { child.recycle() }
            if (found.isNotBlank()) return found
        }
        return ""
    }

    override fun onInterrupt() {
        runCatching { tts?.stop() }
    }

    override fun onDestroy() {
        scope.cancel()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_FOREGROUND_APP_DETECTED = "com.example.action.FOREGROUND_APP_DETECTED"
        const val EXTRA_FOREGROUND_PKG = "extra_foreground_pkg"
        const val EXTRA_FOREGROUND_LABEL = "extra_foreground_label"
    }
}
