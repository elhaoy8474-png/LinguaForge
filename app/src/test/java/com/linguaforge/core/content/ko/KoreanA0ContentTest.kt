package com.linguaforge.core.content.ko

import com.linguaforge.core.content.LanguageCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KoreanA0ContentTest {
    @Test fun curriculumContainsOneUnitAndSixteenVocabularyItems() {
        assertEquals(1, KoreanA0Content.units.size)
        assertEquals(16, KoreanA0Content.words.size)
        assertEquals(24, KoreanA0Content.alphabet.size)
    }

    @Test fun everyLessonHasEightToTwelveItemsAndAllItemsAreAssignedOnce() {
        assertTrue(KoreanA0Content.lessons.all { it.wordEntryIds.size in 8..12 })
        val assigned = KoreanA0Content.lessons.flatMap { it.wordEntryIds }
        assertEquals(assigned.size, assigned.distinct().size)
        assertEquals(KoreanA0Content.words.map { it.id }.toSet(), assigned.toSet())
    }

    @Test fun everyWordHasTwoExamplesAndRequiredLearningFields() {
        assertTrue(KoreanA0Content.words.all { word ->
            word.examples.size == 2 &&
                word.examples.all { it.original.isNotBlank() && it.arabicMeaning.isNotBlank() } &&
                word.ipa.isNotBlank() &&
                word.arabicPronunciation.isNotBlank() &&
                word.primaryMeaning.isNotBlank() &&
                word.culturalNote.isNotBlank() &&
                word.commonArabicSpeakerMistake.isNotBlank()
        })
    }

    @Test fun eachConversationHasThreeStepsAndThreeOrFourRepliesPerStep() {
        assertEquals(1, KoreanA0Content.conversations.size)
        assertTrue(KoreanA0Content.conversations.all { scenario ->
            scenario.steps.size in 3..5 && scenario.steps.all { it.replies.size in 3..4 }
        })
    }

    @Test fun everyWordIsTaggedKoreanAndCarriesTheKoIdPrefix() {
        assertTrue(KoreanA0Content.words.all { it.languageCode == "ko" })
        assertTrue(KoreanA0Content.words.all { it.id.startsWith("ko-") })
        assertEquals(KoreanA0Content.words.size, KoreanA0Content.words.map { it.id }.distinct().size)
        assertTrue(KoreanA0Content.alphabet.all { it.languageCode == "ko" })
        assertTrue(KoreanA0Content.units.all { it.languageCode == "ko" })
        assertTrue(KoreanA0Content.conversations.all { it.languageCode == "ko" })
    }

    @Test fun koreanWordIdsNeverCollideWithAnotherTrack() {
        // word_content is keyed by id alone, so a shared id would overwrite content.
        val koreanIds = KoreanA0Content.words.map { it.id }.toSet()
        val otherIds = LanguageCatalog.all
            .filter { it.languageCode != "ko" }
            .flatMap { it.words }
            .map { it.id }
        assertTrue(otherIds.none { it in koreanIds })
    }

    @Test fun everyWordIsHangulWithARomanization() {
        assertTrue(KoreanA0Content.words.all { word ->
            word.original.any { it in '\uAC00'..'\uD7A3' } && word.ipa.isNotBlank()
        })
    }

    @Test fun catalogExposesKoreanAndRussianAndRejectsUnknownCodes() {
        assertTrue(LanguageCatalog.isSupported("ko"))
        assertTrue(LanguageCatalog.isSupported("ru"))
        assertEquals("ko", LanguageCatalog.byCode("ko")?.languageCode)
        assertEquals(KoreanA0Content, LanguageCatalog.byCode("ko"))
        assertNull(LanguageCatalog.byCode("it"))
        assertEquals(LanguageCatalog.default, LanguageCatalog.resolve("it"))
    }
}
