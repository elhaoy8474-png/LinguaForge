package com.linguaforge.core.learning

import kotlin.math.roundToInt

/**
 * Pure SM-2 scheduling logic.
 *
 * A first-try correct answer is quality 5; a correct answer after a retry is 3;
 * an unanswered item is 1. Quality 1 resets the repetition sequence.
 */
data class ReviewState(
    val easeFactor: Double = 2.5,
    val repetitions: Int = 0,
    val intervalDays: Int = 0
)

data class ReviewResult(
    val state: ReviewState,
    val dueInDays: Int
)

object Sm2Scheduler {
    const val EASE_START = 2.5
    const val EASE_MIN = 1.3

    fun schedule(previous: ReviewState, quality: Int): ReviewResult {
        require(quality in 0..5) { "SM-2 quality must be between 0 and 5" }

        val safeEase = previous.easeFactor.coerceAtLeast(EASE_MIN)
        val nextEase = if (quality >= 4) {
            updatedEase(safeEase, quality).coerceAtLeast(EASE_MIN)
        } else {
            updatedEase(safeEase, quality).coerceAtLeast(EASE_MIN)
        }

        if (quality < 3) {
            val reset = ReviewState(
                easeFactor = nextEase,
                repetitions = 0,
                intervalDays = 1
            )
            return ReviewResult(reset, 1)
        }

        val nextRepetitions = previous.repetitions + 1
        val interval = when (nextRepetitions) {
            1 -> 1
            2 -> 6
            else -> (previous.intervalDays.coerceAtLeast(6) * nextEase)
                .roundToInt()
                .coerceAtLeast(1)
        }

        val next = ReviewState(
            easeFactor = nextEase,
            repetitions = nextRepetitions,
            intervalDays = interval
        )
        return ReviewResult(next, interval)
    }

    private fun updatedEase(ease: Double, quality: Int): Double {
        val difference = 5 - quality
        return ease + (0.1 - difference * (0.08 + difference * 0.02))
    }
}
