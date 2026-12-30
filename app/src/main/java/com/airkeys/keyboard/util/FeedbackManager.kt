package com.airkeys.keyboard.util

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

class FeedbackManager(context: Context, private val prefs: PrefsManager) {

    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun performKeyTap(view: View, soundType: Int = AudioManager.FX_KEYPRESS_STANDARD) {
        if (prefs.hapticsEnabled) {
            triggerHaptic(view, lightTick = false)
        }
        if (prefs.soundsEnabled) {
            audioManager?.playSoundEffect(soundType, -1f)
        }
    }

    fun performCursorTick(view: View) {
        if (prefs.hapticsEnabled) {
            triggerHaptic(view, lightTick = true)
        }
    }

    private fun triggerHaptic(view: View, lightTick: Boolean) {
        val strength = prefs.hapticStrength
        val vib = vibrator
        if (vib != null && vib.hasVibrator()) {
            val durationMs = when {
                lightTick -> 6L
                strength == 0 -> 8L
                strength == 2 -> 20L
                else -> 13L
            }
            val amplitude = when {
                lightTick -> 55
                strength == 0 -> 65
                strength == 2 -> 200
                else -> 125
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                try {
                    vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
                    return
                } catch (_: Exception) {
                    // Fall through to View haptic feedback
                }
            }
        }
        view.performHapticFeedback(
            if (lightTick) HapticFeedbackConstants.CLOCK_TICK else HapticFeedbackConstants.KEYBOARD_TAP,
            HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
        )
    }
}
