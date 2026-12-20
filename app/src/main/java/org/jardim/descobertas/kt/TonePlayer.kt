// Sintetizador leve de notas pentatônicas (marimba suave) sem dependências externas.
package org.jardim.descobertas.kt

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class TonePlayer {
    @Volatile var enabled: Boolean = true

    private val sampleRate = 22050
    private val notes = doubleArrayOf(523.25, 587.33, 659.25, 783.99) // C5, D5, E5, G5
    private val executor = Executors.newSingleThreadExecutor()

    private fun synth(freq: Double, durationMs: Int, volume: Double = 0.45): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val samples = ShortArray(count)
        val attackSamples = (sampleRate * 0.008).toInt().coerceAtLeast(1)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = if (i < attackSamples) i.toDouble() / attackSamples else exp(-5.2 * t / (durationMs / 1000.0))
            val wave = sin(2.0 * PI * freq * t) + 0.18 * sin(4.0 * PI * freq * t)
            samples[i] = (wave * env * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return samples
    }

    private fun writeTrack(pcm: ShortArray) {
        if (!enabled || pcm.isEmpty()) return
        runCatching {
            val byteSize = pcm.size * 2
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
                .setBufferSizeInBytes(byteSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            val waitMs = (pcm.size * 1000L) / sampleRate + 30L
            Thread.sleep(waitMs)
            track.stop()
            track.release()
        }
    }

    fun playNote(index: Int, durationMs: Int = 280) {
        if (!enabled) return
        val freq = notes[index.coerceIn(0, notes.lastIndex)]
        executor.execute { writeTrack(synth(freq, durationMs)) }
    }

    fun playSuccess() {
        if (!enabled) return
        executor.execute {
            val a = synth(523.25, 110, 0.35)
            val b = synth(659.25, 110, 0.35)
            val c = synth(783.99, 240, 0.38)
            val all = ShortArray(a.size + b.size + c.size)
            a.copyInto(all, 0)
            b.copyInto(all, a.size)
            c.copyInto(all, a.size + b.size)
            writeTrack(all)
        }
    }

    fun playRetry() {
        if (!enabled) return
        executor.execute { writeTrack(synth(293.66, 170, 0.25)) } // D4 suave
    }

    fun release() {
        executor.shutdownNow()
    }
}
