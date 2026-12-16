package com.linguaforge.core.learning

import kotlin.math.max

object PronunciationScorer {
    /**
     * Returns normalized Levenshtein similarity in the range 0..100.
     * Comparison is case-insensitive and ignores leading/trailing whitespace.
     */
    fun score(expected: String, recognized: String): Int {
        val left = expected.trim().lowercase()
        val right = recognized.trim().lowercase()

        if (left.isEmpty() && right.isEmpty()) return 100
        if (left.isEmpty() || right.isEmpty()) return 0

        val distance = levenshtein(left, right)
        val denominator = max(left.length, right.length)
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
