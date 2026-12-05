package com.alialanbaki.jilka12

import android.content.Context
import android.media.MediaPlayer
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class SoundFeedbackManager(private val context: Context) {

    fun isSoundEnabled(): Boolean {
        val prefs = context.getSharedPreferences("jilka_prefs", Context.MODE_PRIVATE)
        return prefs.getBoolean("sound_enabled", true)
    }

    fun isVibrationEnabled(): Boolean {
        val prefs = context.getSharedPreferences("jilka_prefs", Context.MODE_PRIVATE)
        return prefs.getBoolean("vibration_enabled", true)
    }

    fun playPlace() {
        if (!isSoundEnabled()) return
        playRaw(R.raw.snd_place)
        vibrate(25L)
    }

    fun playMill() {
        if (!isSoundEnabled()) return
        playRaw(R.raw.snd_mill)
        vibrate(45L)
    }

    fun playCapture() {
        if (!isSoundEnabled()) return
        playRaw(R.raw.snd_capture)
        vibrate(75L)
    }

    private fun playRaw(resId: Int) {
        try {
            val mp = MediaPlayer.create(context, resId) ?: return
            mp.setOnCompletionListener { player ->
                player.release()
            }
            mp.start()
        } catch (_: Exception) {
        }
    }

    private fun vibrate(durationMs: Long) {
        if (!isVibrationEnabled()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                vib?.vibrate(durationMs)
            }
        } catch (_: Exception) {
        }
    }
}
