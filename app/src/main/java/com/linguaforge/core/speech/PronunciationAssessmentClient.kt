package com.linguaforge.core.speech

import android.util.Base64
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** One phoneme the service scored, with the alternatives it actually heard. */
data class PhonemeScore(
    val phoneme: String,
    val accuracy: Double,
    val alternatives: List<Pair<String, Double>>
) {
    val bestAlternative: Pair<String, Double>? get() = alternatives.firstOrNull()
}

data class AssessmentResult(
    val accuracy: Double,
    val fluency: Double,
    val completeness: Double,
    val pron: Double,
    val phonemes: List<PhonemeScore>
) {
    /** Phonemes the service heard as something else, worst first. */
    val weak: List<PhonemeScore>
        get() = phonemes.filter { it.accuracy < 60.0 }.sortedBy { it.accuracy }
}

/**
 * Online pronunciation assessment over the short-audio REST endpoint.
 *
 * The point of it: it scores the sound itself, at phoneme level, and returns the
 * phonemes it actually heard with their scores, so the app can say "this sound came out as
 * that one" from data instead of guessing from a transcript.
 *
 * Nothing here runs without a key, and no caller blocks on it: the app falls back to the
 * on-device approximate comparison when the key is missing, the network is down, or the
 * service takes too long.
 */
class PronunciationAssessmentClient {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun assess(
        wav: File,
        languageTag: String,
        referenceText: String,
        key: String,
        region: String,
        timeoutMs: Int = 8000
    ): AssessmentResult? {
        if (key.isBlank() || region.isBlank() || referenceText.isBlank()) return null
        if (!wav.exists() || wav.length() <= 44L) return null
        val config = buildString {
            append("{\"ReferenceText\":\"")
            append(referenceText.replace("\\", "\\\\").replace("\"", "\\\""))
            append("\",\"GradingSystem\":\"HundredMark\",\"Granularity\":\"Phoneme\"")
            append(",\"EnableMiscue\":true}")
        }
        val header = Base64.encodeToString(config.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val url = URL(
            "https://" + region.trim() +
                ".stt.speech.microsoft.com/speech/recognition/conversation/cognitiveservices/v1?language=" +
                languageTag
        )
        var connection: HttpURLConnection? = null
        return try {
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("Ocp-Apim-Subscription-Key", key.trim())
                setRequestProperty("Pronunciation-Assessment", header)
                setRequestProperty("Content-Type", "audio/wav; codecs=audio/pcm; samplerate=16000")
                setRequestProperty("Accept", "application/json")
            }
            connection.outputStream.use { out -> out.write(wav.readBytes()) }
            if (connection.responseCode !in 200..299) return null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            parse(body)
        } catch (t: Throwable) {
            null
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    private fun parse(body: String): AssessmentResult? = runCatching {
        val root = json.parseToJsonElement(body).jsonObject
        if (root["RecognitionStatus"]?.jsonPrimitive?.content != "Success") return null
        val best = root["NBest"]?.jsonArray?.firstOrNull()?.jsonObject ?: return null
        val overall = best["PronunciationAssessment"]?.jsonObject
        val phonemes = best["Words"]?.jsonArray.orEmpty().flatMap { word ->
            word.jsonObject["Phonemes"]?.jsonArray.orEmpty().mapNotNull { entry ->
                val phoneme = entry.jsonObject
                val scored = phoneme["PronunciationAssessment"]?.jsonObject ?: return@mapNotNull null
                val symbol = phoneme["Phoneme"]?.jsonPrimitive?.content ?: return@mapNotNull null
                val alternatives = scored["NBestPhonemes"]?.jsonArray.orEmpty().mapNotNull { alt ->
                    val altObject = alt.jsonObject
                    val name = altObject["Phoneme"]?.jsonPrimitive?.content ?: return@mapNotNull null
                    val score = altObject["Score"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                    name to score
                }
                PhonemeScore(
                    phoneme = symbol,
                    accuracy = scored["AccuracyScore"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                    alternatives = alternatives.filterNot { it.first == symbol }
                )
            }
        }
        AssessmentResult(
            accuracy = overall?.get("AccuracyScore")?.jsonPrimitive?.doubleOrNull ?: 0.0,
            fluency = overall?.get("FluencyScore")?.jsonPrimitive?.doubleOrNull ?: 0.0,
            completeness = overall?.get("CompletenessScore")?.jsonPrimitive?.doubleOrNull ?: 0.0,
            pron = overall?.get("PronScore")?.jsonPrimitive?.doubleOrNull ?: 0.0,
            phonemes = phonemes
        )
    }.getOrNull()
}

/**
 * Turns an assessment into Arabic feedback that matches what the data says. The symbols
 * are the service's own IPA phonemes; the Arabic gloss names the sound the learner is
 * being drilled on, and the "heard instead" part is the service's own alternative, never
 * a guess.
 */
object AssessmentFeedback {

    private val gloss = mapOf(
        "ʌ" to "ㅓ (أُو مفتوحة)",
        "o" to "ㅗ (أُو مدوّرة)",
        "oʊ" to "ㅗ (أُو مدوّرة)",
        "ɯ" to "ㅡ (مسطّحة، الشفايف سايبة)",
        "u" to "ㅜ (أُو مدوّرة)",
        "ɨ" to "ы (مفخّمة)",
        "i" to "и (رقيقة)",
        "l" to "ㄹ / л (بين الراء واللام)",
        "ɫ" to "л مفخّمة",
        "lʲ" to "ль مرقّقة",
        "r" to "р",
        "ɡ" to "ㄱ / г (گ مش غ)"
    )

    private fun name(symbol: String): String =
        gloss[symbol]?.let { "$symbol = $it" } ?: symbol

    fun arabic(result: AssessmentResult, languageName: String): String {
        val lines = mutableListOf<String>()
        lines += "درجة النطق ${result.pron.toInt()} من ١٠٠، ودقة الأصوات ${result.accuracy.toInt()}، واكتمال الكلام ${result.completeness.toInt()}."
        val weak = result.weak.take(3)
        if (weak.isEmpty()) {
            lines += "مفيش صوت تحت ٦٠. النطق قريب من النطق الأصلي."
        } else {
            weak.forEach { phoneme ->
                val heard = phoneme.bestAlternative
                val tail = if (heard != null) {
                    " وأقرب حاجة المحرك سمعها ${name(heard.first)} بدرجة ${heard.second.toInt()}."
                } else {
                    "."
                }
                lines += "الصوت ${name(phoneme.phoneme)} جاب ${phoneme.accuracy.toInt()} من ١٠٠$tail"
            }
        }
        lines += "ده تقييم من خدمة Azure على الصوت نفسه، بدرجة كل صوت على حدة. الدرجة مش امتحان: قارن بتسجيلك واسمعه جنب النطق الأصلي."
        return lines.joinToString("\n")
    }
}
