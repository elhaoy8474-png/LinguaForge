package com.linguaforge.core.content.frequency

import kotlinx.serialization.Serializable

/**
 * A single high-frequency word or phrase, written for an Arabic speaker.
 *
 * [script] is the entry as it is written in the target language, [romanization]
 * is the Latin reading aid the learner will meet in textbooks and on signs, and
 * [arabicPronunciation] is the closest Arabic-script rendering. The Arabic hint
 * is an approximation: Arabic has no exact equivalent for several Korean and
 * Russian sounds, so the hint is deliberately written the way an Arabic speaker
 * would say it, not as a phonetic transcription.
 */
@Serializable
data class FrequencyPhrase(
    val id: String,
    val languageCode: String,
    val categoryId: String,
    val script: String,
    val romanization: String,
    val arabicPronunciation: String,
    val arabicMeaning: String,
    val exampleScript: String = "",
    val exampleArabicMeaning: String = "",
    val exampleArabicPronunciation: String = "",
    val usageNoteArabic: String = ""
)

@Serializable
data class FrequencyCategory(
    val id: String,
    val languageCode: String,
    val titleArabic: String,
    val order: Int
)

/**
 * One language's phrase pack. Kept separate from [com.linguaforge.core.content.WordEntry]
 * because a phrasebook entry is not a lesson item: it carries an explicit
 * romanization and does not take part in SM-2 scheduling.
 */
interface FrequencyPack {
    val languageCode: String
    val displayNameArabic: String
    val categories: List<FrequencyCategory>
    val phrases: List<FrequencyPhrase>
}

object FrequencyContent {
    val packs: List<FrequencyPack> = listOf(KoreanFrequencyContent, RussianFrequencyContent)

    fun byLanguage(languageCode: String): FrequencyPack? =
        packs.firstOrNull { it.languageCode == languageCode }

    fun phrasesFor(languageCode: String, categoryId: String): List<FrequencyPhrase> =
        byLanguage(languageCode)?.phrases?.filter { it.categoryId == categoryId }.orEmpty()
}
