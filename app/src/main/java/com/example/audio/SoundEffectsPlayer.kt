package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEffectsPlayer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050

    @Volatile
    var enabled: Boolean = true

    fun playMarkX() {
        if (!enabled) return
        playToneSequence(
            listOf(ToneSpec(freqHz = 520.0, durationMs = 26, amplitude = 0.14, decay = 18.0))
        )
    }

    fun playPlaceCrown() {
        if (!enabled) return
        playToneSequence(
            listOf(
                ToneSpec(freqHz = 587.33, durationMs = 70, amplitude = 0.22, decay = 8.0), // D5
                ToneSpec(freqHz = 880.0, durationMs = 110, amplitude = 0.20, decay = 7.0), // A5
            ),
            overlapMs = 35,
        )
    }

    fun playClear() {
        if (!enabled) return
        playToneSequence(
            listOf(ToneSpec(freqHz = 360.0, durationMs = 28, amplitude = 0.12, decay = 16.0))
        )
    }

    fun playConflict() {
        if (!enabled) return
        playToneSequence(
            listOf(
                ToneSpec(freqHz = 196.0, durationMs = 80, amplitude = 0.24, decay = 9.0),
                ToneSpec(freqHz = 174.61, durationMs = 110, amplitude = 0.22, decay = 8.0),
            ),
            overlapMs = 20,
        )
    }

    fun playHint() {
        if (!enabled) return
        playToneSequence(
            listOf(
                ToneSpec(freqHz = 783.99, durationMs = 65, amplitude = 0.18, decay = 10.0), // G5
                ToneSpec(freqHz = 1046.50, durationMs = 130, amplitude = 0.20, decay = 6.5), // C6
            ),
            overlapMs = 25,
        )
    }

    fun playVictory() {
        if (!enabled) return
        playToneSequence(
            listOf(
                ToneSpec(freqHz = 523.25, durationMs = 90, amplitude = 0.20, decay = 7.0), // C5
                ToneSpec(freqHz = 659.25, durationMs = 90, amplitude = 0.20, decay = 7.0), // E5
                ToneSpec(freqHz = 783.99, durationMs = 95, amplitude = 0.22, decay = 6.5), // G5
                ToneSpec(freqHz = 1046.50, durationMs = 220, amplitude = 0.24, decay = 4.5), // C6
            ),
            overlapMs = 30,
        )
    }

    private data class ToneSpec(
        val freqHz: Double,
        val durationMs: Int,
        val amplitude: Double,
        val decay: Double,
    )

    private fun playToneSequence(specs: List<ToneSpec>, overlapMs: Int = 0) {
        scope.launch {
            runCatching {
                val overlapSamples = (sampleRate * overlapMs) / 1000
                var totalSamples = 0
                val offsets = IntArray(specs.size)
                for (i in specs.indices) {
                    offsets[i] = totalSamples
                    val len = (sampleRate * specs[i].durationMs) / 1000
                    totalSamples += if (i < specs.lastIndex) (len - overlapSamples).coerceAtLeast(1) else len
                }
                if (totalSamples <= 0) return@runCatching

                val mix = DoubleArray(totalSamples)
                for (i in specs.indices) {
                    val spec = specs[i]
                    val len = (sampleRate * spec.durationMs) / 1000
                    val start = offsets[i]
                    for (s in 0 until len) {
                        val t = s.toDouble() / sampleRate
                        val attack = (s / (sampleRate * 0.004)).coerceAtMost(1.0)
                        val env = attack * exp(-spec.decay * t)
                        val fundamental = sin(2.0 * PI * spec.freqHz * t)
                        val overtone = 0.25 * sin(2.0 * PI * spec.freqHz * 2.0 * t)
                        mix[start + s] += spec.amplitude * env * (fundamental + overtone)
                    }
                }

                val pcm = ShortArray(totalSamples) { idx ->
                    val clamped = mix[idx].coerceIn(-0.95, 0.95)
                    (clamped * Short.MAX_VALUE).toInt().toShort()
                }

                val bufferBytes = pcm.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                val sleepMs = (totalSamples * 1000L / sampleRate) + 40L
                kotlinx.coroutines.delay(sleepMs)
                track.stop()
                track.release()
            }
        }
    }
}
