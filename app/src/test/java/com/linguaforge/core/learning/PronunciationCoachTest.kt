package com.linguaforge.core.learning

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PronunciationCoachTest {
    @Test fun normalizationDropsCasePunctuationAndYo() {
        assertEquals("чай", PronunciationCoach.normalize("  ЧАЙ?  "))
        assertEquals("елка", PronunciationCoach.normalize("Ёлка"))
    }

    @Test fun identicalWordsAreClose() {
        val verdict = PronunciationCoach.evaluate("Привет", "привет")
        assertEquals(100, verdict.score)
        assertEquals(PronunciationBand.CLOSE, verdict.band)
        assertTrue(verdict.isClose)
    }

    @Test fun oneWrongLetterIsNearNotClose() {
        val verdict = PronunciationCoach.evaluate("привет", "превет")
        assertEquals(83, verdict.score)
        assertEquals(PronunciationBand.NEAR, verdict.band)
        assertFalse(verdict.isClose)
    }

    @Test fun aDifferentWordIsOff() {
        val verdict = PronunciationCoach.evaluate("привет", "кофе")
        assertEquals(PronunciationBand.OFF, verdict.band)
    }

    @Test fun silenceIsOff() {
        val verdict = PronunciationCoach.evaluate("привет", "")
        assertEquals(0, verdict.score)
        assertEquals(PronunciationBand.OFF, verdict.band)
    }

    @Test fun phrasesScoreWordByWord() {
        val verdict = PronunciationCoach.evaluate("Сколько это стоит", "сколько это стоит")
        assertEquals(100, verdict.score)
        assertEquals(PronunciationBand.CLOSE, verdict.band)
    }

    @Test fun oneMissingWordInAPhraseStaysNearNotClose() {
        val verdict = PronunciationCoach.evaluate("Сколько это стоит", "сколько стоит")
        assertTrue(verdict.score in 60..84)
        assertEquals(PronunciationBand.NEAR, verdict.band)
    }

    @Test fun theLimitsAreStatedPlainly() {
        assertTrue(PronunciationCoach.LIMITS_ARABIC.contains("ليس"))
    }
}
