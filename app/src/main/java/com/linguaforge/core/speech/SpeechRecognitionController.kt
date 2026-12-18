package com.linguaforge.core.speech

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.linguaforge.core.content.LanguageCatalog

sealed interface SpeechInputResult {
    data class Recognized(val text: String) : SpeechInputResult
    data object PermissionRequired : SpeechInputResult
    data object RecognitionUnavailable : SpeechInputResult
    data class Failed(val errorCode: Int) : SpeechInputResult
}

class SpeechRecognitionController(context: Context) {
    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null
    private var localeTag: String = LanguageCatalog.default.speechLocaleTag

    /** Pronunciation scoring must listen in the language being learned. */
    fun setLanguage(languageCode: String) {
        localeTag = LanguageCatalog.resolve(languageCode).speechLocaleTag
    }

    fun start(onResult: (SpeechInputResult) -> Unit): Boolean =
        startForLanguage(localeTag, onResult)

    /**
     * Listens in an explicit language, for the conversation translator where the
     * spoken language changes with the speaker instead of following the learning
     * track. [languageTag] is a BCP-47 tag such as "ko-KR".
     */
    fun startForLanguage(languageTag: String, onResult: (SpeechInputResult) -> Unit): Boolean {
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            onResult(SpeechInputResult.RecognitionUnavailable)
            return false
        }
        if (appContext.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            onResult(SpeechInputResult.PermissionRequired)
            return false
        }

        stop()
        val activeRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
        recognizer = activeRecognizer
        activeRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
            override fun onPartialResults(partialResults: Bundle?) = Unit

            override fun onError(error: Int) {
                onResult(SpeechInputResult.Failed(error))
                releaseRecognizer()
            }

            override fun onResults(results: Bundle?) {
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                if (text.isNullOrEmpty()) {
                    onResult(SpeechInputResult.Failed(SpeechRecognizer.ERROR_NO_MATCH))
                } else {
                    onResult(SpeechInputResult.Recognized(text))
                }
                releaseRecognizer()
            }
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        activeRecognizer.startListening(intent)
        return true
    }

    fun stop() {
        recognizer?.let { active ->
            runCatching { active.cancel() }
            runCatching { active.destroy() }
        }
        recognizer = null
    }

    private fun releaseRecognizer() {
        recognizer?.let { active -> runCatching { active.destroy() } }
        recognizer = null
    }
}
