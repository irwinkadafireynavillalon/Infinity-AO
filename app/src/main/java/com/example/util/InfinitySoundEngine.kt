package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Motor de Audio Sintetizado PCM 44.1kHz para Infinity / LuX:
 * - Genera tono armónico exclusivo al iniciar la animación de arranque.
 * - Genera sonido de notificación cristalino sin depender de archivos externos.
 */
object InfinitySoundEngine {

    private const val SAMPLE_RATE = 44100
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var isSoundEnabled: Boolean = true

    fun playBootChime() {
        if (!isSoundEnabled) return
        scope.launch {
            // Arpegio metálico ascendente (C5 -> E5 -> G5 -> C6)
            playToneSequence(
                frequencies = doubleArrayOf(523.25, 659.25, 783.99, 1046.50),
                noteDurationMs = 95,
                volume = 0.24
            )
        }
    }

    fun playNotificationChime() {
        if (!isSoundEnabled) return
        scope.launch {
            // Doble pulso armónico cristalino (G5 -> D6)
            playToneSequence(
                frequencies = doubleArrayOf(783.99, 1174.66),
                noteDurationMs = 80,
                volume = 0.20
            )
        }
    }

    private fun playToneSequence(
        frequencies: DoubleArray,
        noteDurationMs: Int,
        volume: Double
    ) {
        runCatching {
            val samplesPerNote = (SAMPLE_RATE * noteDurationMs) / 1000
            val totalSamples = samplesPerNote * frequencies.size
            val pcm = ShortArray(totalSamples)

            frequencies.forEachIndexed { idx, freq ->
                val offset = idx * samplesPerNote
                for (i in 0 until samplesPerNote) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val env = when {
                        i < samplesPerNote * 0.12 -> i / (samplesPerNote * 0.12)
                        i > samplesPerNote * 0.70 -> (samplesPerNote - i) / (samplesPerNote * 0.30)
                        else -> 1.0
                    }.coerceIn(0.0, 1.0)
                    val fundamental = sin(2.0 * PI * freq * t)
                    val shimmerHarmonic = 0.28 * sin(2.0 * PI * (freq * 2.0) * t)
                    val sample = ((fundamental + shimmerHarmonic) * env * volume * Short.MAX_VALUE)
                        .toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    pcm[offset + i] = sample.toShort()
                }
            }

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(pcm.size * 2)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((frequencies.size * noteDurationMs + 80).toLong())
            runCatching {
                track.stop()
                track.release()
            }
        }
    }
}
