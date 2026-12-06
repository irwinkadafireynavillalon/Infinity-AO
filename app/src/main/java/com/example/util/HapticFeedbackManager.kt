package com.example.util

import android.content.Context
import android.os.Build
import android.os.CombinedVibration
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Gestor Centralizado de Vibración y Háptica para KDF Studio Tools
 * Combina HapticFeedback de View/Compose con el servicio de Vibrator del sistema
 * para disparar vibraciones sutiles y precisas en botones 3D y acciones táctiles.
 */
object HapticFeedbackManager {

    /**
     * Vibración sutil al presionar cualquier botón 3D (Click háptico fino).
     */
    fun performLightClick(context: Context, view: View? = null) {
        if (view != null) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            return
        }
        triggerVibrationEffect(context, 15L, 60)
    }

    /**
     * Vibración táctil para cambios de estado, toggle o selección (Tick háptico).
     */
    fun performTick(context: Context, view: View? = null) {
        if (view != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            return
        }
        triggerVibrationEffect(context, 10L, 40)
    }

    /**
     * Vibración de acción importante, confirmación o envío (Pulse medio).
     */
    fun performMediumImpact(context: Context, view: View? = null) {
        if (view != null) {
            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            return
        }
        triggerVibrationEffect(context, 30L, 120)
    }

    /**
     * Vibración de éxito para compilación, respaldo APK o autorización.
     */
    fun performSuccess(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val vibrator = getVibrator(context)
            if (vibrator?.hasVibrator() == true) {
                val effect = VibrationEffect.createWaveform(longArrayOf(0, 20, 40, 25), intArrayOf(0, 80, 0, 160), -1)
                vibrator.vibrate(effect)
                return
            }
        }
        triggerVibrationEffect(context, 40L, 150)
    }

    private fun triggerVibrationEffect(context: Context, durationMs: Long, amplitude: Int) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val clampedAmplitude = amplitude.coerceIn(1, 255)
                val effect = VibrationEffect.createOneShot(durationMs, clampedAmplitude)
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        } catch (_: Exception) {
            // Silencioso si el dispositivo tiene vibrador restringido o ausente
        }
    }

    private fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
