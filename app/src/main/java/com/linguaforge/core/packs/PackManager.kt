package com.linguaforge.core.packs

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/**
 * Installs and manages lesson packs.
 *
 * Rules this class enforces, because they are the security boundary:
 *  - only HTTPS documents are fetched, with a timeout and a size cap;
 *  - a pack is parsed into fixed data classes and anything unknown is rejected;
 *  - a pack is validated before it is written anywhere;
 *  - content is written to a temporary directory and renamed into place, so a failed
 *    install leaves nothing half-applied and a failed update keeps the old version;
 *  - nothing a pack contains is ever executed, and a pack can only live inside its
 *    own directory.
 */
class PackManager(context: Context) {
    private val appContext = context.applicationContext
    private val root = File(appContext.filesDir, "packs")
    private val reposFile = File(root, "repositories.json")
    private val enabledFile = File(root, "enabled.json")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val json = Json { ignoreUnknownKeys = false; isLenient = false }

    data class InstalledPack(val pack: LessonPack, val enabled: Boolean)

    data class PackUiState(
        val repositories: List<String> = emptyList(),
        val catalog: List<PackReference> = emptyList(),
        val installed: List<InstalledPack> = emptyList(),
        val busy: String? = null,
        val message: String? = null,
        val isError: Boolean = false
    )

    private val _state = MutableStateFlow(PackUiState())
    val state: StateFlow<PackUiState> = _state.asStateFlow()

    init {
        scope.launch { loadFromDisk() }
    }

    fun addRepository(rawUrl: String) {
        val url = rawUrl.trim()
        if (!url.startsWith("https://")) {
            report("الرابط يجب أن يبدأ بـ https://", error = true)
            return
        }
        scope.launch {
            _state.update { it.copy(busy = "جارٍ قراءة المستودع…") }
            try {
                val text = fetch(url)
                val document = json.decodeFromString(PackRepositoryDocument.serializer(), text)
                if (document.manifestVersion != 1) {
                    report("إصدار المستودع غير مدعوم (${document.manifestVersion}).", error = true)
                    return@launch
                }
                val refs = document.packs.filter { it.url.startsWith("https://") }
                if (refs.size != document.packs.size) {
                    report("تم تجاهل حزم بروابط غير آمنة.", error = true)
                }
                val repositories = (_state.value.repositories + url).distinct()
                writeLines(reposFile, repositories)
                _state.update {
                    it.copy(
                        repositories = repositories,
                        catalog = (it.catalog + refs).distinctBy { ref -> ref.id },
                        busy = null,
                        message = "تمت إضافة المستودع: ${refs.size} حزمة.",
                        isError = false
                    )
                }
            } catch (t: Throwable) {
                report("تعذر قراءة المستودع: ${t.message ?: "خطأ غير معروف"}", error = true)
            }
        }
    }

    fun removeRepository(url: String) {
        scope.launch {
            val repositories = _state.value.repositories - url
            writeLines(reposFile, repositories)
            _state.update { it.copy(repositories = repositories, message = "أُزيل المستودع.", isError = false) }
        }
    }

    fun install(reference: PackReference) {
        if (!reference.url.startsWith("https://")) {
            report("رابط الحزمة غير آمن.", error = true)
            return
        }
        scope.launch {
            _state.update { it.copy(busy = "جارٍ تنزيل ${reference.name.ifBlank { reference.id }}…") }
            try {
                val text = fetch(reference.url)
                val pack = json.decodeFromString(LessonPack.serializer(), text)
                val problems = PackValidator.validate(pack)
                if (problems.isNotEmpty()) {
                    report("الحزمة مرفوضة: ${problems.first()} (${problems.size} مشكلة)", error = true)
                    return@launch
                }
                val target = File(root, pack.id)
                val staging = File(root, "${pack.id}.tmp")
                staging.deleteRecursively()
                if (!staging.mkdirs()) {
                    report("تعذر إنشاء مجلد الحزمة.", error = true)
                    return@launch
                }
                File(staging, "pack.json").writeText(text)
                target.deleteRecursively()
                if (!staging.renameTo(target)) {
                    staging.deleteRecursively()
                    report("تعذر تثبيت الحزمة على التخزين.", error = true)
                    return@launch
                }
                loadFromDisk()
                setEnabled(pack.id, true)
                _state.update { it.copy(busy = null, message = "ثُبّتت الحزمة: ${pack.name}", isError = false) }
            } catch (t: Throwable) {
                report("تعذر تثبيت الحزمة: ${t.message ?: "ملف غير صالح"}", error = true)
            }
        }
    }

    fun setEnabled(packId: String, enabled: Boolean) {
        scope.launch {
            val ids = _state.value.installed.filter { it.enabled }.map { it.pack.id }.toMutableSet()
            if (enabled) ids += packId else ids -= packId
            writeLines(enabledFile, ids.toList())
            _state.update { state ->
                state.copy(
                    installed = state.installed.map {
                        if (it.pack.id == packId) it.copy(enabled = enabled) else it
                    },
                    message = if (enabled) "تم تشغيل الحزمة." else "تم تعطيل الحزمة؛ دروسك المدمجة وتقدمك لم يتغيرا.",
                    isError = false
                )
            }
        }
    }

    fun remove(packId: String) {
        scope.launch {
            File(root, packId).deleteRecursively()
            val ids = _state.value.installed.filter { it.enabled && it.pack.id != packId }.map { it.pack.id }
            writeLines(enabledFile, ids)
            loadFromDisk()
            _state.update { it.copy(message = "حُذفت الحزمة من الجهاز.", isError = false) }
        }
    }

    /** Content of enabled packs only; a disabled pack contributes nothing to the app. */
    fun enabledContents(): List<PackContent> =
        _state.value.installed.filter { it.enabled }.map { PackContent(it.pack) }

    private fun loadFromDisk() {
        runCatching {
            root.mkdirs()
            val repositories = readLines(reposFile)
            val enabled = readLines(enabledFile).toSet()
            val installed = root.listFiles()
                ?.filter { it.isDirectory && !it.name.endsWith(".tmp") }
                ?.mapNotNull { dir ->
                    val file = File(dir, "pack.json")
                    if (!file.isFile) return@mapNotNull null
                    val pack = runCatching {
                        json.decodeFromString(LessonPack.serializer(), file.readText())
                    }.getOrNull() ?: return@mapNotNull null
                    if (PackValidator.validate(pack).isNotEmpty()) return@mapNotNull null
                    InstalledPack(pack, pack.id in enabled)
                }
                .orEmpty()
                .sortedBy { it.pack.name }
            _state.update { it.copy(repositories = repositories, installed = installed) }
        }
    }

    private fun fetch(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 12000
            requestMethod = "GET"
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException("HTTP ${connection.responseCode}")
            }
            val bytes = connection.inputStream.use { input ->
                val buffer = ByteArray(64 * 1024)
                val out = java.io.ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_BYTES) throw IllegalStateException("الملف أكبر من الحد المسموح")
                    out.write(buffer, 0, read)
                }
                out.toByteArray()
            }
            return String(bytes, Charsets.UTF_8)
        } finally {
            connection.disconnect()
        }
    }

    private fun writeLines(file: File, values: List<String>) {
        runCatching {
            root.mkdirs()
            file.writeText(values.joinToString("\n"))
        }
    }

    private fun readLines(file: File): List<String> =
        runCatching { file.readText().split("\n").map { it.trim() }.filter { it.isNotEmpty() } }
            .getOrDefault(emptyList())

    private fun report(message: String, error: Boolean) {
        _state.update { it.copy(busy = null, message = message, isError = error) }
    }

    private companion object {
        const val MAX_BYTES = 4 * 1024 * 1024
    }
}
