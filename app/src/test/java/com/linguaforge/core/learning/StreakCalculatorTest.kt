package com.linguaforge.core.learning

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class StreakCalculatorTest {
    private val today = LocalDate.of(2026, 12, 17)

    @Test fun sameDayDoesNotIncrement() {
        val state = StreakState(4, today)
        assertEquals(state, StreakCalculator.recordActivity(state, today))
    }

    @Test fun activityTomorrowIncrements() {
        val state = StreakState(4, today.minusDays(1))
        assertEquals(5, StreakCalculator.recordActivity(state, today).count)
    }

    @Test fun gapOfTwoDaysRestartsAtOne() {
        val state = StreakState(8, today.minusDays(2))
        assertEquals(1, StreakCalculator.recordActivity(state, today).count)
    }

    @Test fun gapOfOneWeekRestartsAtOne() {
        val state = StreakState(8, today.minusDays(7))
        assertEquals(1, StreakCalculator.recordActivity(state, today).count)
    }

    @Test fun displayIsZeroWhenLastActivityWasBeforeYesterday() {
        val state = StreakState(8, today.minusDays(2))
        assertEquals(0, StreakCalculator.displayedCount(state, today))
    }

    @Test fun displayKeepsStreakForYesterdayAndToday() {
        assertEquals(8, StreakCalculator.displayedCount(StreakState(8, today), today))
        assertEquals(8, StreakCalculator.displayedCount(StreakState(8, today.minusDays(1)), today))
    }
}
