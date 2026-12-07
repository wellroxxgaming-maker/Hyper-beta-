package com.example.data

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class VoiceEngineState(
    val isListening: Boolean = false,
    val isSpeechAvailable: Boolean = false,
    val isTtsReady: Boolean = false,
    val malayalamTtsSupported: Boolean = false,
    val hindiTtsSupported: Boolean = false,
    val partialTranscript: String = "",
    val finalTranscript: String = "",
    val lastSpokenCaption: String = "",
    val statusMessage: String = "Press Speak or choose a quick voice command (ML / HI / EN)."
)

/**
 * Reliable 3-Language TV Voice Engine (English, Malayalam ml-IN, Hindi hi-IN):
 * - Queues early Blind/Elderly focus announcements until TTS completes init (never drops first speech!).
 * - Automatically retries Google TTS engine if default system engine fails on stripped AOSP TV boxes.
 * - Sets explicit USAGE_ASSISTANCE_ACCESSIBILITY + CONTENT_TYPE_SPEECH audio attributes for TV HDMI/BT routing.
 * - Falls back to subtle audio tone + live on-screen caption when hardware lacks any TTS engine.
 */
class VoiceEngineManager(
    private val context: Context,
    private val onRecognizedCommand: (String) -> Unit
) {
    private val _state = MutableStateFlow(
        VoiceEngineState(
            isSpeechAvailable = runCatching {
                SpeechRecognizer.isRecognitionAvailable(context)
            }.getOrDefault(false)
        )
    )
    val state: StateFlow<VoiceEngineState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var triedGoogleEngineFallback = false
    private var pendingSpeech: Pair<String, VoiceLocaleOption>? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    init {
        initTtsSafely(preferredEngine = null)
    }

    private fun initTtsSafely(preferredEngine: String?) {
        try {
            val listener = TextToSpeech.OnInitListener { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts
                    runCatching {
                        engine?.setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        engine?.setSpeechRate(0.96f)
                        engine?.setPitch(1.0f)
                    }
                    val mlOk = (engine?.isLanguageAvailable(Locale.forLanguageTag("ml-IN"))
                        ?: TextToSpeech.LANG_NOT_SUPPORTED) >= TextToSpeech.LANG_AVAILABLE
                    val hiOk = (engine?.isLanguageAvailable(Locale.forLanguageTag("hi-IN"))
                        ?: TextToSpeech.LANG_NOT_SUPPORTED) >= TextToSpeech.LANG_AVAILABLE
                    _state.value = _state.value.copy(
                        isTtsReady = true,
                        malayalamTtsSupported = mlOk,
                        hindiTtsSupported = hiOk,
                        statusMessage = "Voice & TTS Engine Active (EN / ML / HI)"
                    )
                    pendingSpeech?.let { (text, locale) ->
                        pendingSpeech = null
                        speakFeedback(text, locale)
                    }
                } else if (!triedGoogleEngineFallback) {
                    triedGoogleEngineFallback = true
                    runCatching { tts?.shutdown() }
                    tts = null
                    initTtsSafely(preferredEngine = "com.google.android.tts")
                } else {
                    _state.value = _state.value.copy(
                        isTtsReady = false,
                        statusMessage = "Install Google Speech Services on TV box for spoken TTS — tactile audio cues active."
                    )
                }
            }

            tts = if (preferredEngine != null) {
                TextToSpeech(context.applicationContext, listener, preferredEngine)
            } else {
                TextToSpeech(context.applicationContext, listener)
            }
        } catch (_: Exception) {
            _state.value = _state.value.copy(
                isTtsReady = false,
                statusMessage = "TTS unavailable on this TV box — tactile audio + caption fallback active."
            )
        }
    }

    fun startListening(localeOption: VoiceLocaleOption) {
        val available = runCatching {
            SpeechRecognizer.isRecognitionAvailable(context)
        }.getOrDefault(false)

        if (!available) {
            _state.value = _state.value.copy(
                isListening = false,
                isSpeechAvailable = false,
                statusMessage = when (localeOption) {
                    VoiceLocaleOption.MALAYALAM ->
                        "ഈ ടിവി ബോക്സിൽ മൈക്രോഫോൺ സേവനം ലഭ്യമല്ല. മൊബൈൽ കമ്പാനിയൻ ആപ്പ് അല്ലെങ്കിൽ താഴെയുള്ള കമാൻഡുകൾ ഉപയോഗിക്കുക."
                    VoiceLocaleOption.HINDI ->
                        "इस टीवी बॉक्स पर स्पीच सेवा उपलब्ध नहीं है। मोबाइल कंपैनियन ऐप या नीचे के कमांड चुनें।"
                    VoiceLocaleOption.ENGLISH ->
                        "No TV Speech Recognition service found. Send voice via iHome Remote mobile app or use quick commands."
                }
            )
            return
        }

        stopListening()

        try {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(
                        isListening = true,
                        partialTranscript = "",
                        statusMessage = when (localeOption) {
                            VoiceLocaleOption.MALAYALAM -> "കേൾക്കുന്നു (മലയാളം ml-IN)…"
                            VoiceLocaleOption.HINDI -> "सुन रहा हूँ (हिन्दी hi-IN)…"
                            VoiceLocaleOption.ENGLISH -> "Listening (${localeOption.label})…"
                        }
                    )
                }

                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() {
                    _state.value = _state.value.copy(isListening = false)
                }

                override fun onError(error: Int) {
                    val reason = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error (check TV / Bluetooth mic)."
                        SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Try again or use Mobile Voice Remote."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Check TV remote or BT mic."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Network required for cloud voice recognition."
                        else -> "Voice engine fallback (code $error). Mobile Voice & quick commands ready."
                    }
                    _state.value = _state.value.copy(
                        isListening = false,
                        statusMessage = reason
                    )
                }

                override fun onResults(results: Bundle?) {
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    _state.value = _state.value.copy(
                        isListening = false,
                        finalTranscript = spoken,
                        statusMessage = if (spoken.isNotBlank()) "Heard: \"$spoken\"" else "No speech captured."
                    )
                    if (spoken.isNotBlank()) {
                        onRecognizedCommand(spoken)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        _state.value = _state.value.copy(partialTranscript = partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeOption.tag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeOption.tag)
                putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            recognizer.startListening(intent)
        } catch (e: Exception) {
            _state.value = _state.value.copy(
                isListening = false,
                statusMessage = "Voice recognizer fallback active: ${e.localizedMessage ?: "Unsupported hardware"}"
            )
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            speechRecognizer = null
            _state.value = _state.value.copy(isListening = false)
        }
    }

    fun speakFeedback(text: String, localeOption: VoiceLocaleOption) {
        val clean = text.trim()
        if (clean.isBlank()) return
        _state.value = _state.value.copy(lastSpokenCaption = clean)

        val engine = tts
        if (engine == null || !_state.value.isTtsReady) {
            pendingSpeech = clean to localeOption
            if (engine == null) {
                initTtsSafely(preferredEngine = null)
            }
            playAccessibleClickCue()
            return
        }

        try {
            val targetLocale = when (localeOption) {
                VoiceLocaleOption.MALAYALAM -> if (_state.value.malayalamTtsSupported) Locale.forLanguageTag("ml-IN") else Locale.US
                VoiceLocaleOption.HINDI -> if (_state.value.hindiTtsSupported) Locale.forLanguageTag("hi-IN") else Locale.US
                VoiceLocaleOption.ENGLISH -> Locale.US
            }
            val langResult = engine.setLanguage(targetLocale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.US)
            }
            val speakResult = engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "ihome_voice_${System.currentTimeMillis()}")
            if (speakResult == TextToSpeech.ERROR) {
                playAccessibleClickCue()
            }
        } catch (_: Exception) {
            playAccessibleClickCue()
        }
    }

    private fun playAccessibleClickCue() {
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 42)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 55)
            mainHandler.postDelayed({ runCatching { tone.release() } }, 120L)
        }
    }

    fun release() {
        stopListening()
        pendingSpeech = null
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        } finally {
            tts = null
        }
    }
}
