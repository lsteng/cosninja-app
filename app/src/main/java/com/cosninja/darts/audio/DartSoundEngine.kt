package com.cosninja.darts.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight procedural sound effects engine for dart flights, board impacts, bullseyes,
 * and match completion fanfare. Uses PCM AudioTrack synthesis with safe ToneGenerator fallback.
 */
class DartSoundEngine {

    @Volatile
    var isMuted: Boolean = false

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun playThrowWhoosh() {
        if (isMuted) return
        scope.launch {
            playSynthesized(durationMs = 150) { t, progress ->
                val noise = (Random.nextFloat() * 2f - 1f) * 0.35f
                val sweepFreq = 900.0 - 650.0 * progress
                val tone = sin(2.0 * PI * sweepFreq * t).toFloat() * 0.30f
                val env = sin(PI * progress).toFloat()
                (noise + tone) * env * 0.7f
            }
        }
    }

    fun playHit(points: Int) {
        if (isMuted) return
        scope.launch {
            when {
                points >= 10 -> {
                    // Crisp metallic bullseye chime + solid impact
                    playSynthesized(durationMs = 320) { t, progress ->
                        val thud = sin(2.0 * PI * 140.0 * t).toFloat() * exp(-progress * 18.0).toFloat() * 0.6f
                        val chime1 = sin(2.0 * PI * 880.0 * t).toFloat() * exp(-progress * 6.0).toFloat() * 0.45f
                        val chime2 = sin(2.0 * PI * 1318.5 * t).toFloat() * exp(-progress * 5.0).toFloat() * 0.35f
                        (thud + chime1 + chime2) * 0.8f
                    }
                }
                points > 0 -> {
                    // Wooden dojo board thud + subtle pitch by ring value
                    val accentFreq = 260.0 + points * 35.0
                    playSynthesized(durationMs = 160) { t, progress ->
                        val thud = sin(2.0 * PI * 125.0 * t).toFloat() * exp(-progress * 16.0).toFloat() * 0.75f
                        val ping = sin(2.0 * PI * accentFreq * t).toFloat() * exp(-progress * 12.0).toFloat() * 0.35f
                        (thud + ping) * 0.8f
                    }
                }
                else -> {
                    // Dull low miss thud
                    playSynthesized(durationMs = 140) { t, progress ->
                        val low = sin(2.0 * PI * 85.0 * t).toFloat() * exp(-progress * 14.0).toFloat()
                        low * 0.5f
                    }
                }
            }
        }
    }

    fun playGameOver(isDraw: Boolean) {
        if (isMuted) return
        scope.launch {
            val notes = if (isDraw) {
                doubleArrayOf(440.0, 440.0, 392.0)
            } else {
                doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
            }
            playSynthesized(durationMs = 520) { t, progress ->
                val idx = ((progress * notes.size).toInt()).coerceIn(0, notes.lastIndex)
                val localProgress = (progress * notes.size) - idx
                val freq = notes[idx]
                val env = exp(-localProgress * 3.5).toFloat()
                sin(2.0 * PI * freq * t).toFloat() * env * 0.55f
            }
        }
    }

    fun release() {
        scope.cancel()
    }

    private fun playSynthesized(durationMs: Int, sampleAt: (timeSec: Double, progress: Double) -> Float) {
        val played = runCatching {
            val sampleRate = 22050
            val numSamples = (sampleRate * durationMs) / 1000
            val pcm = ShortArray(numSamples)
            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val progress = i.toDouble() / numSamples
                val value = sampleAt(t, progress).coerceIn(-1f, 1f)
                pcm[i] = (value * Short.MAX_VALUE).toInt().toShort()
            }

            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(numSamples * 2)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 40L)
            track.stop()
            track.release()
            true
        }.getOrDefault(false)

        if (!played) {
            runCatching {
                val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 65)
                tone.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
                Thread.sleep(150L)
                tone.release()
            }
        }
    }
}
