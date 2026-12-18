package com.linguaforge.core.learning

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewSessionEngineTest {
    private fun card(
        id: String = "ru-hello",
        direction: ReviewDirection = ReviewDirection.FOREIGN_TO_ARABIC,
        original: String = "Чай",
        meaning: String = "شاي",
        repetitions: Int = 0,
        intervalDays: Int = 0,
        ease: Double = 2.5
    ) = ReviewCard(
        wordId = id,
        direction = direction,
        original = original,
        primaryMeaning = meaning,
        arabicPronunciation = "تشاي",
        ipa = "/tɕaj/",
        priorEase = ease,
        priorRepetitions = repetitions,
        priorIntervalDays = intervalDays
    )

    @Test fun revealDoesNotAdvanceTheSession() {
        val session = ReviewSessionEngine.reveal(ReviewSessionEngine.start(listOf(card(), card("b"))))
        assertTrue(session.revealed)
        assertEquals(0, session.index)
        assertEquals(2, session.total)
    }

    @Test fun gradeRecordsSm2IntervalAndAdvances() {
        val start = ReviewSessionEngine.start(listOf(card(repetitions = 2, intervalDays = 6), card("b")))
        val (next, graded) = ReviewSessionEngine.grade(start, ReviewGrade.GOOD)
        assertEquals(1, next.index)
        assertEquals(1, next.graded.size)
        assertFalse(next.revealed)
        assertEquals(15, graded?.nextIntervalDays)
        assertEquals(4, graded?.quality)
        assertEquals("ru-hello", graded?.wordId)
    }

    @Test fun gradingTheLastCardFinishesTheSession() {
        val start = ReviewSessionEngine.start(listOf(card()))
        val (next, _) = ReviewSessionEngine.grade(start, ReviewGrade.AGAIN)
        assertTrue(next.finished)
        assertNull(next.current)
        assertEquals(1, next.graded.single().nextIntervalDays)
    }

    @Test fun rememberedCountIgnoresFailedCards() {
        var session = ReviewSessionEngine.start(listOf(card("a"), card("b")))
        session = ReviewSessionEngine.grade(session, ReviewGrade.GOOD).first
        session = ReviewSessionEngine.grade(session, ReviewGrade.AGAIN).first
        assertEquals(1, session.rememberedCount)
        assertEquals(2, session.graded.size)
    }

    @Test fun typedProductionIgnoresCaseAndPunctuation() {
        val session = ReviewSessionEngine.typeAnswer(
            ReviewSessionEngine.start(listOf(card(direction = ReviewDirection.ARABIC_TO_FOREIGN))),
            "чай!"
        )
        val checked = ReviewSessionEngine.checkTypedAnswer(session)
        assertEquals(AutoAnswerVerdict.CORRECT, checked.autoVerdict)
        assertEquals(ReviewGrade.GOOD, ReviewSessionEngine.suggestedGrade(checked.autoVerdict))
    }

    @Test fun typedProductionTreatsOneExtraLetterAsNear() {
        val session = ReviewSessionEngine.typeAnswer(
            ReviewSessionEngine.start(listOf(card(direction = ReviewDirection.ARABIC_TO_FOREIGN))),
            "чаай"
        )
        val checked = ReviewSessionEngine.checkTypedAnswer(session)
        assertEquals(AutoAnswerVerdict.NEAR, checked.autoVerdict)
        assertEquals(ReviewGrade.HARD, ReviewSessionEngine.suggestedGrade(checked.autoVerdict))
    }

    @Test fun typedProductionRejectsADifferentWord() {
        val session = ReviewSessionEngine.typeAnswer(
            ReviewSessionEngine.start(listOf(card(direction = ReviewDirection.ARABIC_TO_FOREIGN))),
            "кофе"
        )
        val checked = ReviewSessionEngine.checkTypedAnswer(session)
        assertEquals(AutoAnswerVerdict.WRONG, checked.autoVerdict)
        assertEquals(ReviewGrade.AGAIN, ReviewSessionEngine.suggestedGrade(checked.autoVerdict))
    }

    @Test fun checkingARecognitionCardChangesNothing() {
        val start = ReviewSessionEngine.start(listOf(card()))
        val checked = ReviewSessionEngine.checkTypedAnswer(start)
        assertNull(checked.autoVerdict)
        assertFalse(checked.revealed)
    }

    @Test fun easierGradePushesTheCardFurthestOut() {
        val preview = ReviewSessionEngine.previewIntervals(card(repetitions = 2, intervalDays = 6))
        assertEquals(1, preview[ReviewGrade.AGAIN])
        assertTrue(preview.getValue(ReviewGrade.EASY) > preview.getValue(ReviewGrade.HARD))
        assertTrue(preview.getValue(ReviewGrade.HARD) > preview.getValue(ReviewGrade.AGAIN))
    }

    @Test fun sessionRequiresAtLeastOneCard() {
        var threw = false
        try {
            ReviewSessionEngine.start(emptyList())
        } catch (expected: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)
    }
}
