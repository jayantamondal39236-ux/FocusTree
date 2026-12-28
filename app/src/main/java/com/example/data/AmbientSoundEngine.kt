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

/**
 * Lightweight on-device procedural ambient sound engine so FocusTree's
 * Music selector plays gentle real soundscapes with zero network or bundled MP3 bloat.
 */
class AmbientSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playbackJob: Job? = null
    private var currentMode: String = "Off"

    fun setMode(mode: String) {
        if (currentMode == mode && playbackJob?.isActive == true) return
        stop()
        currentMode = mode
        if (mode == "Off") return

        playbackJob = scope.launch {
            val sampleRate = 22050
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            var track: AudioTrack? = null
            try {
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
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuffer)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()
                val samples = ShortArray(1024)
                var lastBrown = 0.0
                var lpState = 0.0
                var phase = 0.0
                val rand = Random(42)

                while (isActive) {
                    when (mode) {
                        "Soft Rain" -> {
                            for (i in samples.indices) {
                                val white = rand.nextDouble(-1.0, 1.0)
                                lpState += 0.14 * (white - lpState)
                                val sample = (lpState * 0.28 * Short.MAX_VALUE).toInt()
                                samples[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                            }
                        }
                        "Brown Noise" -> {
                            for (i in samples.indices) {
                                val white = rand.nextDouble(-1.0, 1.0)
                                lastBrown = (lastBrown + 0.025 * white).coerceIn(-1.0, 1.0)
                                lastBrown *= 0.996
                                val sample = (lastBrown * 0.65 * Short.MAX_VALUE).toInt()
                                samples[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                            }
                        }
                        else -> { // Deep Hum
                            val freq1 = 110.0
                            val freq2 = 164.81
                            for (i in samples.indices) {
                                val s = 0.6 * sin(2.0 * PI * freq1 * phase) + 0.4 * sin(2.0 * PI * freq2 * phase)
                                phase += 1.0 / sampleRate
                                if (phase > 1.0) phase -= 1.0
                                val sample = (s * 0.16 * Short.MAX_VALUE).toInt()
                                samples[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                            }
                        }
                    }
                    track.write(samples, 0, samples.size)
                }
            } catch (e: Exception) {
                Log.w("AmbientSoundEngine", "Ambient audio stopped: ${e.message}")
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun stop() {
        currentMode = "Off"
        playbackJob?.cancel()
        playbackJob = null
    }
}
