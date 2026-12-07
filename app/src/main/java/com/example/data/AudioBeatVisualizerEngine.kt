package com.example.data

import android.media.audiofx.Visualizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt

/**
 * Real-time TV Audio Beat Visualizer Engine (`android.media.audiofx.Visualizer`)
 * Measures live RMS audio beat energy (0f..1f) from global output mix (session 0) so
 * Party Mode & Music Mode edge lighting genuinely pulses with playing music!
 * Gracefully releases and falls back cleanly on TV boxes that restrict session 0 capture.
 */
class AudioBeatVisualizerEngine {

    private var visualizer: Visualizer? = null

    private val _beatLevel = MutableStateFlow(0f)
    val beatLevel: StateFlow<Float> = _beatLevel.asStateFlow()

    private val _isLiveAudioReactive = MutableStateFlow(false)
    val isLiveAudioReactive: StateFlow<Boolean> = _isLiveAudioReactive.asStateFlow()

    fun setActive(active: Boolean) {
        if (!active) {
            stop()
            return
        }
        if (visualizer != null) return

        runCatching {
            val viz = Visualizer(0).apply {
                captureSize = Visualizer.getCaptureSizeRange()[0].coerceAtLeast(128)
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (waveform == null || waveform.isEmpty()) return
                            var sumSq = 0.0
                            for (b in waveform) {
                                val centered = ((b.toInt() and 0xFF) - 128) / 128.0
                                sumSq += centered * centered
                            }
                            val rms = sqrt(sumSq / waveform.size).toFloat()
                            val normalized = (rms * 3.2f).coerceIn(0f, 1f)
                            _beatLevel.value = (_beatLevel.value * 0.55f + normalized * 0.45f).coerceIn(0f, 1f)
                        }

                        override fun onFftDataCapture(
                            visualizer: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int
                        ) = Unit
                    },
                    Visualizer.getMaxCaptureRate() / 2,
                    true,
                    false
                )
                this.enabled = true
            }
            visualizer = viz
            _isLiveAudioReactive.value = true
        }.onFailure {
            _isLiveAudioReactive.value = false
            _beatLevel.value = 0f
            stop()
        }
    }

    fun stop() {
        runCatching {
            visualizer?.enabled = false
            visualizer?.release()
        }
        visualizer = null
        _isLiveAudioReactive.value = false
        _beatLevel.value = 0f
    }
}
