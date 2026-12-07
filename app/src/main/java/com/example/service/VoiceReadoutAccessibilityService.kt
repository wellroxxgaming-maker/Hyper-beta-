package com.example.service

import android.accessibilityservice.AccessibilityService
import android.speech.tts.TextToSpeech
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.data.PreferencesRepository
import com.example.data.VoiceLocaleOption
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Custom Single-Click Voice Readout Accessibility Service for Android TV.
 * Reads focused app/video titles inside external apps (such as YouTube & SmartTube)
 * in Malayalam, Hindi, or English WITHOUT requiring TalkBack double-click mode.
 */
class VoiceReadoutAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var isEnabledByUser = false
    private var activeLocale: VoiceLocaleOption = VoiceLocaleOption.ENGLISH
    private var lastAnnouncement = ""
    private var lastTimestampMs = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        tts = TextToSpeech(applicationContext) { status ->
            ttsReady = (status == TextToSpeech.SUCCESS)
        }
        val repo = PreferencesRepository(applicationContext)
        scope.launch {
            repo.settingsFlow.collect { settings ->
                isEnabledByUser = settings.blindVoiceReadoutEnabled
                activeLocale = settings.voiceLocale
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!isEnabledByUser || !ttsReady || event == null) return
        val pkg = event.packageName?.toString().orEmpty()
        // Launcher handles its own direct focus announcements
        if (pkg == packageName) return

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
}
