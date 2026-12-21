package com.linguaforge.core.speech

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.linguaforge.core.content.LanguageCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Why the microphone can fail. Every value has an Arabic message in the UI, so a
 * failed attempt is always explained instead of silently doing nothing.
 */
enum class SpeechFailureReason {
    NO_MICROPHONE,
    PERMISSION_DENIED,
    NOTHING_HEARD,
    NETWORK,
    LANGUAGE_NOT_SUPPORTED,
    BUSY,
    TIMEOUT,
    UNKNOWN
}

/**
 * Callback-shaped result kept for callers that need a one-shot answer instead of a
 * state stream — the conversation translator listens in the speaker's language and
 * handles exactly one result per turn.
 */
sealed interface SpeechInputResult {
    data class Recognized(val text: String) : SpeechInputResult
    data object PermissionRequired : SpeechInputResult
    data object RecognitionUnavailable : SpeechInputResult
    data class Failed(val errorCode: Int) : SpeechInputResult
}

sealed interface SpeechInputState {
    data object Idle : SpeechInputState
    data object Listening : SpeechInputState
    /** Words recognised so far, before the speaker finishes. */
    data class Partial(val text: String) : SpeechInputState
    data class Heard(val text: String) : SpeechInputState
    data class Failed(val reason: SpeechFailureReason) : SpeechInputState
}

/**
 * One reusable speech-recognition session.
 *
 * The previous version created a recogniser per tap, reported nothing while it was
 * listening, and gave up silently when the service never called back. This one:
 *  - creates the recogniser once, on the main thread, and destroys it after a failure;
 *  - exposes Listening/Heard/Failed so the UI can show what is happening;
 *  - runs a watchdog, because a recogniser that never calls onResults or onError
 *    leaves the user with a dead button and no explanation;
 *  - maps every SpeechRecognizer error code to a reason the UI can explain;
 *  - checks microphone hardware and permission before it starts.
 */
class SpeechRecognitionController(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    /**
     * Android 13+ can run recognition entirely on the device. Where it is available the
     * recogniser is created on-device and prefers offline; where it is not, recognition
     * goes through the system service, which on most phones needs a network connection.
     * [recognizesOffline] lets the UI say that plainly instead of failing silently.
     */
    val recognizesOffline: Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext) }.getOrDefault(false)

    /**
     * What this device can actually do for speech, as reported by the platform.
     * The UI shows it so "the mic needs internet" is a visible fact, not a guess.
     */
    data class OnDeviceReport(
        val available: Boolean = false,
        /** Whether the platform has any recognition service at all, on-device or networked. */
        val systemAvailable: Boolean = false,
        val checked: Boolean = false,
        val error: String? = null,
        val installed: List<String> = emptyList(),
        val pending: List<String> = emptyList(),
        val supported: List<String> = emptyList(),
        val perLanguage: Map<String, String> = emptyMap()
    )

    private val _onDeviceReport = MutableStateFlow(
        OnDeviceReport(
            available = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext) }.getOrDefault(false),
            systemAvailable = systemRecognitionAvailable()
        )
    )
    val onDeviceReport: StateFlow<OnDeviceReport> = _onDeviceReport.asStateFlow()

    private var recognizer: SpeechRecognizer? = null
    private var listening = false
    private var localeTag: String = LanguageCatalog.default.speechLocaleTag

    private val _state = MutableStateFlow<SpeechInputState>(SpeechInputState.Idle)
    val state: StateFlow<SpeechInputState> = _state.asStateFlow()

    private var pendingCallback: ((SpeechInputResult) -> Unit)? = null

    private val watchdog = Runnable {
        if (listening) {
            listening = false
            runCatching { recognizer?.cancel() }
            destroyRecognizer()
            emit(SpeechInputState.Failed(SpeechFailureReason.TIMEOUT))
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            if (listening) emit(SpeechInputState.Listening)
        }

        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
        override fun onPartialResults(partialResults: Bundle?) {
            if (!listening) return
            val text = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: return
            emit(SpeechInputState.Partial(text))
        }

        override fun onError(error: Int) {
            finish()
            emit(SpeechInputState.Failed(mapError(error)))
        }

        override fun onResults(results: Bundle?) {
            val text = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull { it.isNotBlank() }
                ?.trim()
            finish()
            emit(
                if (text.isNullOrEmpty()) {
                    SpeechInputState.Failed(SpeechFailureReason.NOTHING_HEARD)
                } else {
                    SpeechInputState.Heard(text)
                }
            )
        }
    }

    /** The recogniser must listen in the language being learned, not always Russian. */
    fun setLanguage(languageCode: String) {
        localeTag = LanguageCatalog.resolve(languageCode).speechLocaleTag
    }

    private fun emit(state: SpeechInputState) {
        _state.value = state
        val callback = pendingCallback ?: return
        val result = when (state) {
            is SpeechInputState.Heard -> SpeechInputResult.Recognized(state.text)
            is SpeechInputState.Failed -> when (state.reason) {
                SpeechFailureReason.PERMISSION_DENIED -> SpeechInputResult.PermissionRequired
                SpeechFailureReason.NO_MICROPHONE -> SpeechInputResult.RecognitionUnavailable
                else -> SpeechInputResult.Failed(0)
            }
            else -> null
        } ?: return
        pendingCallback = null
        callback(result)
    }

    /**
     * Listens once in [languageTag] and reports a single result through [onResult].
     * The translator uses this because the spoken language follows the speaker, not
     * the learning track.
     */
    fun startForLanguage(languageTag: String, onResult: (SpeechInputResult) -> Unit): Boolean {
        pendingCallback = onResult
        val started = start(languageTag)
        if (!started) {
            // Nothing will ever call back when the session never started, so answer now:
            // a dead mic button with no explanation is the one outcome worth ruling out.
            pendingCallback = null
            onResult(
                when {
                    !hasMicrophonePermission() -> SpeechInputResult.PermissionRequired
                    !isAvailable() -> SpeechInputResult.RecognitionUnavailable
                    else -> SpeechInputResult.Failed(SpeechRecognizer.ERROR_CLIENT)
                }
            )
        }
        return started
    }

    private fun systemRecognitionAvailable(): Boolean =
        runCatching { SpeechRecognizer.isRecognitionAvailable(appContext) }.getOrDefault(false)

    fun isAvailable(): Boolean {
        val hasMicrophone = appContext.packageManager
            .hasSystemFeature(PackageManager.FEATURE_MICROPHONE)
        if (!hasMicrophone) return false
        return SpeechRecognizer.isRecognitionAvailable(appContext)
    }

    fun hasMicrophonePermission(): Boolean =
        appContext.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun reset() {
        if (!listening) emit(SpeechInputState.Idle)
    }

    /** Returns true when a listening session actually started. */
    fun start(languageTag: String = localeTag): Boolean {
        if (!hasMicrophonePermission()) {
            emit(SpeechInputState.Failed(SpeechFailureReason.PERMISSION_DENIED))
            return false
        }
        if (!isAvailable()) {
            emit(SpeechInputState.Failed(SpeechFailureReason.NO_MICROPHONE))
            return false
        }
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { start(languageTag) }
            return true
        }

        cancel()
        val active = recognizer ?: newRecognizer().also { recognizer = it }
        active.setRecognitionListener(listener)

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            // Advisory only: many recognisers ignore these, and the ones that honour them
            // read them as a hint. A conversation turn needs the recogniser to wait for a
            // natural pause instead of cutting him off mid-sentence.
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 800L)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, recognizesOffline)
        }

        listening = true
        emit(SpeechInputState.Listening)
        mainHandler.postDelayed(watchdog, WATCHDOG_MILLIS)
        return runCatching {
            active.startListening(intent)
            true
        }.getOrElse {
            finish()
            destroyRecognizer()
            emit(SpeechInputState.Failed(SpeechFailureReason.UNKNOWN))
            false
        }
    }

    /** Stop capturing but let the recogniser deliver its best result. */
    fun stopListening() {
        if (!listening) return
        mainHandler.removeCallbacks(watchdog)
        mainHandler.postDelayed(watchdog, STOP_GRACE_MILLIS)
        runCatching { recognizer?.stopListening() }
    }

    fun cancel() {
        listening = false
        mainHandler.removeCallbacks(watchdog)
        runCatching { recognizer?.cancel() }
    }

    /**
     * Stops the current turn without destroying the recogniser, so the next turn can
     * start immediately. The translator calls this when the speaker lets go.
     */
    fun stop() {
        pendingCallback = null
        cancel()
        if (_state.value is SpeechInputState.Listening) emit(SpeechInputState.Idle)
    }

    fun release() {
        cancel()
        destroyRecognizer()
        emit(SpeechInputState.Idle)
    }

    private fun finish() {
        listening = false
        mainHandler.removeCallbacks(watchdog)
    }

    /**
     * Asks the platform which languages it can recognise on the device itself.
     * Android 13+ only; older versions report "not available" because the API does not exist.
     */
    fun refreshOnDeviceReport(localeTags: List<String>) {
        val available = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext) }.getOrDefault(false)
        if (!available) {
            _onDeviceReport.value = OnDeviceReport(
                available = false,
                checked = true,
                systemAvailable = runCatching {
                    SpeechRecognizer.isRecognitionAvailable(appContext)
                }.getOrDefault(false)
            )
            return
        }
        mainHandler.post {
            val probe = runCatching { SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext) }.getOrNull()
            if (probe == null) {
                _onDeviceReport.value = OnDeviceReport(
                    available = false,
                    checked = true,
                    systemAvailable = systemRecognitionAvailable(),
                    error = "تعذر إنشاء محرك التعرف على الجهاز"
                )
                return@post
            }
            val remaining = localeTags.distinct().toMutableList()
            val installed = mutableSetOf<String>()
            val pending = mutableSetOf<String>()
            val supported = mutableSetOf<String>()
            val perLanguage = mutableMapOf<String, String>()
            var failures = 0
            val finish = {
                runCatching { probe.destroy() }
                _onDeviceReport.value = OnDeviceReport(
                    available = true,
                    systemAvailable = true,
                    checked = true,
                    installed = installed.sorted(),
                    pending = pending.sorted(),
                    supported = supported.sorted(),
                    perLanguage = perLanguage.toMap(),
                    error = if (failures == remaining.size && remaining.isNotEmpty()) "لم يجب محرك الجهاز عن أي لغة" else null
                )
            }
            if (remaining.isEmpty()) {
                finish()
                return@post
            }
            remaining.forEach { tag ->
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, tag)
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                }
                runCatching {
                    probe.checkRecognitionSupport(intent, mainExecutor, object : RecognitionSupportCallback {
                        override fun onSupportResult(recognitionSupport: RecognitionSupport) {
                            installed += recognitionSupport.installedOnDeviceLanguages
                            pending += recognitionSupport.pendingOnDeviceLanguages
                            supported += recognitionSupport.supportedOnDeviceLanguages
                            perLanguage[tag] = when {
                                recognitionSupport.installedOnDeviceLanguages.contains(tag) -> "مثبتة على الجهاز"
                                recognitionSupport.pendingOnDeviceLanguages.contains(tag) -> "قيد التنزيل"
                                recognitionSupport.supportedOnDeviceLanguages.contains(tag) -> "مدعومة وغير مثبتة"
                                else -> "غير مدعومة على الجهاز"
                            }
                            remaining.remove(tag)
                            if (remaining.isEmpty()) finish()
                        }

                        override fun onError(error: Int) {
                            failures += 1
                            perLanguage[tag] = "تعذر السؤال (رمز $error)"
                            remaining.remove(tag)
                            if (remaining.isEmpty()) finish()
                        }
                    })
                }.onFailure {
                    failures += 1
                    perLanguage[tag] = "الواجهة غير متاحة"
                    remaining.remove(tag)
                    if (remaining.isEmpty()) finish()
                }
            }
        }
    }

    private val mainExecutor: java.util.concurrent.Executor
        get() = java.util.concurrent.Executor { command -> mainHandler.post(command) }

    private fun newRecognizer(): SpeechRecognizer =
        if (recognizesOffline) {
            runCatching { SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext) }
                .getOrElse { SpeechRecognizer.createSpeechRecognizer(appContext) }
        } else {
            SpeechRecognizer.createSpeechRecognizer(appContext)
        }

    private fun destroyRecognizer() {
        runCatching { recognizer?.destroy() }
        recognizer = null
    }

    private fun mapError(error: Int): SpeechFailureReason = when (error) {
        SpeechRecognizer.ERROR_NO_MATCH,
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> SpeechFailureReason.NOTHING_HEARD

        SpeechRecognizer.ERROR_NETWORK,
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> SpeechFailureReason.NETWORK

        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> SpeechFailureReason.PERMISSION_DENIED

        SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
        SpeechRecognizer.ERROR_CLIENT -> SpeechFailureReason.BUSY

        ERROR_LANGUAGE_NOT_SUPPORTED,
        ERROR_LANGUAGE_UNAVAILABLE -> SpeechFailureReason.LANGUAGE_NOT_SUPPORTED

        else -> SpeechFailureReason.UNKNOWN
    }

    companion object {
        private const val WATCHDOG_MILLIS = 15_000L
        private const val STOP_GRACE_MILLIS = 6_000L

        // Documented on API 31+; the literals keep the mapping working on older devices too.
        private const val ERROR_LANGUAGE_UNAVAILABLE = 12
        private const val ERROR_LANGUAGE_NOT_SUPPORTED = 13
    }
}
