package com.alsabyani.fakkir.domain

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.alsabyani.fakkir.data.prefs.GameSettings

class GameAudioManager(private val context: Context) {

    private var toneGenerator: ToneGenerator? = null

    private fun ensureTone(volume: Float): ToneGenerator? {
        val percent = (volume * 100).toInt().coerceIn(5, 100)
        return try {
            toneGenerator ?: ToneGenerator(AudioManager.STREAM_MUSIC, percent).also {
                toneGenerator = it
            }
        } catch (_: Exception) {
            null
        }
    }

    fun playCorrect(settings: GameSettings) {
        if (settings.sfxEnabled) {
            ensureTone(settings.volume)?.startTone(ToneGenerator.TONE_PROP_ACK, 160)
        }
        if (settings.vibrationEnabled) {
            vibrate(45L)
        }
    }

    fun playWrong(settings: GameSettings) {
        if (settings.sfxEnabled) {
            ensureTone(settings.volume)?.startTone(ToneGenerator.TONE_PROP_NACK, 240)
        }
        if (settings.vibrationEnabled) {
            vibrate(120L)
        }
    }

    fun playTap(settings: GameSettings) {
        if (settings.sfxEnabled) {
            ensureTone(settings.volume)?.startTone(ToneGenerator.TONE_PROP_BEEP, 45)
        }
    }

    fun playVictory(settings: GameSettings) {
        if (settings.sfxEnabled) {
            ensureTone(settings.volume)?.startTone(ToneGenerator.TONE_SUP_CONFIRM, 300)
        }
        if (settings.vibrationEnabled) {
            vibrate(160L)
        }
    }

    private fun vibrate(durationMs: Long) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(durationMs)
            }
        } catch (_: Exception) {
            // Safe fallback on devices without vibrator hardware
        }
    }

    fun release() {
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
        }
        toneGenerator = null
    }
}
