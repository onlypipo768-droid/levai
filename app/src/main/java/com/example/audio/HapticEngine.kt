package com.example.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Provides ultra-crisp micro-haptics calibrated for tactical mobile shooter buttons.
 */
class HapticEngine(context: Context) {
    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Throwable) {
        null
    }

    @Volatile
    var enabled: Boolean = true

    private fun pulse(durationMs: Long, amplitude: Int) {
        if (!enabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        } catch (_: Throwable) {
            // Safe no-op on emulators without haptic motor
        }
    }

    fun buttonTap() = pulse(12L, 70)
    fun fireLight() = pulse(14L, 110)
    fun fireHeavy() = pulse(30L, 220)
    fun firePlasma() = pulse(10L, 90)
    fun jump() = pulse(16L, 85)
    fun dash() = pulse(24L, 165)
    fun reload() = pulse(18L, 100)
    fun kill() = pulse(32L, 230)
    fun hurt() = pulse(45L, 240)
    fun death() = pulse(140L, 255)
    fun waveClear() = pulse(35L, 140)
}
