package com.linguaforge.core.translate

import android.speech.SpeechRecognizer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.linguaforge.core.speech.SpeechInputResult
import com.linguaforge.core.speech.SpeechInputState
import com.linguaforge.core.speech.SpeechRecognitionController
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ConversationSide {
    /** The phone owner, speaking his own language. */
    MINE,

    /** The other person, speaking their language. */
    THEIRS;

    fun other(): ConversationSide = if (this == MINE) THEIRS else MINE
}

data class ConversationTurn(
    val id: Long,
    val side: ConversationSide,
    val sourceText: String,
    val translatedText: String,
    val sourceLanguageCode: String,
    val targetLanguageCode: String
)

enum class LanguageModelState { IDLE, PREPARING, READY, FAILED }

data class ConversationTranslatorUiState(
    val myLanguage: TranslationLanguage = TranslationLanguages.defaultMine,
    val theirLanguage: TranslationLanguage = TranslationLanguages.defaultTheirs,
    val turns: List<ConversationTurn> = emptyList(),
    val modelStates: Map<String, LanguageModelState> = emptyMap(),
    val listening: ConversationSide? = null,
    val translating: ConversationSide? = null,
    /** Set while the app is speaking a translation; the mic stays closed until it ends. */
    val speaking: ConversationSide? = null,
    /** Words recognised so far, shown live while he is still talking. */
    val partial: String? = null,
    val manualInput: String = "",
    val statusMessage: String? = null,
    val statusIsError: Boolean = false,
    /** False when this device has no on-device recogniser, so the mic needs a network. */
    val micOfflineCapable: Boolean = true,
    /** False when the device has no speech recognition service at all: the mic cannot work. */
    val systemRecognitionAvailable: Boolean = true,
    /** What the platform reports about on-device recognition, for the visible diagnostic. */
    val onDevice: SpeechRecognitionController.OnDeviceReport =
        SpeechRecognitionController.OnDeviceReport()
) {
    fun modelState(code: String): LanguageModelState = modelStates[code] ?: LanguageModelState.IDLE

    fun languageFor(side: ConversationSide): TranslationLanguage =
        if (side == ConversationSide.MINE) myLanguage else theirLanguage

    fun sameLanguageSelected(): Boolean = myLanguage.code == theirLanguage.code

    /** True when no turn owns the audio, so a new turn may start. */
    fun idle(): Boolean = listening == null && translating == null && speaking == null
}

class ConversationTranslatorViewModel(
    private val engine: ConversationTranslationEngine,
    private val speaker: ConversationSpeaker,
    private val recognizer: SpeechRecognitionController
) : ViewModel() {

    private val mutableState = MutableStateFlow(
        ConversationTranslatorUiState(
            micOfflineCapable = recognizer.recognizesOffline,
            systemRecognitionAvailable = recognizer.isAvailable(),
            onDevice = recognizer.onDeviceReport.value
        )
    )

    init {
        viewModelScope.launch {
            recognizer.onDeviceReport.collect { report ->
                mutableState.update { it.copy(onDevice = report) }
            }
        }
        viewModelScope.launch {
            recognizer.state.collect { speechState ->
                when (speechState) {
                    is SpeechInputState.Partial ->
                        mutableState.update {
                            if (it.listening != null) it.copy(partial = speechState.text) else it
                        }
                    SpeechInputState.Listening -> Unit
                    else -> mutableState.update { if (it.partial != null) it.copy(partial = null) else it }
                }
            }
        }
        recognizer.refreshOnDeviceReport(
            listOf(
                mutableState.value.myLanguage.speechLocale,
                mutableState.value.theirLanguage.speechLocale,
                "ar",
                "en-US"
            )
        )
    }
    val state: StateFlow<ConversationTranslatorUiState> = mutableState.asStateFlow()

    private var nextTurnId = 0L
    private var coolingDown = false
    private var prepareJob: Job? = null

    init {
        prepareModels()
    }

    fun setMyLanguage(code: String) {
        val language = TranslationLanguages.resolve(code)
        if (language.code == mutableState.value.myLanguage.code) return
        mutableState.update { it.copy(myLanguage = language, statusMessage = null, statusIsError = false) }
        prepareModels()
    }

    fun setTheirLanguage(code: String) {
        val language = TranslationLanguages.resolve(code)
        if (language.code == mutableState.value.theirLanguage.code) return
        mutableState.update { it.copy(theirLanguage = language, statusMessage = null, statusIsError = false) }
        prepareModels()
    }

    fun swapLanguages() {
        mutableState.update {
            it.copy(
                myLanguage = it.theirLanguage,
                theirLanguage = it.myLanguage,
                statusMessage = null,
                statusIsError = false
            )
        }
        prepareModels()
    }

    fun retryModels() = prepareModels()

    fun updateManualInput(text: String) {
        mutableState.update { it.copy(manualInput = text) }
    }

    fun submitManualInput(side: ConversationSide) {
        val text = mutableState.value.manualInput.trim()
        if (text.isEmpty()) return
        mutableState.update { it.copy(manualInput = "") }
        handleUtterance(side, text)
    }

    fun startListening(side: ConversationSide) {
        val current = mutableState.value
        // One turn owns the audio at a time. A tap from the other side while a turn is
        // running is refused with a reason rather than queued: a queued recording starts
        // when the speaker is not expecting it.
        if (!current.idle() || coolingDown) {
            val busySide = current.listening ?: current.translating ?: current.speaking
            if (busySide != null && busySide != side) {
                showError("استنى لما الجملة الحالية تخلص.")
            }
            return
        }
        val language = mutableState.value.languageFor(side)
        mutableState.update { it.copy(listening = side, statusMessage = null, statusIsError = false) }
        val started = recognizer.startForLanguage(language.speechLocale) { result ->
            onSpeechResult(side, result)
        }
        if (!started) {
            mutableState.update { it.copy(listening = null) }
        }
    }

    fun stopListening() {
        recognizer.stop()
        mutableState.update { it.copy(listening = null, partial = null) }
    }

    fun replay(turn: ConversationTurn) {
        val language = TranslationLanguages.resolve(turn.targetLanguageCode)
        speaker.speak(language.ttsLocale, turn.translatedText)
    }

    fun clearConversation() {
        mutableState.update { it.copy(turns = emptyList(), statusMessage = null, statusIsError = false) }
    }

    override fun onCleared() {
        recognizer.stop()
        prepareJob?.cancel()
        super.onCleared()
    }

    private fun onSpeechResult(side: ConversationSide, result: SpeechInputResult) {
        when (result) {
            is SpeechInputResult.Recognized -> {
                mutableState.update { it.copy(listening = null) }
                handleUtterance(side, result.text)
            }
            SpeechInputResult.PermissionRequired -> showError("يلزم إذن الميكروفون للتحدث. اسمح به ثم حاول مرة أخرى.")
            SpeechInputResult.RecognitionUnavailable ->
                showError("التعرف على الكلام غير متاح على هذا الجهاز. يمكنك كتابة الجملة بدلاً من الكلام.")
            is SpeechInputResult.Failed -> showError(speechErrorMessage(result.errorCode))
        }
    }

    private fun speechErrorMessage(errorCode: Int): String = when (errorCode) {
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
            "لم أسمع كلاماً واضحاً. اقترب من الميكروفون وحاول مرة أخرى."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "التعرف على الكلام يحتاج اتصالاً بالإنترنت. جرّب الكتابة لو النت ضعيف."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
            "التطبيق لا يملك إذن الميكروفون."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
            "المستمع مشغول الآن. انتظر ثانية وحاول مرة أخرى."
        else -> "تعذر التعرف على الكلام (رمز $errorCode). يمكنك كتابة الجملة بدلاً من ذلك."
    }

    /** Re-runs a turn from the text already recognised, without asking him to speak again. */
    fun retranslate(turn: ConversationTurn) {
        handleUtterance(turn.side, turn.sourceText)
    }

    private fun handleUtterance(side: ConversationSide, text: String) {
        val current = mutableState.value
        val source = current.languageFor(side)
        val target = current.languageFor(side.other())
        if (source.code == target.code) {
            showError("اختر لغتين مختلفتين للترجمة.")
            return
        }
        // The recogniser is free to hand back English or a transliteration; translating
        // that would produce a confident wrong turn, which is worse than asking again.
        if (!ScriptCheck.looksLike(text, source.code)) {
            mutableState.update { it.copy(listening = null, partial = null) }
            showError(
                "الكلام اللي اتسمع مش باللغة المختارة. اتكلم بجملة كاملة باللغة الصح، أو اكتبها بالأسفل."
            )
            return
        }
        mutableState.update {
            it.copy(translating = side, listening = null, partial = null, statusMessage = null, statusIsError = false)
        }
        viewModelScope.launch {
            when (val result = engine.translate(text, source.code, target.code)) {
                is TranslationResult.Success -> {
                    val turn = ConversationTurn(
                        id = nextTurnId++,
                        side = side,
                        sourceText = text,
                        translatedText = result.text,
                        sourceLanguageCode = source.code,
                        targetLanguageCode = target.code
                    )
                    mutableState.update {
                        it.copy(turns = it.turns + turn, translating = null, listening = null, partial = null)
                    }
                    speakTurn(side, target.ttsLocale, result.text)
                }
                is TranslationResult.Failure -> {
                    mutableState.update { it.copy(translating = null) }
                    if (result.reason == TranslationFailure.MODEL_NOT_AVAILABLE ||
                        result.reason == TranslationFailure.NETWORK
                    ) {
                        markModelState(source.code, LanguageModelState.FAILED)
                        markModelState(target.code, LanguageModelState.FAILED)
                    }
                    showError(messageFor(result.reason))
                }
            }
        }
    }

    /**
     * Speaks the translation and holds the turn in SPEAKING until the utterance really
     * finishes, then waits 350 ms before any mic opens again: with the 300% boost the
     * speaker is loud enough that the tail of the sentence would otherwise be recorded as
     * the next turn.
     */
    private fun speakTurn(side: ConversationSide, localeTag: String, text: String) {
        mutableState.update { it.copy(speaking = side) }
        val finished = {
            mutableState.update { if (it.speaking == side) it.copy(speaking = null) else it }
            coolingDown = true
            viewModelScope.launch {
                kotlinx.coroutines.delay(350)
                coolingDown = false
            }
        }
        val started = speaker.speak(localeTag, text) { finished() }
        if (!started) finished()
    }

    private fun prepareModels() {
        val current = mutableState.value
        val mine = current.myLanguage
        val theirs = current.theirLanguage
        prepareJob?.cancel()
        if (mine.code == theirs.code) {
            showError("اختر لغتين مختلفتين للترجمة.")
            return
        }
        markModelState(mine.code, LanguageModelState.PREPARING)
        markModelState(theirs.code, LanguageModelState.PREPARING)
        prepareJob = viewModelScope.launch {
            val forward = engine.prepare(mine.code, theirs.code)
            val backward = if (forward is TranslationResult.Success) {
                engine.prepare(theirs.code, mine.code)
            } else {
                forward
            }
            when (backward) {
                is TranslationResult.Success -> {
                    markModelState(mine.code, LanguageModelState.READY)
                    markModelState(theirs.code, LanguageModelState.READY)
                    mutableState.update { it.copy(statusMessage = null, statusIsError = false) }
                }
                is TranslationResult.Failure -> {
                    markModelState(mine.code, LanguageModelState.FAILED)
                    markModelState(theirs.code, LanguageModelState.FAILED)
                    showError(messageFor(backward.reason))
                }
            }
        }
    }

    private fun markModelState(code: String, state: LanguageModelState) {
        mutableState.update { it.copy(modelStates = it.modelStates + (code to state)) }
    }

    private fun showError(message: String) {
        mutableState.update {
            it.copy(listening = null, translating = null, statusMessage = message, statusIsError = true)
        }
    }

    private fun messageFor(reason: TranslationFailure): String = when (reason) {
        TranslationFailure.MODEL_NOT_AVAILABLE ->
            "نموذج الترجمة غير مثبّت لهاتين اللغتين. افتح الإعدادات ← الترجمة بدون إنترنت واضغط تنزيل. لا يُحمَّل أي نموذج تلقائياً."
        TranslationFailure.NETWORK ->
            "تعذر تحميل نموذج اللغة: لا يوجد اتصال بالإنترنت. اتصل بالشبكة مرة واحدة لتحميل النموذج، وبعدها تعمل الترجمة بدون نت."
        TranslationFailure.EMPTY -> "لم يصل نص للترجمة. حاول مرة أخرى."
        TranslationFailure.UNKNOWN -> "تعذرت الترجمة. حاول مرة أخرى."
    }
}

class ConversationTranslatorViewModelFactory(
    private val engine: ConversationTranslationEngine,
    private val speaker: ConversationSpeaker,
    private val recognizer: SpeechRecognitionController
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        ConversationTranslatorViewModel(engine, speaker, recognizer) as T
}
