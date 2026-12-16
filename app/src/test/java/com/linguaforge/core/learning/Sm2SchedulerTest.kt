package com.linguaforge.core.learning

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Sm2SchedulerTest {
    @Test fun firstSuccessfulReviewIsDueTomorrow() {
        val result = Sm2Scheduler.schedule(ReviewState(), quality = 5)
        assertEquals(1, result.dueInDays)
        assertEquals(1, result.state.repetitions)
        assertEquals(2.6, result.state.easeFactor, 0.0001)
    }

    @Test fun secondSuccessfulReviewUsesSixDayInterval() {
        val first = Sm2Scheduler.schedule(ReviewState(), 5).state
        val second = Sm2Scheduler.schedule(first, 5)
        assertEquals(6, second.dueInDays)
        assertEquals(2, second.state.repetitions)
    }

    @Test fun answerAfterRetryIsPassingQualityThreeButLowersEase() {
        val result = Sm2Scheduler.schedule(ReviewState(), quality = 3)
        assertEquals(1, result.dueInDays)
        assertTrue(result.state.easeFactor < 2.5)
        assertEquals(1, result.state.repetitions)
    }

    @Test fun thirdIntervalUsesEaseFactorUpdatedByTheSecondReview() {
        val first = Sm2Scheduler.schedule(ReviewState(), quality = 5).state
        val second = Sm2Scheduler.schedule(first, quality = 3).state
        val third = Sm2Scheduler.schedule(second, quality = 5)
        assertEquals(14, third.dueInDays)
    }

    @Test fun unansweredItemResetsRepetitionsAndSchedulesTomorrow() {
        val previous = ReviewState(easeFactor = 2.2, repetitions = 4, intervalDays = 20)
        val result = Sm2Scheduler.schedule(previous, quality = 1)
        assertEquals(1, result.dueInDays)
        assertEquals(0, result.state.repetitions)
        assertEquals(1, result.state.intervalDays)
    }

    @Test fun easeNeverFallsBelowMinimum() {
        val result = Sm2Scheduler.schedule(
            ReviewState(easeFactor = 1.3, repetitions = 2, intervalDays = 6),
            quality = 3
        )
        assertEquals(1.3, result.state.easeFactor, 0.0001)
    }
}
