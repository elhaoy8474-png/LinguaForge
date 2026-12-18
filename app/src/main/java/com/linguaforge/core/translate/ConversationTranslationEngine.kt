package com.linguaforge.core.translate

import com.google.android.gms.tasks.Task
import com.google.mlkit.common.MlKitException
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine

sealed interface TranslationResult {
    data class Success(val text: String) : TranslationResult

    data class Failure(
        val reason: TranslationFailure,
        val detail: String?
    ) : TranslationResult
}

enum class TranslationFailure {
    /** The language model is missing, unsupported, or Play services is not available. */
    MODEL_NOT_AVAILABLE,

    /** The one-time model download could not reach the network. */
    NETWORK,

    /** Nothing was recognised or translated. */
    EMPTY,

    UNKNOWN
}

/**
 * Wraps ML Kit's on-device translator.
 *
 * ML Kit translates fully on the device after a one-time model download per
 * language, so no API key and no server are involved. Each language pair keeps
 * its own client because ML Kit builds a translator per direction; the client is
 * reused for the whole conversation so switching turns does not reload a model.
 */
class ConversationTranslationEngine {
    private val clients = mutableMapOf<String, Translator>()

    private fun clientFor(sourceCode: String, targetCode: String): Translator =
        clients.getOrPut("$sourceCode>$targetCode") {
            Translation.getClient(
                TranslatorOptions.Builder()
                    .setSourceLanguage(sourceCode)
                    .setTargetLanguage(targetCode)
                    .build()
            )
        }

    /**
     * Downloads whatever models this pair needs and reports when they are usable.
     * Safe to call repeatedly; ML Kit skips the download when the model is there.
     */
    /**
     * Checks whether both languages are already installed on the device.
     *
     * It deliberately does NOT download: model downloads are the learner's explicit choice
     * in Settings, never a side effect of opening a screen.
     */
    suspend fun prepare(sourceCode: String, targetCode: String): TranslationResult {
        if (sourceCode == targetCode) return TranslationResult.Success("")
        return try {
            if (isModelInstalled(sourceCode) && isModelInstalled(targetCode)) {
                TranslationResult.Success("")
            } else {
                TranslationResult.Failure(
                    TranslationFailure.MODEL_NOT_AVAILABLE,
                    "translation model not installed"
                )
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            TranslationResult.Failure(classify(error), error.message)
        }
    }

    suspend fun isModelInstalled(code: String): Boolean = try {
        RemoteModelManager.getInstance()
            .isModelDownloaded(TranslateRemoteModel.Builder(code).build())
            .await()
    } catch (t: Throwable) {
        false
    }

    suspend fun translate(text: String, sourceCode: String, targetCode: String): TranslationResult {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return TranslationResult.Failure(TranslationFailure.EMPTY, null)
        if (sourceCode == targetCode) return TranslationResult.Success(trimmed)
        val client = clientFor(sourceCode, targetCode)
        return try {
            val translated = client.translate(trimmed).await()
            if (translated.isBlank()) {
                TranslationResult.Failure(TranslationFailure.EMPTY, null)
            } else {
                TranslationResult.Success(translated.trim())
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            TranslationResult.Failure(classify(error), error.message)
        }
    }

    fun close() {
        clients.values.forEach { client -> runCatching { client.close() } }
        clients.clear()
    }

    private fun classify(error: Throwable): TranslationFailure {
        val message = error.message.orEmpty().lowercase()
        return when {
            message.contains("network") || message.contains("internet") || message.contains("connect") ->
                TranslationFailure.NETWORK
            error is MlKitException -> TranslationFailure.MODEL_NOT_AVAILABLE
            else -> TranslationFailure.UNKNOWN
        }
    }
}

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { value -> if (continuation.isActive) continuation.resume(value) }
    addOnFailureListener { error -> if (continuation.isActive) continuation.resumeWithException(error) }
}
