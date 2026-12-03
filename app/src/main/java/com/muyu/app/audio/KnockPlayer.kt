package com.muyu.app.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.ArrayDeque
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Short synthesized knocks. No sample files and no microphone permission.
 */
class KnockPlayer {
    private val sampleRate = 44100
    private val executor = Executors.newSingleThreadExecutor()
    private val live = ArrayDeque<AudioTrack>()

    fun playKnock(preset: String, volume: Float, crit: Boolean, milestone: Boolean) {
        if (volume <= 0.001f) return
        executor.execute {
            runCatching {
                play(knockSamples(preset, crit, milestone), volume.coerceIn(0f, 1f))
            }
        }
    }

    fun playTick(kind: String, volume: Float) {
        if (volume <= 0.001f) return
        executor.execute {
            runCatching {
                val freq = if (kind == "count") 620.0 else 880.0
                play(toneSamples(freq, 0.07, 0.004, 0.12), volume.coerceIn(0f, 1f))
            }
        }
    }

    fun release() {
        executor.execute {
            while (live.isNotEmpty()) releaseTrack(live.removeFirst())
        }
        executor.shutdown()
    }

    private fun play(samples: ShortArray, volume: Float) {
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
            .setBufferSizeInBytes(samples.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(samples, 0, samples.size)
        track.setVolume(volume)
        track.play()
        live.addLast(track)
        while (live.size > 5) releaseTrack(live.removeFirst())
    }

    private fun releaseTrack(track: AudioTrack) {
        runCatching {
            track.stop()
            track.release()
        }
    }

    private fun knockSamples(preset: String, crit: Boolean, milestone: Boolean): ShortArray {
        val duration = if (milestone) 0.9 else 0.22
        val count = (sampleRate * duration).toInt()
        val out = ShortArray(count)
        val pitch = (if (crit) 1.16 else 1.0) * (0.97 + Math.random() * 0.06)
        val startFreq = 146.0 * pitch
        for (index in 0 until count) {
            val time = index / sampleRate.toDouble()
            val slide = startFreq * Math.pow(64.0 / startFreq, (time / 0.18).coerceIn(0.0, 1.0))
            var sample = sin(2.0 * PI * slide * time) * envelope(time, 0.006, 0.18) * 0.5
            val noise = (Math.random() * 2.0 - 1.0) * envelope(time, 0.001, 0.07)
            sample += noise * if (preset == "ether") 0.1 else 0.26
            if (preset == "bell") sample += sin(2.0 * PI * 784.0 * time) * envelope(time, 0.012, 0.42) * 0.1
            if (preset == "ether") {
                sample += sin(2.0 * PI * 392.0 * pitch * time) * envelope(time, 0.02, 0.36) * 0.08
            }
            if (milestone) sample += sin(2.0 * PI * 523.25 * time) * envelope(time, 0.02, 0.9) * 0.2
            out[index] = (sample.coerceIn(-1.0, 1.0) * 32767.0).toInt().toShort()
        }
        return out
    }

    private fun toneSamples(freq: Double, duration: Double, attack: Double, amplitude: Double): ShortArray {
        val count = (sampleRate * duration).toInt().coerceAtLeast(1)
        return ShortArray(count) { index ->
            val time = index / sampleRate.toDouble()
            val sample = sin(2.0 * PI * freq * time) * envelope(time, attack, duration) * amplitude
            (sample.coerceIn(-1.0, 1.0) * 32767.0).toInt().toShort()
        }
    }

    private fun envelope(time: Double, attack: Double, duration: Double): Double {
        if (time >= duration || duration <= 0.0) return 0.0
        if (time < attack) return time / attack
        return exp(-6.0 * (time - attack) / (duration - attack))
    }
}
