package com.linguaforge.core.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import com.linguaforge.core.content.LanguageCatalog
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface TtsStatus {
    data object Initializing : TtsStatus
    data object Ready : TtsStatus
    data object LanguageUnavailable : TtsStatus
    data object EngineUnavailable : TtsStatus
}

class TextToSpeechController(context: Context) : TextToSpeech.OnInitListener {
    private val engine = TextToSpeech(context.applicationContext, this)
    private val mutableStatus = MutableStateFlow<TtsStatus>(TtsStatus.Initializing)
    val status: StateFlow<TtsStatus> = mutableStatus.asStateFlow()

    private var selectedLocale: Locale = Locale.forLanguageTag(LanguageCatalog.default.speechLocaleTag)
    private var speechRate: Float = 1.0f

    override fun onInit(result: Int) {
        if (result != TextToSpeech.SUCCESS) {
            mutableStatus.value = TtsStatus.EngineUnavailable
            return
        }
        applyLanguage()
    }

    /**
     * The voice follows the learning track: each track declares its own BCP-47 tag,
     * so adding a language never needs a change here.
     */
    fun setLanguage(languageCode: String) {
        selectedLocale = Locale.forLanguageTag(LanguageCatalog.resolve(languageCode).speechLocaleTag)
        if (mutableStatus.value != TtsStatus.Initializing) applyLanguage()
    }

    private fun applyLanguage() {
        val availability = engine.isLanguageAvailable(selectedLocale)
        if (availability == TextToSpeech.LANG_MISSING_DATA ||
            availability == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            mutableStatus.value = TtsStatus.LanguageUnavailable
        } else {
            engine.language = selectedLocale
            engine.setSpeechRate(speechRate)
            mutableStatus.value = TtsStatus.Ready
        }
    }

    fun setSpeechRate(rate: Float) {
        require(rate in setOf(0.7f, 1.0f, 1.3f))
        speechRate = rate
        if (mutableStatus.value == TtsStatus.Ready) engine.setSpeechRate(rate)
    }

    fun speak(text: String): Boolean {
        if (mutableStatus.value != TtsStatus.Ready || text.isBlank()) return false
        return engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "linguaforge-\u0024{System.nanoTime()}") == TextToSpeech.SUCCESS
    }

    fun openTtsSettings(context: Context) {
        val intent = android.content.Intent("com.android.settings.TTS_SETTINGS")
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun shutdown() {
        engine.stop()
        engine.shutdown()
    }
}
