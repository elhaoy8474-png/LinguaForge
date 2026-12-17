package com.linguaforge.core.content

/**
 * One selectable learning track. Everything the UI needs to describe and run a
 * language comes from here, so adding a language is a new file plus one entry
 * in [LanguageCatalog] — no changes in the screens, the ViewModel or the DAO.
 *
 * Only [words] is persisted in Room. Units, lessons, alphabet cards and
 * conversations stay in Kotlin, which is why a new language needs no database
 * migration.
 */
interface LanguageContent {
    val languageCode: String
    val displayNameArabic: String
    val flagEmoji: String
    val level: String

    /** BCP-47 tag used for text to speech and speech recognition, e.g. "ko-KR". */
    val speechLocaleTag: String

    val units: List<LearningUnit>
    val lessons: List<LearningLesson>
    val words: List<WordEntry>
    val alphabet: List<AlphabetEntry>
    val conversations: List<ConversationScenario>

    fun lessonById(lessonId: String): LearningLesson? = lessons.firstOrNull { it.id == lessonId }

    fun wordById(wordId: String): WordEntry? = words.firstOrNull { it.id == wordId }

    fun lessonsOf(unitId: String): List<LearningLesson> = lessons.filter { it.unitId == unitId }

    /** Distractor pool for the multiple-choice exercises, never including [exclude]. */
    fun distractors(exclude: WordEntry, count: Int): List<WordEntry> =
        words.filter { it.id != exclude.id }.shuffled().take(count)
}
