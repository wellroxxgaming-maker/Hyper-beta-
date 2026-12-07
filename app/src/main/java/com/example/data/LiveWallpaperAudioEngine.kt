package com.example.data

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private const val TAG = "LiveWallpaperAudio"
private const val SAMPLE_RATE = 22050

/**
 * Ultra-lightweight procedural ambient soundscape player for Live Motion wallpapers
 * with independent volume control (0.0f - 1.0f) and automatic pause on background.
 */
class LiveWallpaperAudioEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playJob: Job? = null
    @Volatile
    private var currentVolume: Float = 0.45f
    private var activeProfile: AmbientSoundProfile = AmbientSoundProfile.NONE

    fun updateState(
        profile: AmbientSoundProfile,
        soundEnabled: Boolean,
        volume: Float,
        isLauncherVisible: Boolean
    ) {
        currentVolume = volume.coerceIn(0f, 1f)
        val shouldPlay = isLauncherVisible && soundEnabled && currentVolume > 0.01f && profile != AmbientSoundProfile.NONE

        if (!shouldPlay) {
            stop()
            return
        }

        if (activeProfile == profile && playJob?.isActive == true) {
            return
        }

        stop()
        activeProfile = profile
        startProfileLoop(profile)
    }

    private fun startProfileLoop(profile: AmbientSoundProfile) {
        playJob = scope.launch {
            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()

                val buffer = ShortArray(2048)
                var phase1 = 0.0
                var phase2 = 0.0
                var lpState = 0.0
                var lfoPhase = 0.0

                while (isActive) {
                    val vol = currentVolume.toDouble()
                    for (i in buffer.indices) {
                        lfoPhase += 2.0 * PI * 0.14 / SAMPLE_RATE
                        val swell = 0.65 + 0.35 * sin(lfoPhase)

                        val sample = when (profile) {
                            AmbientSoundProfile.ALPINE_WIND -> {
                                val white = Random.nextDouble(-1.0, 1.0)
                                lpState += 0.035 * (white - lpState)
                                lpState * 0.55 * swell
                            }
                            AmbientSoundProfile.HEARTH_CRACKLE -> {
                                val white = Random.nextDouble(-1.0, 1.0)
                                lpState += 0.06 * (white - lpState)
                                val pop = if (Random.nextFloat() < 0.0014f) Random.nextDouble(-0.9, 0.9) else 0.0
                                (lpState * 0.42 + pop * 0.38) * swell
                            }
                            AmbientSoundProfile.NIGHT_LOFI -> {
                                phase1 += 2.0 * PI * 110.0 / SAMPLE_RATE
                                phase2 += 2.0 * PI * 164.81 / SAMPLE_RATE
                                (sin(phase1) * 0.24 + sin(phase2) * 0.14) * swell
                            }
                            AmbientSoundProfile.PRISM_SYNTH -> {
                                phase1 += 2.0 * PI * 130.81 / SAMPLE_RATE
                                phase2 += 2.0 * PI * 196.0 / SAMPLE_RATE
                                (sin(phase1) * 0.22 + sin(phase2) * 0.16) * swell
                            }
                            AmbientSoundProfile.NONE -> 0.0
                        }
                        val scaled = (sample * vol * 16000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        buffer[i] = scaled.toShort()
                    }
                    track.write(buffer, 0, buffer.size)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Live wallpaper ambient audio unavailable on this TV box", e)
            } finally {
                runCatching {
                    track?.pause()
                    track?.flush()
                    track?.stop()
                    track?.release()
                }
            }
        }
    }

    fun stop() {
        activeProfile = AmbientSoundProfile.NONE
        playJob?.cancel()
        playJob = null
    }
}
