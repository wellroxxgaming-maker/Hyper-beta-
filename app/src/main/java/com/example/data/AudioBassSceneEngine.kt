package com.example.data

import android.media.AudioManager
import android.media.ToneGenerator
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer

/**
 * TV Audio DSP & Scene Engine:
 * - Boosts TV / Bluetooth speaker Bass when Music Mode or Emotional/Sad Cinema Mode is active.
 * - Plays a crisp subtle sound cue when Wi-Fi connects cleanly.
 * Safely catches hardware/firmware DSP limitations on budget arm7/arm64 Android TV boxes.
 */
class AudioBassSceneEngine {

    private var bassBoost: BassBoost? = null
    private var equalizer: Equalizer? = null

    fun applySceneAudio(
        cinematicMode: Boolean,
        musicMode: Boolean,
        signalMode: EdgeSignalMode,
        bluetoothSpeakerConnected: Boolean
    ) {
        val wantDeepBass = signalMode == EdgeSignalMode.SAD_BASS_DEEP ||
            (musicMode && bluetoothSpeakerConnected)
        val wantPunchyAudio = cinematicMode || musicMode || signalMode == EdgeSignalMode.MUSIC_RGB

        if (!wantDeepBass && !wantPunchyAudio) {
            releaseDsp()
            return
        }

        runCatching {
            if (bassBoost == null) {
                bassBoost = BassBoost(0, 0)
            }
            val strength: Short = when {
                signalMode == EdgeSignalMode.SAD_BASS_DEEP -> 920
                musicMode && bluetoothSpeakerConnected -> 880
                musicMode -> 700
                cinematicMode -> 760
                else -> 550
            }
            bassBoost?.enabled = true
            if (bassBoost?.strengthSupported == true) {
                bassBoost?.setStrength(strength)
            }
        }

        runCatching {
            if (equalizer == null) {
                equalizer = Equalizer(0, 0)
            }
            equalizer?.let { eq ->
                eq.enabled = true
                val bands = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                val maxLevel = range[1].toInt()
                if (bands >= 3) {
                    val bassGain = if (wantDeepBass) (maxLevel * 0.78f).toInt() else (maxLevel * 0.45f).toInt()
                    eq.setBandLevel(0.toShort(), bassGain.toShort())
                    val trebleGain = if (musicMode) (maxLevel * 0.35f).toInt() else (maxLevel * 0.2f).toInt()
                    eq.setBandLevel((bands - 1).toShort(), trebleGain.toShort())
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
            equalizer?.enabled = false
            equalizer?.release()
        }
        equalizer = null
    }
}
