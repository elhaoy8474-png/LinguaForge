package com.linguaforge.core.packs

import com.linguaforge.core.content.ko.KoreanA0Content
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The sample pack in `packs/ko-restaurant.json` is the one the user is asked to install,
 * so it is decoded here with exactly the same Json configuration the app uses: unknown
 * keys rejected, not lenient. If the shipped pack ever drifts from the format, this fails
 * in CI instead of on his phone.
 */
class LessonPackTest {

    private val json = Json { ignoreUnknownKeys = false; isLenient = false }

    private fun sampleText(): String = checkNotNull(
        javaClass.classLoader?.getResourceAsStream("packs/ko-restaurant.json")
    ) { "the sample pack is missing from test resources" }.bufferedReader().use { it.readText() }

    private fun sample(): LessonPack = json.decodeFromString(LessonPack.serializer(), sampleText())

    @Test
    fun samplePackPassesValidationWithNoProblems() {
        assertEquals(emptyList<String>(), PackValidator.validate(sample()))
    }

    @Test
    fun samplePackCarriesOrderedLessonsAsACourse() {
        val pack = sample()
        val ordered = pack.lessons.sortedBy { it.order }
        assertEquals(listOf(1, 2, 3), ordered.map { it.order })
        assertEquals(3, ordered.size)
        assertEquals(24, pack.words.size)
        assertTrue(ordered.all { it.wordIds.size >= 8 })
        // Every word belongs to exactly one lesson, so the course has no orphans.
        val referenced = ordered.flatMap { it.wordIds }
        assertEquals(referenced.size, referenced.toSet().size)
        assertEquals(pack.words.map { it.id }.toSet(), referenced.toSet())
    }

    @Test
    fun packContentRendersThroughTheNormalScreens() {
        val content = PackContent(sample())
        assertEquals(3, content.lessons.size)
        assertEquals(1, content.units.size)
        assertEquals(24, content.words.size)
        assertEquals("ko-KR", content.speechLocaleTag)
        assertTrue(content.lessons.all { content.words.count { w -> w.lessonId == it.id } >= 8 })
        assertTrue(content.words.all { it.arabicPronunciation.isNotBlank() && it.examples.isNotEmpty() })
    }

    @Test
    fun aPackThatPointsAtAMissingWordIsRefused() {
        val broken = sample().copy(
            lessons = sample().lessons.map { if (it.order == 2) it.copy(wordIds = it.wordIds + "nope") else it }
        )
        assertTrue(PackValidator.validate(broken).any { it.contains("nope") })
    }

    @Test
    fun aPackCannotSmuggleAnUnknownField() {
        val withExtra = sampleText().replaceFirst("{", "{\"runCode\": \"evil\",")
        val failed = runCatching { json.decodeFromString(LessonPack.serializer(), withExtra) }.isFailure
        assertTrue("a pack with an unknown field must be rejected, not silently accepted", failed)
    }

    @Test
    fun aPackCannotReachOutsideItsOwnDataWithAnId() {
        val broken = sample().copy(
            words = sample().words.mapIndexed { index, word ->
                if (index == 0) word.copy(id = "../../etc/passwd") else word
            }
        )
        assertTrue(PackValidator.validate(broken).isNotEmpty())
    }

    /**
     * Installing and rendering a pack must not touch the built-in course. This is the
     * in-code half of the acceptance test: the built-in lessons are the same list, with
     * the same word ids, after a pack has been rendered.
     */
    @Test
    fun builtInLessonsAreUntouchedByAPack() {
        val before = KoreanA0Content.lessons.map { it.id to it.wordEntryIds }
        val beforeWords = KoreanA0Content.words.map { it.id }
        PackContent(sample())
        assertEquals(before, KoreanA0Content.lessons.map { it.id to it.wordEntryIds })
        assertEquals(beforeWords, KoreanA0Content.words.map { it.id })
        assertTrue(KoreanA0Content.lessons.none { it.id.startsWith("ko-rest") })
    }
}
