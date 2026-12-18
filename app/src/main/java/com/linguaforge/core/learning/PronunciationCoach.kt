package com.linguaforge.core.learning

import kotlin.math.max
import kotlin.math.roundToInt

enum class PronunciationBand { CLOSE, NEAR, OFF }

/**
 * What the app can honestly say about a recording.
 *
 * The comparison is between the word the learner was asked to say and the text the
 * device's speech recogniser returned. It is a text comparison, not a phonetic one:
 * it can catch a wrong word, a missing syllable, an added or dropped ending, and it
 * cannot judge vowel quality, stress, or the difference between two sounds that the
 * recogniser itself hears as the same word.
 */
data class PronunciationVerdict(
    val expected: String,
    val recognized: String,
    val score: Int,
    val band: PronunciationBand,
    val messageArabic: String
) {
    val isClose: Boolean get() = band == PronunciationBand.CLOSE
}

object PronunciationCoach {
    const val CLOSE_THRESHOLD = 85
    const val NEAR_THRESHOLD = 60

    const val LIMITS_ARABIC =
        "الحكم مبني على الكلمة التي سمعها محرك التعرف على الكلام في جهازك، وليس على تحليل صوتي " +
            "دقيق. \"قريب\" تعني أن الجهاز سمع الكلمة صحيحة؛ لا تعني أن النبر أو مخارج الحروف " +
            "مطابقة تماماً. وإذا سمع الجهاز كلمة أخرى صحيحة المعنى فسيعتبرها بعيدة."

    fun normalize(text: String): String = text
        .lowercase()
        .replace('ё', 'е')
        .replace(Regex("[\\p{Punct}«»„“”…]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    /**
     * Similarity 0..100 between the expected text and what was recognised.
     * Single words are compared whole; phrases are scored word by word, so one
     * missed word in a sentence does not zero the whole attempt.
     */
    fun score(expected: String, recognized: String): Int {
        val left = normalize(expected)
        val right = normalize(recognized)
        if (left.isEmpty() && right.isEmpty()) return 100
        if (left.isEmpty() || right.isEmpty()) return 0

        val leftWords = left.split(' ').filter { it.isNotEmpty() }
        val rightWords = right.split(' ').filter { it.isNotEmpty() }
        if (leftWords.size <= 1) return similarity(left, right)

        val perWord = leftWords.map { target ->
            rightWords.maxOf { candidate -> similarity(target, candidate) }
        }
        return perWord.average().roundToInt().coerceIn(0, 100)
    }

    fun evaluate(expected: String, recognized: String): PronunciationVerdict {
        val value = score(expected, recognized)
        val band = when {
            value >= CLOSE_THRESHOLD -> PronunciationBand.CLOSE
            value >= NEAR_THRESHOLD -> PronunciationBand.NEAR
            else -> PronunciationBand.OFF
        }
        val message = when (band) {
            PronunciationBand.CLOSE -> "قريب. الجهاز سمع الكلمة كما هي."
            PronunciationBand.NEAR -> "قريب، لكن فيه حرف أو مقطع مختلف. أعد المحاولة ببطء."
            PronunciationBand.OFF -> "بعيد. الجهاز سمع كلمة مختلفة. استمع للنطق وحاول تاني."
        }
        return PronunciationVerdict(
            expected = expected,
            recognized = recognized,
            score = value,
            band = band,
            messageArabic = message
        )
    }

    private fun similarity(left: String, right: String): Int {
        val distance = levenshtein(left, right)
        val denominator = max(left.length, right.length)
        if (denominator == 0) return 100
        return (((denominator - distance).toDouble() / denominator) * 100.0)
            .toInt()
            .coerceIn(0, 100)
    }

    private fun levenshtein(left: String, right: String): Int {
        var previous = IntArray(right.length + 1) { it }
        var current = IntArray(right.length + 1)

        for (i in left.indices) {
            current[0] = i + 1
            for (j in right.indices) {
                val substitutionCost = if (left[i] == right[j]) 0 else 1
                current[j + 1] = minOf(
                    current[j] + 1,
                    previous[j + 1] + 1,
                    previous[j] + substitutionCost
                )
            }
            val swap = previous
            previous = current
            current = swap
        }
        return previous[right.length]
    }
}
