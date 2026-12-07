package com.example.data

import android.media.AudioManager
import android.media.ToneGenerator
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import kotlin.math.abs

/**
 * Full Room-Filling Cinema Audio DSP & Surround Engine:
 * - BassBoost (deep cinema sub-bass for Action, Vehicle Crash & Bluetooth speakers)
 * - Virtualizer (3D room-filling surround sound widening across the living room)
 * - PresetReverb (subtle warm room acoustic reflection for theater immersion)
 * - 5-Band Equalizer (scene-aware shaping + stereo balance clarity)
 * Attached to global output session 0 so it enhances Inbuilt SmartTube AND any external TV movie app!
 */
class AudioBassSceneEngine {

    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var equalizer: Equalizer? = null
    private var presetReverb: PresetReverb? = null

    fun applySceneAudio(
        cinematicMode: Boolean,
        musicMode: Boolean,
        signalMode: EdgeSignalMode,
        bluetoothSpeakerConnected: Boolean,
        cinemaScene: CinemaSceneType = CinemaSceneType.AUTO_STANDARD,
        bassPercent: Int = 82,
        surroundPercent: Int = 85,
        stereoBalance: Float = 0f,
        cinemaAiEnabled: Boolean = false
    ) {
        val wantCinemaSurround = cinematicMode || cinemaAiEnabled || cinemaScene != CinemaSceneType.AUTO_STANDARD
        val wantDeepBass = signalMode == EdgeSignalMode.SAD_BASS_DEEP ||
            cinemaScene == CinemaSceneType.VEHICLE_CRASH_FLIP ||
            cinemaScene == CinemaSceneType.ACTION_KILLING ||
            cinemaScene == CinemaSceneType.DRAMATIC_BASS ||
            (musicMode && bluetoothSpeakerConnected)
        val wantPunchyAudio = wantCinemaSurround || musicMode || signalMode == EdgeSignalMode.MUSIC_RGB

        if (!wantDeepBass && !wantPunchyAudio) {
            releaseDsp()
            return
        }

        // 1. Hardware BassBoost (0..1000)
        runCatching {
            if (bassBoost == null) {
                bassBoost = BassBoost(0, 0)
            }
            val baseStrength = (bassPercent.coerceIn(0, 100) * 10)
            val sceneBoost = when (cinemaScene) {
                CinemaSceneType.VEHICLE_CRASH_FLIP -> 1000
                CinemaSceneType.ACTION_KILLING -> (baseStrength + 140).coerceAtMost(1000)
                CinemaSceneType.DRAMATIC_BASS -> (baseStrength + 120).coerceAtMost(1000)
                CinemaSceneType.ROMANTIC_SLOW_MO -> (baseStrength * 0.72f).toInt().coerceIn(320, 780)
                CinemaSceneType.AUTO_STANDARD -> when {
                    signalMode == EdgeSignalMode.SAD_BASS_DEEP -> 920
                    musicMode && bluetoothSpeakerConnected -> 880
                    cinematicMode -> baseStrength
                    else -> (baseStrength * 0.75f).toInt()
                }
            }.coerceIn(0, 1000).toShort()

            bassBoost?.enabled = true
            if (bassBoost?.strengthSupported == true) {
                bassBoost?.setStrength(sceneBoost)
            }
        }

        // 2. 3D Room-Filling Surround Virtualizer (0..1000)
        runCatching {
            if (virtualizer == null) {
                virtualizer = Virtualizer(0, 0)
            }
            val surroundStrength = when (cinemaScene) {
                CinemaSceneType.VEHICLE_CRASH_FLIP -> 1000
                CinemaSceneType.ACTION_KILLING -> (surroundPercent * 10 + 100).coerceAtMost(1000)
                CinemaSceneType.ROMANTIC_SLOW_MO -> (surroundPercent * 9).coerceIn(450, 920)
                else -> (surroundPercent * 10).coerceIn(0, 1000)
            }.toShort()
            virtualizer?.enabled = surroundPercent > 5
            if (virtualizer?.strengthSupported == true) {
                virtualizer?.setStrength(surroundStrength)
            }
        }

        // 3. Subtle Living-Room Spatial Acoustics (PresetReverb)
        runCatching {
            if (presetReverb == null) {
                presetReverb = PresetReverb(0, 0)
            }
            presetReverb?.let { rev ->
                val wantRoom = wantCinemaSurround && surroundPercent >= 40
                rev.enabled = wantRoom
                if (wantRoom) {
                    rev.preset = when (cinemaScene) {
                        CinemaSceneType.ROMANTIC_SLOW_MO -> PresetReverb.PRESET_MEDIUMROOM
                        CinemaSceneType.VEHICLE_CRASH_FLIP,
                        CinemaSceneType.ACTION_KILLING -> PresetReverb.PRESET_LARGEHALL
                        else -> PresetReverb.PRESET_SMALLROOM
                    }
                }
            }
        }

        // 4. 5-Band Scene Equalizer + Spatial Balance Clarity
        runCatching {
            if (equalizer == null) {
                equalizer = Equalizer(0, 0)
            }
            equalizer?.let { eq ->
                eq.enabled = true
                val bands = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                val maxLevel = range[1].toInt()
                val minLevel = range[0].toInt()
                val balanceOffsetFactor = (1f - abs(stereoBalance) * 0.12f).coerceIn(0.85f, 1f)

                if (bands >= 3) {
                    val bassFactor = when (cinemaScene) {
                        CinemaSceneType.VEHICLE_CRASH_FLIP -> 0.95f
                        CinemaSceneType.ACTION_KILLING -> 0.85f
                        CinemaSceneType.DRAMATIC_BASS -> 0.82f
                        CinemaSceneType.ROMANTIC_SLOW_MO -> 0.48f
                        CinemaSceneType.AUTO_STANDARD -> if (wantDeepBass) 0.78f else 0.56f
                    } * (bassPercent / 100f).coerceIn(0.25f, 1.1f)

                    val midFactor = when (cinemaScene) {
                        CinemaSceneType.ROMANTIC_SLOW_MO -> 0.36f // warm intimate vocals
                        CinemaSceneType.ACTION_KILLING -> 0.25f
                        CinemaSceneType.VEHICLE_CRASH_FLIP -> 0.18f
                        else -> 0.22f
                    }

                    val trebleFactor = when (cinemaScene) {
                        CinemaSceneType.VEHICLE_CRASH_FLIP -> 0.62f // crisp glass/metal impact
                        CinemaSceneType.ACTION_KILLING -> 0.52f
                        CinemaSceneType.ROMANTIC_SLOW_MO -> 0.28f
                        else -> if (musicMode) 0.42f else 0.30f
                    } * balanceOffsetFactor

                    eq.setBandLevel(0.toShort(), (maxLevel * bassFactor).toInt().coerceIn(minLevel, maxLevel).toShort())
                    if (bands >= 5) {
                        eq.setBandLevel(1.toShort(), (maxLevel * bassFactor * 0.68f).toInt().coerceIn(minLevel, maxLevel).toShort())
                        eq.setBandLevel(2.toShort(), (maxLevel * midFactor).toInt().coerceIn(minLevel, maxLevel).toShort())
                        eq.setBandLevel(3.toShort(), (maxLevel * trebleFactor * 0.72f).toInt().coerceIn(minLevel, maxLevel).toShort())
                    }
                    eq.setBandLevel((bands - 1).toShort(), (maxLevel * trebleFactor).toInt().coerceIn(minLevel, maxLevel).toShort())
                }
            }
        }
    }

    fun playWifiConnectedTone() {
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 55)
            tone.startTone(ToneGenerator.TONE_PROP_ACK, 160)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(
                { runCatching { tone.release() } },
                280L
            )
        }
    }

    fun releaseDsp() {
        runCatching {
            bassBoost?.enabled = false
            bassBoost?.release()
        }
        bassBoost = null
        runCatching {
            virtualizer?.enabled = false
            virtualizer?.release()
        }
        virtualizer = null
        runCatching {
            presetReverb?.enabled = false
            presetReverb?.release()
        }
        presetReverb = null
        runCatching {
            equalizer?.enabled = false
            equalizer?.release()
        }
        equalizer = null
    }
}
