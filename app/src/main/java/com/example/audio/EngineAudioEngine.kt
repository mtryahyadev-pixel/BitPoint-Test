package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Low-latency procedural 4-cylinder engine sound synthesizer using AudioTrack.
 * Smoothly modulates pitch, harmonic rumble, low-RPM stall shudder, and one-shot
 * shift/grind/stall/starter/pass SFX without choppy looping clips.
 */
class EngineAudioEngine {

    private val sampleRate = 22050
    private val running = AtomicBoolean(false)
    private var workerThread: Thread? = null

    @Volatile private var enabled = true
    @Volatile private var targetRpm = 860f
    @Volatile private var targetThrottle = 0f
    @Volatile private var targetShudder = 0f
    @Volatile private var isStalled = false
    @Volatile private var isCranking = false
    @Volatile private var inBiteHum = false

    // One-shot effect timers (in samples)
    @Volatile private var shiftSamples = 0
    @Volatile private var grindSamples = 0
    @Volatile private var stallSamples = 0
    @Volatile private var chimeSamples = 0

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
    }

    fun updateTelemetry(
        rpm: Float,
        throttle: Float,
        shudder: Float,
        stalled: Boolean,
        cranking: Boolean,
        biteZoneActive: Boolean,
    ) {
        targetRpm = rpm
        targetThrottle = throttle
        targetShudder = shudder
        isStalled = stalled
        isCranking = cranking
        inBiteHum = biteZoneActive
    }

    fun playShiftClick() {
        shiftSamples = (sampleRate * 0.06f).toInt()
    }

    fun playGearGrind() {
        grindSamples = (sampleRate * 0.24f).toInt()
    }

    fun playStallClunk() {
        stallSamples = (sampleRate * 0.28f).toInt()
    }

    fun playPassChime() {
        chimeSamples = (sampleRate * 0.55f).toInt()
    }

    fun start() {
        if (running.getAndSet(true)) return
        workerThread = thread(start = true, isDaemon = true, name = "BitePointAudio") {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(2048)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormatBuilderCompat.buildMono16(sampleRate)
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                running.set(false)
                return@thread
            }

            try {
                track.play()
                val chunk = ShortArray(512)
                var phase = 0.0
                var subPhase = 0.0
                var smoothedRpm = targetRpm.toDouble()
                var lastNoise = 0.0
                var chimePhase = 0.0

                while (running.get()) {
                    val active = enabled
                    for (i in chunk.indices) {
                        var sample = 0.0

                        if (active) {
                            smoothedRpm += (targetRpm - smoothedRpm) * 0.0025

                            if (!isStalled && smoothedRpm > 120.0) {
                                // 4-cylinder firing frequency ≈ rpm / 30
                                val baseFreq = (smoothedRpm / 28.0).coerceIn(18.0, 260.0)
                                phase += 2.0 * PI * baseFreq / sampleRate
                                subPhase += PI * baseFreq / sampleRate
                                if (phase > 2.0 * PI) phase -= 2.0 * PI
                                if (subPhase > 2.0 * PI) subPhase -= 2.0 * PI

                                val load = 0.35 + targetThrottle * 0.65
                                val engineWave =
                                    sin(phase) * 0.50 +
                                        sin(phase * 2.0) * (0.24 * load) +
                                        sin(subPhase) * 0.16 +
                                        sin(phase * 3.0) * (0.08 * targetThrottle)

                                // Shudder modulation near stall
                                val chug = if (targetShudder > 0.05f) {
                                    0.45 + 0.55 * sin(subPhase * 0.5)
                                } else 1.0

                                // Subtle bite-zone mechanical resonance hum
                                val biteHum = if (inBiteHum) sin(phase * 1.5) * 0.09 else 0.0
                                val amp = (0.14 + targetThrottle * 0.14).coerceAtMost(0.30)
                                sample += (engineWave * chug + biteHum) * amp
                            } else if (isCranking) {
                                subPhase += 2.0 * PI * 9.5 / sampleRate
                                phase += 2.0 * PI * 145.0 / sampleRate
                                sample += sin(phase) * (0.10 + 0.10 * sin(subPhase))
                            }

                            // Shift click
                            if (shiftSamples > 0) {
                                val env = shiftSamples / (sampleRate * 0.06)
                                sample += sin(shiftSamples * 0.18) * env * 0.32
                                shiftSamples--
                            }

                            // Gear grind harsh noise burst
                            if (grindSamples > 0) {
                                val env = grindSamples / (sampleRate * 0.24)
                                val raw = Random.nextDouble(-1.0, 1.0)
                                lastNoise = lastNoise * 0.4 + raw * 0.6
                                sample += (lastNoise * 0.55 + sin(grindSamples * 0.31) * 0.25) * env * 0.42
                                grindSamples--
                            }

                            // Stall thud
                            if (stallSamples > 0) {
                                val env = stallSamples / (sampleRate * 0.28)
                                sample += sin(stallSamples * 0.032) * env * env * 0.50
                                stallSamples--
                            }

                            // Pass chime (C5 -> E5 -> G5 bright chord)
                            if (chimeSamples > 0) {
                                val progress = 1.0 - chimeSamples / (sampleRate * 0.55)
                                val freq = when {
                                    progress < 0.33 -> 523.25
                                    progress < 0.66 -> 659.25
                                    else -> 783.99
                                }
                                chimePhase += 2.0 * PI * freq / sampleRate
                                val env = (1.0 - progress).coerceIn(0.0, 1.0)
                                sample += sin(chimePhase) * env * 0.26
                                chimeSamples--
                            }
                        }

                        val clamped = (sample.coerceIn(-0.92, 0.92) * Short.MAX_VALUE).toInt().toShort()
                        chunk[i] = clamped
                    }
                    track.write(chunk, 0, chunk.size)
                }
            } catch (_: Throwable) {
                // Ignore interrupted audio writes on release
            } finally {
                try {
                    track.pause()
                    track.flush()
                    track.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun stop() {
        running.set(false)
        workerThread?.interrupt()
        workerThread = null
    }
}

private object AudioFormatBuilderCompat {
    fun buildMono16(sampleRate: Int): AudioFormat =
        AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
}
