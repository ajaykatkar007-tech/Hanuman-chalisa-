package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Offline PCM audio synthesizer providing a warm Indian Tanpura drone (Pa-Sa-Sa-sa)
 * and a metallic temple bell (मंदिर घंटा) chime with zero external audio dependencies.
 */
class TanpuraSynthesizer {

    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var droneVolume: Float = 0.35f

    @Volatile
    private var isDroneRunning: Boolean = false

    private var droneJob: Job? = null
    private var bellJob: Job? = null

    fun setVolume(volume: Float) {
        droneVolume = volume.coerceIn(0f, 1f)
    }

    fun startDrone(volume: Float = droneVolume) {
        droneVolume = volume.coerceIn(0f, 1f)
        if (isDroneRunning) return
        isDroneRunning = true

        droneJob = scope.launch {
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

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
                    .setBufferSizeInBytes(minBuffer * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()

                // Tanpura tuned to C# (Kali Ek) — classical devotional pitch
                val cycleSeconds = 6.0
                val cycleSamples = (sampleRate * cycleSeconds).toInt()
                // Strings plucked at intervals: Pa (0.0s), High Sa (1.5s), High Sa (3.0s), Low Sa (4.5s)
                val pluckFreqs = doubleArrayOf(103.83, 138.59, 138.59, 69.30)
                val pluckStarts = doubleArrayOf(0.0, 1.5, 3.0, 4.5)

                val chunkSize = 1024
                val buffer = ShortArray(chunkSize)
                var sampleIndex = 0L

                while (isActive && isDroneRunning) {
                    val vol = droneVolume * 0.24f // Keep warm and non-fatiguing beneath voice
                    for (i in 0 until chunkSize) {
                        val posInCycle = (sampleIndex % cycleSamples).toDouble() / sampleRate.toDouble()
                        var sample = 0.0

                        for (s in pluckFreqs.indices) {
                            var dt = posInCycle - pluckStarts[s]
                            if (dt < 0) dt += cycleSeconds
                            // Gentle plucked attack & long shimmering jawari decay
                            val attack = (dt / 0.045).coerceIn(0.0, 1.0)
                            val decay = exp(-dt * 0.65)
                            val env = attack * decay
                            val f = pluckFreqs[s]
                            val phase = 2.0 * PI * f * (sampleIndex.toDouble() / sampleRate.toDouble())
                            // Rich harmonic profile characteristic of tanpura jawari
                            val wave = 0.58 * sin(phase) +
                                0.26 * sin(2.0 * phase + 0.3) +
                                0.14 * sin(3.0 * phase + 0.7) +
                                0.09 * sin(4.0 * phase + 1.1) +
                                0.05 * sin(5.0 * phase + 1.5)
                            sample += env * wave
                        }

                        // Soft breathing low foundation drone pad
                        val t = sampleIndex.toDouble() / sampleRate.toDouble()
                        val subtleSwell = 0.85 + 0.15 * sin(2.0 * PI * 0.12 * t)
                        val pad = 0.18 * sin(2.0 * PI * 69.30 * t) + 0.12 * sin(2.0 * PI * 138.59 * t)
                        val mixed = (sample * 0.42 + pad * subtleSwell) * vol

                        buffer[i] = (mixed.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
                        sampleIndex++
                    }

                    track.write(buffer, 0, chunkSize)
                }
            } catch (_: Exception) {
                // Gracefully stop if audio output isn't available
            } finally {
                isDroneRunning = false
                try {
                    track?.pause()
                    track?.flush()
                    track?.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun stopDrone() {
        isDroneRunning = false
        droneJob?.cancel()
        droneJob = null
    }

    fun playTempleBell(volume: Float = 0.55f) {
        bellJob?.cancel()
        bellJob = scope.launch {
            val durationSec = 2.4
            val numSamples = (sampleRate * durationSec).toInt()
            val pcm = ShortArray(numSamples)

            // Brass temple bell resonant modes (authentic slightly inharmonic partials)
            val baseFreq = 528.0
            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate.toDouble()
                val attack = (t / 0.008).coerceIn(0.0, 1.0)
                val valBell = attack * (
                    0.50 * sin(2.0 * PI * baseFreq * t) * exp(-t * 1.45) +
                        0.28 * sin(2.0 * PI * baseFreq * 2.01 * t) * exp(-t * 2.2) +
                        0.18 * sin(2.0 * PI * baseFreq * 2.756 * t) * exp(-t * 3.1) +
                        0.12 * sin(2.0 * PI * baseFreq * 4.07 * t) * exp(-t * 4.2) +
                        0.06 * sin(2.0 * PI * baseFreq * 5.42 * t) * exp(-t * 5.8)
                    )
                val scaled = valBell * volume.coerceIn(0.1f, 1f) * 0.55
                pcm[i] = (scaled.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
            }

            var track: AudioTrack? = null
            try {
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                kotlinx.coroutines.delay((durationSec * 1000).toLong() + 120L)
            } catch (_: Exception) {
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun release() {
        stopDrone()
        bellJob?.cancel()
        bellJob = null
    }
}
