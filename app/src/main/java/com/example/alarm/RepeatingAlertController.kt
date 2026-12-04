package com.example.alarm

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import com.example.localization.LocalizedStrings
import com.example.model.AppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

class RepeatingAlertController(private val context: Context) {

    companion object {
        // Minimum 15-minute repeating warning interval (900 seconds)
        const val WARNING_REPEAT_INTERVAL_SECONDS = 15 * 60
    }

    private var tts: TextToSpeech? = null
    @Volatile
    private var ttsReady: Boolean = false
    @Volatile
    private var currentLanguage: AppLanguage = AppLanguage.EN
    private var toneGenerator: ToneGenerator? = null
    private var loopJob: Job? = null

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
            }
        }
    }

    fun startOrUpdateRepeatingAlarm(
        scope: CoroutineScope,
        shouldSound: Boolean,
        language: AppLanguage,
        onSecondsTick: (Int) -> Unit,
        onPulseFired: () -> Unit,
    ) {
        currentLanguage = language

        if (!shouldSound) {
            stopAlarmLoop()
            return
        }

        if (loopJob?.isActive == true) return

        loopJob = scope.launch(Dispatchers.Main) {
            while (isActive) {
                playSirenBurst()
                vibrateAlert()
                delay(950L)
                if (!isActive) break
                speakLocalizedWarning(currentLanguage)
                onPulseFired()

                for (remaining in WARNING_REPEAT_INTERVAL_SECONDS downTo 1) {
                    if (!isActive) break
                    onSecondsTick(remaining)
                    delay(1_000L)
                }
            }
        }
    }

    fun triggerImmediateTestPulse(language: AppLanguage) {
        currentLanguage = language
        playSirenBurst()
        vibrateAlert()
        speakLocalizedWarning(language)
    }

    fun stopAlarmLoop() {
        loopJob?.cancel()
        loopJob = null
        runCatching { tts?.stop() }
        runCatching { toneGenerator?.stopTone() }
    }

    private fun playSirenBurst() {
        runCatching {
            if (toneGenerator == null) {
                toneGenerator = ToneGenerator(AudioManager.STREAM_ALARM, 95)
            }
            toneGenerator?.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 850)
        }
    }

    @Suppress("MissingPermission")
    private fun vibrateAlert() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(
                        VibrationEffect.createWaveform(longArrayOf(0, 350, 150, 350), -1)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(500L)
                }
            }
        }
    }

    /**
     * Speaks ONLY "Please reach to nearby safe shelter" in the user's selected language,
     * and nothing else.
     */
    private fun speakLocalizedWarning(language: AppLanguage) {
        if (!ttsReady) return
        runCatching {
            val locale = Locale.forLanguageTag(language.localeTag)
            val availability = tts?.isLanguageAvailable(locale) ?: TextToSpeech.LANG_NOT_SUPPORTED
            if (availability >= TextToSpeech.LANG_AVAILABLE) {
                tts?.language = locale
            } else {
                tts?.language = Locale.ENGLISH
            }
            val exactPhrase = LocalizedStrings.get(language).spokenWarningPrefix
            tts?.speak(
                exactPhrase,
                TextToSpeech.QUEUE_FLUSH,
                null,
                "sagar_cyclone_warning",
            )
        }
    }

    fun release() {
        stopAlarmLoop()
        runCatching { toneGenerator?.release() }
        toneGenerator = null
        runCatching { tts?.shutdown() }
        tts = null
    }
}
