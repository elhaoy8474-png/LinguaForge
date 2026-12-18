package com.linguaforge.core.content.frequency

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the hand-written phrase packs. The failure this test exists for is a
 * silent one: an entry that loses its Arabic hint, a phrase filed under a
 * category that does not exist, or a Korean line that accidentally holds Latin
 * text instead of Hangul. None of those break the build, and all of them would
 * reach the learner.
 */
class FrequencyContentTest {

    private val hangul = Regex("[가-힣]")
    private val cyrillic = Regex("[А-Яа-яЁё]")
    private val arabicLetters = Regex("[\\u0600-\\u06FF]")
    private val latinLetters = Regex("[A-Za-z]")

    @Test
    fun everyPackHasCategoriesAndPhrases() {
        assertTrue(FrequencyContent.packs.isNotEmpty())
        FrequencyContent.packs.forEach { pack ->
            assertTrue("${pack.languageCode} has no categories", pack.categories.isNotEmpty())
            assertTrue("${pack.languageCode} has no phrases", pack.phrases.isNotEmpty())
        }
    }

    @Test
    fun koreanAndRussianPacksAreBothPresent() {
        val codes = FrequencyContent.packs.map { it.languageCode }.toSet()
        assertTrue("Korean pack missing", codes.contains("ko"))
        assertTrue("Russian pack missing", codes.contains("ru"))
    }

    @Test
    fun everyPhraseIdIsUnique() {
        val allIds = FrequencyContent.packs.flatMap { pack -> pack.phrases.map { it.id } }
        assertEquals(allIds.size, allIds.toSet().size)
    }

    @Test
    fun everyPhraseBelongsToItsOwnPackAndCategory() {
        FrequencyContent.packs.forEach { pack ->
            val categoryIds = pack.categories.map { it.id }.toSet()
            pack.phrases.forEach { phrase ->
                assertEquals(pack.languageCode, phrase.languageCode)
                assertTrue(
                    "phrase ${phrase.id} points at unknown category ${phrase.categoryId}",
                    categoryIds.contains(phrase.categoryId)
                )
            }
        }
    }

    @Test
    fun everyCategoryCarriesAtLeastSixPhrases() {
        FrequencyContent.packs.forEach { pack ->
            pack.categories.forEach { category ->
                val count = pack.phrases.count { it.categoryId == category.id }
                assertTrue(
                    "${pack.languageCode}/${category.id} has only $count phrases",
                    count >= 6
                )
            }
        }
    }

    @Test
    fun everyPhraseCarriesScriptRomanizationArabicHintAndMeaning() {
        FrequencyContent.packs.forEach { pack ->
            pack.phrases.forEach { phrase ->
                assertTrue("${phrase.id} has no script", phrase.script.isNotBlank())
                assertTrue("${phrase.id} has no romanization", phrase.romanization.isNotBlank())
                assertTrue(
                    "${phrase.id} has no Arabic pronunciation hint",
                    phrase.arabicPronunciation.isNotBlank()
                )
                assertTrue("${phrase.id} has no Arabic meaning", phrase.arabicMeaning.isNotBlank())
            }
        }
    }

    @Test
    fun koreanScriptIsActuallyHangul() {
        KoreanFrequencyContent.phrases.forEach { phrase ->
            assertTrue(
                "${phrase.id} should contain Hangul: ${phrase.script}",
                hangul.containsMatchIn(phrase.script)
            )
        }
    }

    @Test
    fun russianScriptIsActuallyCyrillic() {
        RussianFrequencyContent.phrases.forEach { phrase ->
            assertTrue(
                "${phrase.id} should contain Cyrillic: ${phrase.script}",
                cyrillic.containsMatchIn(phrase.script)
            )
        }
    }

    @Test
    fun romanizationIsLatinAndHintIsArabic() {
        FrequencyContent.packs.forEach { pack ->
            pack.phrases.forEach { phrase ->
                assertTrue(
                    "${phrase.id} romanization is not Latin: ${phrase.romanization}",
                    latinLetters.containsMatchIn(phrase.romanization)
                )
                assertTrue(
                    "${phrase.id} hint is not Arabic: ${phrase.arabicPronunciation}",
                    arabicLetters.containsMatchIn(phrase.arabicPronunciation)
                )
            }
        }
    }

    @Test
    fun everyExampleIsCompleteWhenPresent() {
        FrequencyContent.packs.forEach { pack ->
            pack.phrases.filter { it.exampleScript.isNotBlank() }.forEach { phrase ->
                assertTrue(
                    "${phrase.id} has an example without an Arabic meaning",
                    phrase.exampleArabicMeaning.isNotBlank()
                )
                assertTrue(
                    "${phrase.id} has an example without an Arabic pronunciation hint",
                    phrase.exampleArabicPronunciation.isNotBlank()
                )
            }
        }
    }

    @Test
    fun packsAreLargeEnoughToBeUseful() {
        assertTrue(
            "Korean pack has only ${KoreanFrequencyContent.phrases.size} entries",
            KoreanFrequencyContent.phrases.size >= 100
        )
        assertTrue(
            "Russian pack has only ${RussianFrequencyContent.phrases.size} entries",
            RussianFrequencyContent.phrases.size >= 60
        )
    }

    @Test
    fun phrasesForFiltersByCategory() {
        val greetings = FrequencyContent.phrasesFor("ko", "ko-greet")
        assertTrue(greetings.isNotEmpty())
        assertTrue(greetings.all { it.categoryId == "ko-greet" })
        assertTrue(FrequencyContent.phrasesFor("xx", "ko-greet").isEmpty())
    }
}
