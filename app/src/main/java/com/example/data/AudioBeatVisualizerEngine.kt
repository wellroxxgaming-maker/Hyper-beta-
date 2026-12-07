package com.example.data

import android.media.audiofx.Visualizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * Real-Time TV Audio Beat & Cinema Scene Transient Visualizer Engine (`android.media.audiofx.Visualizer`).
 * - Measures live RMS beat energy (0f..1f) for Party/Music Edge Lighting.
 * - Measures sub-bass FFT impact spikes (0f..1f) to automatically detect:
 *   * Sudden Vehicle Crash / Flip / Explosion impacts -> CinemaSceneType.VEHICLE_CRASH_FLIP
 *   * High-energy Action / Fight / Killing beats -> CinemaSceneType.ACTION_KILLING
 *   * Soft sustained melodic audio -> CinemaSceneType.ROMANTIC_SLOW_MO
 */
class AudioBeatVisualizerEngine {

    private var visualizer: Visualizer? = null

    private val _beatLevel = MutableStateFlow(0f)
    val beatLevel: StateFlow<Float> = _beatLevel.asStateFlow()

    private val _bassImpactLevel = MutableStateFlow(0f)
    val bassImpactLevel: StateFlow<Float> = _bassImpactLevel.asStateFlow()

    private val _detectedAudioScene = MutableStateFlow(CinemaSceneType.AUTO_STANDARD)
    val detectedAudioScene: StateFlow<CinemaSceneType> = _detectedAudioScene.asStateFlow()

    private val _isLiveAudioReactive = MutableStateFlow(false)
    val isLiveAudioReactive: StateFlow<Boolean> = _isLiveAudioReactive.asStateFlow()

    private var lastBassAverage = 0f
    private var calmFrames = 0
    private var lastImpactHoldUntilMs = 0L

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
                            _beatLevel.value = (_beatLevel.value * 0.52f + normalized * 0.48f).coerceIn(0f, 1f)
                        }

                        override fun onFftDataCapture(
                            visualizer: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (fft == null || fft.size < 16) return
                            // Sub-bass & low-bass bins (indices 1..6) capture explosions, crashes, and punchy drums
                            var lowMagSum = 0.0
                            val maxBin = minOf(7, fft.size / 2 - 1)
                            for (k in 1..maxBin) {
                                val real = fft[2 * k].toDouble()
                                val imag = fft[2 * k + 1].toDouble()
                                lowMagSum += hypot(real, imag)
                            }
                            val bassNorm = ((lowMagSum / (maxBin * 72.0)).toFloat()).coerceIn(0f, 1f)
                            val delta = (bassNorm - lastBassAverage).coerceAtLeast(0f)
                            lastBassAverage = lastBassAverage * 0.80f + bassNorm * 0.20f
                            _bassImpactLevel.value = (_bassImpactLevel.value * 0.45f + bassNorm * 0.55f).coerceIn(0f, 1f)

                            val now = System.currentTimeMillis()
                            when {
                                // Sharp sub-bass crash/explosion transient -> Vehicle Flip / Crash Shake FX
                                bassNorm > 0.78f && delta > 0.22f -> {
                                    calmFrames = 0
                                    lastImpactHoldUntilMs = now + 2_200L
                                    _detectedAudioScene.value = CinemaSceneType.VEHICLE_CRASH_FLIP
                                }
                                // Sustained high-energy action/thriller pulse
                                bassNorm > 0.54f && _beatLevel.value > 0.48f && now > lastImpactHoldUntilMs -> {
                                    calmFrames = 0
                                    lastImpactHoldUntilMs = now + 1_600L
                                    _detectedAudioScene.value = CinemaSceneType.ACTION_KILLING
                                }
                                // Soft sustained melodic romance audio
                                _beatLevel.value in 0.14f..0.34f && bassNorm < 0.36f && now > lastImpactHoldUntilMs -> {
                                    calmFrames++
                                    if (calmFrames >= 14) {
                                        _detectedAudioScene.value = CinemaSceneType.ROMANTIC_SLOW_MO
                                    }
                                }
                                now > lastImpactHoldUntilMs -> {
                                    if (_beatLevel.value < 0.08f) {
                                        calmFrames = 0
                                        _detectedAudioScene.value = CinemaSceneType.AUTO_STANDARD
                                    }
                                }
                            }
                        }
                    },
                    Visualizer.getMaxCaptureRate() / 2,
                    true,
                    true
                )
                this.enabled = true
            }
            visualizer = viz
            _isLiveAudioReactive.value = true
        }.onFailure {
            _isLiveAudioReactive.value = false
            _beatLevel.value = 0f
            _bassImpactLevel.value = 0f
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
        _bassImpactLevel.value = 0f
        _detectedAudioScene.value = CinemaSceneType.AUTO_STANDARD
    }
}
