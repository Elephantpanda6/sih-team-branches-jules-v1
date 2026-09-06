package com.example.sihscrap.ui

import android.content.Context
import android.os.Build
import android.os.CombinedVibration
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import java.util.Locale

class TtsHapticManager(private val context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isTtsInitialized = false
    private val vibrator: Vibrator

    init {
        tts = TextToSpeech(context, this)
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val hiLocale = Locale("hi", "IN")
            val mrLocale = Locale("mr", "IN")
            
            val result = tts?.setLanguage(hiLocale)
            if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                isTtsInitialized = true
            } else {
                val resultMr = tts?.setLanguage(mrLocale)
                if (resultMr != TextToSpeech.LANG_MISSING_DATA && resultMr != TextToSpeech.LANG_NOT_SUPPORTED) {
                     isTtsInitialized = true
                }
            }
        }
    }

    fun speak(text: String) {
        if (isTtsInitialized) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
        }
    }

    fun triggerLockHaptic() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            val effect = VibrationEffect.createWaveform(longArrayOf(0, 100, 50, 100, 50, 200), -1)
            vibratorManager.vibrate(CombinedVibration.createParallel(effect))
        } else {
            val effect = VibrationEffect.createWaveform(longArrayOf(0, 100, 50, 100, 50, 200), -1)
            vibrator.vibrate(effect)
        }
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
    }
}
