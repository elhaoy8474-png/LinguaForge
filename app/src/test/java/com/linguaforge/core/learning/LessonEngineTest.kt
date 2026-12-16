package com.linguaforge.core.learning

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonEngineTest {
    @Test fun firstTryCorrectGetsQualityFiveAndAdvances() {
        val (next, result) = LessonEngine.submitAnswer(LessonSession(listOf("a", "b")), true)
        assertEquals(LessonAnswerResult.Completed(5), result)
        assertEquals("b", next.currentItemId)
        assertEquals(5, next.completedQualities["a"])
    }

    @Test fun correctAfterOneRetryGetsQualityThree() {
        val (retried, _) = LessonEngine.submitAnswer(LessonSession(listOf("a", "b")), false)
        val (next, result) = LessonEngine.submitAnswer(retried, true)
        assertEquals(LessonAnswerResult.Completed(3), result)
        assertEquals(3, next.completedQualities["a"])
    }

    @Test fun thirdWrongAttemptQueuesItemAndEndsLesson() {
        var session = LessonSession(listOf("a", "b"))
        repeat(2) {
            val (next, result) = LessonEngine.submitAnswer(session, false)
            assertTrue(result is LessonAnswerResult.Retry)
            session = next
        }
        val (ended, result) = LessonEngine.submitAnswer(session, false)
        assertEquals(LessonAnswerResult.MovedToReviewAndEnded, result)
        assertTrue(ended.isEnded)
        assertEquals(listOf("a"), ended.reviewQueue)
    }

    @Test fun unansweredItemGetsQualityOneAndMovesForward() {
        val next = LessonEngine.markUnanswered(LessonSession(listOf("a", "b")))
        assertEquals(1, next.completedQualities["a"])
        assertEquals("b", next.currentItemId)
        assertFalse(next.isEnded)
    }

    @Test fun allSixExerciseTypesAreSupported() {
        assertEquals(6, LessonEngine.supportedExerciseTypes.size)
    }
}
