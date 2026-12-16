package com.linguaforge.core.learning

import org.junit.Assert.assertEquals
import org.junit.Test

class PronunciationScorerTest {
    @Test fun identicalTextScoresOneHundred() {
        assertEquals(100, PronunciationScorer.score("привет", "привет"))
    }

    @Test fun comparisonIgnoresCaseAndOuterWhitespace() {
        assertEquals(100, PronunciationScorer.score(" Hello ", "hello"))
    }

    @Test fun oneSubstitutionProducesNormalizedScore() {
        assertEquals(80, PronunciationScorer.score("hello", "hallo"))
    }

    @Test fun emptyInputsAreHandledExplicitly() {
        assertEquals(100, PronunciationScorer.score("", "  "))
        assertEquals(0, PronunciationScorer.score("hello", ""))
    }

    @Test fun unrelatedTextCannotProduceNegativeScore() {
        assertEquals(0, PronunciationScorer.score("abc", "xyz"))
    }
}
