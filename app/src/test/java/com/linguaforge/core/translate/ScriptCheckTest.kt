package com.linguaforge.core.translate

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The recogniser is allowed to return the wrong language; translating that produces a
 * confident wrong turn. These tests pin the check that stops it.
 */
class ScriptCheckTest {

    @Test
    fun arabicSpeechIsAcceptedForArabic() {
        assertTrue(ScriptCheck.looksLike("أنا عايز أروح المطار", "ar"))
    }

    @Test
    fun englishIsRefusedWhenTheSpeakerShouldBeSpeakingArabic() {
        assertFalse(ScriptCheck.looksLike("I want to go to the airport", "ar"))
    }

    @Test
    fun koreanNeedsHangulNotLatin() {
        assertTrue(ScriptCheck.looksLike("공항에 가고 싶어요", "ko"))
        assertFalse(ScriptCheck.looksLike("gonghange gago sipeoyo", "ko"))
    }

    @Test
    fun russianNeedsCyrillicNotLatin() {
        assertTrue(ScriptCheck.looksLike("Я хочу в аэропорт", "ru"))
        assertFalse(ScriptCheck.looksLike("ya hochu v aeroport", "ru"))
    }

    @Test
    fun emptyTextIsNeverAccepted() {
        assertFalse(ScriptCheck.looksLike("", "ar"))
        assertFalse(ScriptCheck.looksLike("   ", "ko"))
    }
}
