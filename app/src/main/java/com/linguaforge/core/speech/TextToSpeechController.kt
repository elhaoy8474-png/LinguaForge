package com.linguaforge.core.speech

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.audiofx.LoudnessEnhancer
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.io.File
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
    private val context = context.applicationContext
    private val engine = TextToSpeech(context.applicationContext, this)
    private val mutableStatus = MutableStateFlow<TtsStatus>(TtsStatus.Initializing)
    val status: StateFlow<TtsStatus> = mutableStatus.asStateFlow()

    private var boost: Float = 1.0f
    private var player: MediaPlayer? = null
    private var enhancer: LoudnessEnhancer? = null
    private val pendingFiles = mutableMapOf<String, File>()

    private companion object {
        const val HINT_PREFIX = "hint-"
    }

    private var selectedLocale: Locale = Locale.forLanguageTag(LanguageCatalog.default.speechLocaleTag)
    private var speechRate: Float = 1.0f

    override fun onInit(result: Int) {
        if (result != TextToSpeech.SUCCESS) {
            mutableStatus.value = TtsStatus.EngineUnavailable
            return
        }
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) {
                if (utteranceId?.startsWith(HINT_PREFIX) == true) {
                    // An Arabic hint was spoken on the same engine; put the track's voice back.
                    applyLanguage()
                    return
                }
                val file = utteranceId?.let { pendingFiles.remove(it) } ?: return
                playSynthesised(file)
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                if (utteranceId?.startsWith(HINT_PREFIX) == true) {
                    applyLanguage()
                    return
                }
                utteranceId?.let { pendingFiles.remove(it)?.delete() }
            }
        })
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

    fun speak(text: String): Boolean = speak(text, speechRate)

    /**
     * 1.0 = device volume, up to 3.0 = 300%. Above 100% the utterance is synthesised to a
     * cache file and played through a MediaPlayer so a LoudnessEnhancer can be attached to a
     * known audio session — the same mechanism the cloudSTREAM3 player uses. Any failure
     * falls back to plain engine speech, which is always audible.
     */
    fun setBoost(factor: Float) {
        boost = factor.coerceIn(1.0f, 3.0f)
        enhancer?.let {
            runCatching { if (boost > 1.0f) it.setTargetGain(gainMillibels()) else it.enabled = false }
        }
    }

    private fun gainMillibels(): Int = ((boost - 1.0f) * 1000f).toInt().coerceIn(0, 2000)

    private fun speakBoosted(text: String): Boolean = runCatching {
        releasePlayback()
        pruneCache()
        val id = "linguaforge-" + System.nanoTime()
        val file = File(context.cacheDir, "tts-" + id + ".wav")
        pendingFiles[id] = file
        val result = engine.synthesizeToFile(text, Bundle(), file, id)
        if (result != TextToSpeech.SUCCESS) {
            pendingFiles.remove(id)?.delete()
            false
        } else {
            true
        }
    }.getOrDefault(false)

    private fun playSynthesised(file: File) {
        try {
            if (!file.exists() || file.length() <= 0L) {
                file.delete()
                return
            }
            releasePlayback()
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setDataSource(file.absolutePath)
            mp.prepare()
            player = mp
            val sessionId = mp.audioSessionId
            if (sessionId != AudioManager.ERROR && sessionId != 0 && boost > 1.0001f) {
                runCatching {
                    enhancer = LoudnessEnhancer(sessionId).apply {
                        setTargetGain(gainMillibels())
                        enabled = true
                    }
                }
            }
            mp.setOnCompletionListener { completed ->
                releasePlayback()
                completed.release()
                file.delete()
            }
            mp.start()
        } catch (t: Throwable) {
            releasePlayback()
            file.delete()
        }
    }

    private fun releasePlayback() {
        runCatching { enhancer?.release() }
        enhancer = null
        runCatching { player?.release() }
        player = null
    }

    private fun pruneCache() {
        runCatching {
            context.cacheDir.listFiles { f -> f.name.startsWith("tts-") }
                ?.sortedByDescending { it.lastModified() }
                ?.drop(6)
                ?.forEach { it.delete() }
        }
    }

    /**
     * Speaks [text] at [rate]. The override exists so a single word can be played slowly
     * without changing the learner's saved speech-rate setting; the rate is set on every
     * call instead of being restored afterwards, because some engines read it when the
     * utterance finishes rather than when it is queued.
     */
    fun speak(text: String, rate: Float): Boolean {
        if (mutableStatus.value != TtsStatus.Ready || text.isBlank()) return false
        return runCatching {
            engine.setSpeechRate(rate.coerceIn(0.4f, 2.0f))
            if (boost > 1.0001f && speakBoosted(text)) {
                true
            } else {
                val utteranceId = "linguaforge-" + System.nanoTime()
                engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId) == TextToSpeech.SUCCESS
            }
        }.getOrDefault(false)
    }

    /**
     * Speaks [text] in another language on the same engine, used for the Arabic
     * pronunciation hint while the learning track is Korean or Russian. The track's own
     * voice is restored as soon as the hint finishes, so the next word is not read with
     * the Arabic voice.
     */
    fun speakIn(localeTag: String, text: String): Boolean {
        if (mutableStatus.value != TtsStatus.Ready || text.isBlank()) return false
        return runCatching {
            val hintLocale = Locale.forLanguageTag(localeTag)
            val availability = engine.isLanguageAvailable(hintLocale)
            if (availability == TextToSpeech.LANG_MISSING_DATA ||
                availability == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                return false
            }
            engine.setSpeechRate(speechRate)
            if (engine.setLanguage(hintLocale) == TextToSpeech.LANG_MISSING_DATA) return false
            val id = HINT_PREFIX + System.nanoTime()
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) == TextToSpeech.SUCCESS
        }.getOrDefault(false)
    }

    fun openTtsSettings(context: Context) {
        val intent = android.content.Intent("com.android.settings.TTS_SETTINGS")
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun shutdown() {
        releasePlayback()
        engine.stop()
        engine.shutdown()
    }
}
