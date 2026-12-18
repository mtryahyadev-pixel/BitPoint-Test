package com.example.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Tactile haptic feedback engine tuned for bite-zone entry, stall shudder warnings,
 * gear clicks, gear grinds, and stall jolts. Gracefully degrades if device has no vibrator.
 */
class HapticEngine(context: Context) {

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            mgr?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Throwable) {
        null
    }

    @Volatile private var enabled = true
    private var lastShudderMs = 0L

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
    }

    fun biteTick() {
        pulse(durationMs = 14L, amplitude = 90)
    }

    fun shiftClick() {
        pulse(durationMs = 22L, amplitude = 150)
    }

    fun shudderPulse(intensity: Float, nowMs: Long) {
        if (nowMs - lastShudderMs < 110L) return
        lastShudderMs = nowMs
        val amp = (70 + (intensity * 130).toInt()).coerceIn(60, 210)
        pulse(durationMs = 18L, amplitude = amp)
    }

    fun gearGrind() {
        pattern(timings = longArrayOf(0, 40, 30, 55, 25, 40), amplitudes = intArrayOf(0, 210, 0, 240, 0, 180))
    }

    fun stallJolt() {
        pattern(timings = longArrayOf(0, 85, 55, 110), amplitudes = intArrayOf(0, 255, 0, 220))
    }

    fun passPulse() {
        pattern(timings = longArrayOf(0, 28, 40, 40), amplitudes = intArrayOf(0, 140, 0, 220))
    }

    private fun pulse(durationMs: Long, amplitude: Int) {
        if (!enabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        } catch (_: Throwable) {
        }
    }

    private fun pattern(timings: LongArray, amplitudes: IntArray) {
        if (!enabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(timings, -1)
            }
        } catch (_: Throwable) {
        }
    }
}
