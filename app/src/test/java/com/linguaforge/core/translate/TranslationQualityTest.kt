package com.linguaforge.core.translate

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TranslationQualityTest {

    @Test
    fun identicalTextIsMarkedAsUnchanged() {
        assertTrue(TranslationQuality.unchanged("محمد", "محمد"))
    }

    @Test
    fun spacingAndCaseDoNotHideAnUnchangedResult() {
        assertTrue(TranslationQuality.unchanged("Good morning", " good   morning "))
    }

    @Test
    fun aRealTranslationIsNotMarked() {
        assertFalse(TranslationQuality.unchanged("الجو حر", "The weather is hot"))
    }

    @Test
    fun emptyInputIsNeverUnchanged() {
        assertFalse(TranslationQuality.unchanged("", ""))
    }
}
