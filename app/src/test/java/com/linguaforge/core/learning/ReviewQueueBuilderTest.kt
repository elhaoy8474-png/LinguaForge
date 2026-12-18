package com.linguaforge.core.learning

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewQueueBuilderTest {
    private fun candidate(
        id: String,
        due: Long?,
        repetitions: Int = 0,
        order: Int = 0
    ) = ReviewCandidate(
        wordId = id,
        original = "слово-$id",
        primaryMeaning = "معنى $id",
        arabicPronunciation = "سلوڤا",
        ipa = "/slovə/",
        repetitions = repetitions,
        intervalDays = if (repetitions > 0) 6 else 0,
        easeFactor = 2.5,
        dueEpochDay = due,
        order = order
    )

    @Test fun dueCardsComeBeforeNewOnes() {
        val cards = ReviewQueueBuilder.build(
            candidates = listOf(
                candidate("new", due = null, order = 1),
                candidate("due-late", due = 19000, order = 2),
                candidate("due-early", due = 18000, order = 3)
            ),
            todayEpochDay = 19000,
            limit = 10
        )
        assertEquals(listOf("due-early", "due-late", "new"), cards.map { it.wordId })
    }

    @Test fun futureCardsAreNotIncluded() {
        val cards = ReviewQueueBuilder.build(
            candidates = listOf(candidate("later", due = 19001), candidate("now", due = 19000)),
            todayEpochDay = 19000,
            limit = 10
        )
        assertEquals(listOf("now"), cards.map { it.wordId })
    }

    @Test fun sessionSizeIsRespected() {
        val candidates = (1..30).map { candidate("w$it", due = null, order = it) }
        val cards = ReviewQueueBuilder.build(candidates, todayEpochDay = 19000, limit = 12)
        assertEquals(12, cards.size)
    }

    @Test fun reviewedWordsAreAskedInProduction() {
        val cards = ReviewQueueBuilder.build(
            candidates = listOf(
                candidate("seen", due = 19000, repetitions = 2),
                candidate("fresh", due = null)
            ),
            todayEpochDay = 19000,
            limit = 10
        )
        assertEquals(ReviewDirection.ARABIC_TO_FOREIGN, cards.first { it.wordId == "seen" }.direction)
        assertEquals(ReviewDirection.FOREIGN_TO_ARABIC, cards.first { it.wordId == "fresh" }.direction)
    }

    @Test fun promptAndAnswerFollowTheDirection() {
        val cards = ReviewQueueBuilder.build(
            candidates = listOf(candidate("seen", due = 19000, repetitions = 1)),
            todayEpochDay = 19000
        )
        val card = cards.single()
        assertEquals("معنى seen", card.prompt)
        assertEquals("слово-seen", card.answer)
    }

    @Test fun duplicatesAreDropped() {
        val cards = ReviewQueueBuilder.build(
            candidates = listOf(
                candidate("dup", due = 19000),
                candidate("dup", due = 19000)
            ),
            todayEpochDay = 19000
        )
        assertEquals(1, cards.size)
    }

    @Test fun newWordsFillTheRestOfTheSession() {
        val candidates = listOf(candidate("due", due = 18000)) +
            (1..5).map { candidate("n$it", due = null, order = it) }
        val cards = ReviewQueueBuilder.build(candidates, todayEpochDay = 19000, limit = 4)
        assertEquals(4, cards.size)
        assertEquals("due", cards.first().wordId)
        assertTrue(cards.drop(1).all { it.direction == ReviewDirection.FOREIGN_TO_ARABIC })
    }
}
