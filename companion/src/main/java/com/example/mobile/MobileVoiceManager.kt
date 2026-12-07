package com.example.mobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class MobileVoiceManager(
    private val context: Context,
    private val onTranscriptReady: (String, TvVoiceLanguage) -> Unit
) {
    private val _state = MutableStateFlow(
        MobileVoiceUiState(
            speechAvailable = runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)
        )
    )
    val state: StateFlow<MobileVoiceUiState> = _state.asStateFlow()

    private var recognizer: SpeechRecognizer? = null

    fun setLanguage(language: TvVoiceLanguage) {
        _state.update {
            it.copy(
                language = language,
                statusMessage = "${language.label} selected — tap mic to send voice to TV"
            )
        }
    }

    fun startListening() {
        val currentLang = _state.value.language
        if (!runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)) {
            _state.update {
                it.copy(
                    speechAvailable = false,
                    isListening = false,
                    statusMessage = "Speech service unavailable on this phone — type a command below."
                )
            }
            return
        }

        stopListening()

        runCatching {
            val sr = SpeechRecognizer.createSpeechRecognizer(context)
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.update {
                        it.copy(
                            isListening = true,
                            partialTranscript = "",
                            statusMessage = "Listening (${currentLang.label})…"
                        )
                    }
                }

                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() {
                    _state.update { it.copy(isListening = false, statusMessage = "Sending voice to TV…") }
                }

                override fun onError(error: Int) {
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that — tap mic and try again."
                        SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Network issue — check Wi-Fi or type command below."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Grant Microphone permission to use Voice."
                        else -> "Voice stopped — tap mic to retry."
                    }
                    _state.update { it.copy(isListening = false, statusMessage = msg) }
                }

                override fun onResults(results: Bundle?) {
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                        .trim()
                    if (spoken.isNotBlank()) {
                        _state.update {
                            it.copy(
                                isListening = false,
                                partialTranscript = "",
                                lastSentTranscript = spoken,
                                statusMessage = "Voice sent: \"$spoken\""
                            )
                        }
                        onTranscriptReady(spoken, currentLang)
                    } else {
                        _state.update { it.copy(isListening = false, statusMessage = "No speech detected.") }
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        _state.update { it.copy(partialTranscript = partial) }
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            recognizer = sr

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLang.bcp47)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, currentLang.bcp47)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            sr.startListening(intent)
        }.onFailure {
            _state.update {
                it.copy(
                    isListening = false,
                    statusMessage = "Unable to start microphone — type command below."
                )
            }
        }
    }

    fun stopListening() {
        runCatching {
            recognizer?.stopListening()
            recognizer?.cancel()
            recognizer?.destroy()
        }
        recognizer = null
        _state.update { it.copy(isListening = false) }
    }

    fun release() {
        stopListening()
    }
}
