package com.linguaforge.core.learning

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class StreakState(
    val count: Int,
    val lastActivityDate: LocalDate?
)

object StreakCalculator {
    /**
     * Same-day activity does not increase the streak. Activity on the next
     * calendar day increments it. A gap of two or more days starts at one.
     */
    fun recordActivity(current: StreakState, today: LocalDate): StreakState {
        val last = current.lastActivityDate ?: return StreakState(1, today)
        val gap = ChronoUnit.DAYS.between(last, today)

        return when {
            gap <= 0L -> current
            gap == 1L -> StreakState(current.count.coerceAtLeast(0) + 1, today)
            else -> StreakState(1, today)
        }
    }

    /** Display zero once the last activity was before yesterday. */
    fun displayedCount(current: StreakState, today: LocalDate): Int {
        val last = current.lastActivityDate ?: return 0
        val age = ChronoUnit.DAYS.between(last, today)
        return if (age in 0L..1L) current.count.coerceAtLeast(0) else 0
    }
}
