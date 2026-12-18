package com.linguaforge.core.translate

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateRemoteModel
import java.io.File
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resumeWithException

enum class ModelStatus { UNKNOWN, NOT_INSTALLED, DOWNLOADING, INSTALLED, FAILED }

/**
 * One ML Kit translation model the app can keep on the device.
 *
 * ML Kit gives no byte-level progress for a model download, only "started" and "done",
 * so [status] and [startedAtMs] are the truth and the UI shows an honest indeterminate
 * bar with elapsed time instead of a percentage it cannot know.
 */
data class TranslationModelInfo(
    val code: String,
    val displayNameArabic: String,
    val status: ModelStatus = ModelStatus.UNKNOWN,
    val bytesOnDisk: Long? = null,
    val startedAtMs: Long? = null
) {
    val sizeLabel: String?
        get() = bytesOnDisk?.takeIf { it > 0 }?.let { bytes ->
            if (bytes >= 1024L * 1024L) "${bytes / (1024L * 1024L)} م.ب" else "${bytes / 1024L} ك.ب"
        }
}

/**
 * Owns the on-device translation models: what is installed, downloading one ahead of
 * time with visible state, and deleting one to free space.
 *
 * Translation itself never touches the network once a model is installed; this class
 * only manages the one-time download that ML Kit needs per language.
 */
class OfflineModelManager(context: Context) {
    private val appContext = context.applicationContext
    private val remote = RemoteModelManager.getInstance()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _models = MutableStateFlow(
        TranslationLanguages.all.map { TranslationModelInfo(it.code, it.displayNameArabic) }
    )
    val models: StateFlow<List<TranslationModelInfo>> = _models.asStateFlow()

    init {
        scope.launch { refresh() }
    }

    fun refresh() {
        scope.launch {
            TranslationLanguages.all.forEach { language ->
                val installed = runCatching { isDownloaded(language.code) }.getOrDefault(false)
                update(language.code) {
                    it.copy(
                        status = if (installed) ModelStatus.INSTALLED else ModelStatus.NOT_INSTALLED,
                        bytesOnDisk = if (installed) measureBytes(language.code) else null,
                        startedAtMs = null
                    )
                }
            }
        }
    }

    /** Downloads the model for [code]; safe to call when it is already installed. */
    fun download(code: String) {
        val current = _models.value.firstOrNull { it.code == code }
        if (current?.status == ModelStatus.DOWNLOADING) return
        update(code) { it.copy(status = ModelStatus.DOWNLOADING, startedAtMs = System.currentTimeMillis()) }
        scope.launch {
            val result = runCatching {
                val model = TranslateRemoteModel.Builder(code).build()
                remote.download(model, DownloadConditions.Builder().build()).awaitTask()
            }
            update(code) {
                if (result.isSuccess) {
                    it.copy(
                        status = ModelStatus.INSTALLED,
                        startedAtMs = null,
                        bytesOnDisk = measureBytes(code)
                    )
                } else {
                    it.copy(status = ModelStatus.FAILED, startedAtMs = null)
                }
            }
        }
    }

    fun delete(code: String) {
        scope.launch {
            runCatching {
                val model = TranslateRemoteModel.Builder(code).build()
                remote.deleteDownloadedModel(model).awaitTask()
            }
            update(code) {
                it.copy(status = ModelStatus.NOT_INSTALLED, bytesOnDisk = null, startedAtMs = null)
            }
        }
    }

    fun installedCount(): Int = _models.value.count { it.status == ModelStatus.INSTALLED }

    private suspend fun isDownloaded(code: String): Boolean {
        val model = TranslateRemoteModel.Builder(code).build()
        return remote.isModelDownloaded(model).awaitTask()
    }

    /**
     * Best-effort on-disk size. ML Kit keeps models inside the app's private storage but
     * does not publish a path, so this walks the app directories and sums anything that
     * looks like a translate model. A null result means "could not measure", not zero.
     */
    private fun measureBytes(code: String): Long? {
        val roots = listOfNotNull(appContext.filesDir, appContext.noBackupFilesDir)
        var total = 0L
        var found = false
        roots.forEach { root ->
            root.walkTopDown()
                .filter { it.isDirectory && it.name.contains("translate", ignoreCase = true) }
                .forEach { dir ->
                    dir.walkTopDown().filter { it.isFile }.forEach { file ->
                        total += file.length()
                        found = true
                    }
                }
        }
        return if (found) total else null
    }

    private fun update(code: String, transform: (TranslationModelInfo) -> TranslationModelInfo) {
        _models.update { list ->
            list.map { if (it.code == code) transform(it) else it }
        }
    }
}

private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { value -> if (continuation.isActive) continuation.resume(value) }
    addOnFailureListener { error -> if (continuation.isActive) continuation.resumeWithException(error) }
}
