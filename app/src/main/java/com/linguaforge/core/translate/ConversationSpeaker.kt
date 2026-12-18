package com.linguaforge.core.translate

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A TextToSpeech instance that belongs only to the conversation screen.
 *
 * It is deliberately separate from [com.linguaforge.core.speech.TextToSpeechController]:
 * a conversation switches language on every turn, and sharing the learning
 * screen's engine would leave the lesson voice stuck on the last conversation
 * language.
 */
class ConversationSpeaker(context: Context) : TextToSpeech.OnInitListener {
    private val engine = TextToSpeech(context.applicationContext, this)
    private val mutableReady = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = mutableReady.asStateFlow()
    private val queued = mutableListOf<Pair<String, String>>()

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            mutableReady.value = false
            return
        }
        mutableReady.value = true
        val pending = queued.toList()
        queued.clear()
        pending.forEach { (localeTag, text) -> speak(localeTag, text) }
    }

    fun speak(localeTag: String, text: String): Boolean {
        if (text.isBlank()) return false
        if (!mutableReady.value) {
            queued += localeTag to text
            return false
        }
        val locale = Locale.forLanguageTag(localeTag)
        val availability = engine.isLanguageAvailable(locale)
        engine.language = if (availability == TextToSpeech.LANG_MISSING_DATA ||
            availability == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            Locale.getDefault()
        } else {
            locale
        }
        return engine.speak(
            text,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "linguaforge-conversation-${System.nanoTime()}"
        ) == TextToSpeech.SUCCESS
    }

    fun stop() {
        runCatching { engine.stop() }
    }

    fun shutdown() {
        runCatching { engine.stop() }
        runCatching { engine.shutdown() }
    }
}
