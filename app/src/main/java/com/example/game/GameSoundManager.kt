package com.example.game

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.sin

object GameSoundManager {
    private val scope = CoroutineScope(Dispatchers.Default)
    private const val SAMPLE_RATE = 22050

    var isSoundEnabled: Boolean = true

    fun playLaser() {
        if (!isSoundEnabled) return
        scope.launch {
            try {
                // Generate a laser sweep frequency from 800Hz down to 200Hz in 0.12 seconds
                val duration = 0.12f
                val numSamples = (duration * SAMPLE_RATE).toInt()
                val samples = FloatArray(numSamples)
                
                for (i in 0 until numSamples) {
                    val t = i.toFloat() / SAMPLE_RATE
                    // Interpolate frequency exponentially down
                    val freq = 800f - (t / duration) * 600f
                    samples[i] = sin(2.0 * Math.PI * freq * t).toFloat()
                }
                playBuffer(samples, 0.5f)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun playExplosion() {
        if (!isSoundEnabled) return
        scope.launch {
            try {
                // Low pitched frequency sweeps and white noise decay
                val duration = 0.35f
                val numSamples = (duration * SAMPLE_RATE).toInt()
                val samples = FloatArray(numSamples)
                
                for (i in 0 until numSamples) {
                    val t = i.toFloat() / SAMPLE_RATE
                    val progress = t / duration
                    val noise = (Math.random() * 2.0 - 1.0).toFloat()
                    val bassFreq = 180f * (1f - progress)
                    val bassWave = sin(2.0 * Math.PI * bassFreq * t).toFloat()
                    // Blending noise and bass wave, applying decay envelope
                    samples[i] = (bassWave * 0.3f + noise * 0.7f) * (1f - progress)
                }
                playBuffer(samples, 0.7f)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun playShield() {
        if (!isSoundEnabled) return
        scope.launch {
            try {
                // Sweep upward frequency from 220Hz to 880Hz
                val duration = 0.25f
                val numSamples = (duration * SAMPLE_RATE).toInt()
                val samples = FloatArray(numSamples)
                
                for (i in 0 until numSamples) {
                    val t = i.toFloat() / SAMPLE_RATE
                    val progress = t / duration
                    val freq = 220f + progress * 660f
                    samples[i] = sin(2.0 * Math.PI * freq * t).toFloat() * (1f - progress)
                }
                playBuffer(samples, 0.4f)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun playPlasma() {
        if (!isSoundEnabled) return
        scope.launch {
            try {
                // Massive raw energy blast rumble sound
                val duration = 0.6f
                val numSamples = (duration * SAMPLE_RATE).toInt()
                val samples = FloatArray(numSamples)
                
                for (i in 0 until numSamples) {
                    val t = i.toFloat() / SAMPLE_RATE
                    val progress = t / duration
                    
                    val freq1 = 200f * (1f - progress)
                    val freq2 = 100f * (1f - progress)
                    
                    val wave = (sin(2.0 * Math.PI * freq1 * t) + 0.5 * sin(2.0 * Math.PI * freq2 * t)).toFloat()
                    val noise = (Math.random() * 2.0 - 1.0).toFloat() * 0.2f
                    
                    samples[i] = (wave + noise) * (1f - progress)
                }
                playBuffer(samples, 0.8f)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun playBuffer(floatBuffer: FloatArray, volume: Float) {
        try {
            // Convert to 16bit PCM bytes with custom volume scaling
            val shortBuffer = ShortArray(floatBuffer.size)
            for (i in floatBuffer.indices) {
                shortBuffer[i] = (floatBuffer[i].coerceIn(-1.0f, 1.0f) * Short.MAX_VALUE * volume).toInt().toShort()
            }
            
            val audioTrack = AudioTrack(
                AudioManager.STREAM_MUSIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                shortBuffer.size * 2,
                AudioTrack.MODE_STATIC
            )
            
            audioTrack.write(shortBuffer, 0, shortBuffer.size)
            audioTrack.play()
            
            // Auto stop/release after the duration expires
            scope.launch {
                val durationMs = (floatBuffer.size.toFloat() / SAMPLE_RATE * 1000).toLong() + 50
                kotlinx.coroutines.delay(durationMs)
                try {
                    audioTrack.stop()
                    audioTrack.release()
                } catch (ignored: Exception) {}
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
