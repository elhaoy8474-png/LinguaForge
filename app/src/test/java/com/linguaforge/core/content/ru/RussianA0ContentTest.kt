package com.linguaforge.core.content.ru

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RussianA0ContentTest {
    @Test fun curriculumContainsThreeUnitsAndFortyEightVocabularyItems() {
        assertEquals(3, RussianA0Content.units.size)
        assertEquals(48, RussianA0Content.words.size)
        assertEquals(33, RussianA0Content.alphabet.size)
    }

    @Test fun everyLessonHasEightToTwelveItemsAndAllItemsAreAssignedOnce() {
        assertTrue(RussianA0Content.lessons.all { it.wordEntryIds.size in 8..12 })
        val assigned = RussianA0Content.lessons.flatMap { it.wordEntryIds }
        assertEquals(assigned.size, assigned.distinct().size)
        assertEquals(RussianA0Content.words.map { it.id }.toSet(), assigned.toSet())
    }

    @Test fun everyWordHasTwoExamplesAndRequiredLearningFields() {
        assertTrue(RussianA0Content.words.all { word ->
            word.examples.size == 2 &&
                word.ipa.isNotBlank() &&
                word.arabicPronunciation.isNotBlank() &&
                word.primaryMeaning.isNotBlank() &&
                word.culturalNote.isNotBlank() &&
                word.commonArabicSpeakerMistake.isNotBlank()
        })
    }

    @Test fun eachConversationHasThreeStepsAndThreeOrFourRepliesPerStep() {
        assertEquals(5, RussianA0Content.conversations.size)
        assertTrue(RussianA0Content.conversations.all { scenario ->
            scenario.steps.size in 3..5 && scenario.steps.all { it.replies.size in 3..4 }
        })
    }
}
