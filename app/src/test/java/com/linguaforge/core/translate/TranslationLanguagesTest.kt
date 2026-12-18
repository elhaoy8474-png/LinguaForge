package com.linguaforge.core.translate

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TranslationLanguagesTest {

    @Test
    fun codesAreUnique() {
        val codes = TranslationLanguages.all.map { it.code }
        assertEquals(codes.size, codes.toSet().size)
    }

    @Test
    fun everyCodeIsATwoLetterIsoCode() {
        TranslationLanguages.all.forEach { language ->
            assertTrue(
                "${language.code} is not a two-letter code",
                language.code.matches(Regex("[a-z]{2}"))
            )
        }
    }

    @Test
    fun everyLanguageHasArabicAndNativeLabelsAndLocales() {
        TranslationLanguages.all.forEach { language ->
            assertTrue(language.displayNameArabic.isNotBlank())
            assertTrue(language.nativeLabel.isNotBlank())
            assertTrue(language.speechLocale.isNotBlank())
            assertTrue(language.ttsLocale.isNotBlank())
        }
    }

    @Test
    fun speechLocaleIsAWellFormedTag() {
        TranslationLanguages.all.forEach { language ->
            assertTrue(
                "${language.speechLocale} is not a BCP-47 tag",
                language.speechLocale.matches(Regex("[a-z]{2}(-[A-Za-z]{2,4})?"))
            )
        }
    }

    @Test
    fun defaultsAreArabicForTheOwnerAndKoreanForTheOtherSide() {
        assertEquals("ar", TranslationLanguages.defaultMine.code)
        assertEquals("ko", TranslationLanguages.defaultTheirs.code)
    }

    @Test
    fun lookupAndFallbackBehavePredictably() {
        assertEquals("ko", TranslationLanguages.byCode("ko")?.code)
        assertNotNull(TranslationLanguages.byCode("ru"))
        assertNull(TranslationLanguages.byCode("xx"))
        assertNull(TranslationLanguages.byCode(null))
        assertEquals(TranslationLanguages.defaultMine, TranslationLanguages.resolve("xx"))
        assertEquals(TranslationLanguages.korean, TranslationLanguages.resolve("ko"))
    }

    @Test
    fun theTwoLanguagesHeIsLearningAreOffered() {
        val codes = TranslationLanguages.all.map { it.code }.toSet()
        assertTrue(codes.contains("ko"))
        assertTrue(codes.contains("ru"))
    }
}
