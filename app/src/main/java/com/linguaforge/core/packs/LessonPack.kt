package com.linguaforge.core.packs

import com.linguaforge.core.content.AlphabetEntry
import com.linguaforge.core.content.ExampleSentence
import com.linguaforge.core.content.LanguageContent
import com.linguaforge.core.content.LearningLesson
import com.linguaforge.core.content.LearningUnit
import com.linguaforge.core.content.PartOfSpeech
import com.linguaforge.core.content.WordEntry
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * An installable lesson pack: data only, never code.
 *
 * A pack is a course. It carries ordered lessons, and each lesson references the
 * words it teaches by id, so a pack can add a whole unit without touching the app.
 * Every field is a fixed type in this file; anything the format does not name is
 * rejected rather than ignored, which is what keeps a pack from doing more than
 * adding content.
 */
@Serializable
data class PackExample(
    val original: String,
    val arabicMeaning: String,
    val arabicPronunciation: String = ""
)

@Serializable
data class PackWord(
    val id: String,
    val original: String,
    val romanization: String = "",
    val arabicPronunciation: String,
    val meaning: String,
    val partOfSpeech: String = "OTHER",
    val examples: List<PackExample> = emptyList(),
    val note: String = "",
    val commonMistake: String = ""
)

@Serializable
data class PackLesson(
    val id: String,
    val title: String,
    val description: String = "",
    val order: Int = 1,
    val wordIds: List<String>
)

@Serializable
data class PackAlphabetCard(
    val id: String,
    val character: String,
    val soundArabic: String,
    val exampleWord: String = ""
)

@Serializable
data class PackPhrase(
    val category: String = "عام",
    val script: String,
    val romanization: String = "",
    val arabicPronunciation: String,
    val meaning: String
)

@Serializable
data class LessonPack(
    val manifestVersion: Int = 1,
    val id: String,
    val name: String,
    val language: String,
    val version: String = "1.0.0",
    val author: String = "",
    val description: String = "",
    val words: List<PackWord> = emptyList(),
    val lessons: List<PackLesson> = emptyList(),
    val alphabet: List<PackAlphabetCard> = emptyList(),
    val phrases: List<PackPhrase> = emptyList()
)

/** One entry in a repository document: where a pack lives, nothing more. */
@Serializable
data class PackReference(
    val id: String,
    val name: String = "",
    val url: String,
    val version: String = "",
    val language: String = ""
)

@Serializable
data class PackRepositoryDocument(
    val manifestVersion: Int = 1,
    val name: String = "",
    val packs: List<PackReference> = emptyList()
)

object PackValidator {
    private val idPattern = Regex("^[a-zA-Z0-9._-]{1,64}$")

    /** Returns every reason the pack must be refused; empty means it is installable. */
    fun validate(pack: LessonPack): List<String> {
        val problems = mutableListOf<String>()
        if (pack.manifestVersion != 1) problems += "إصدار الصيغة غير مدعوم (${pack.manifestVersion})."
        if (!idPattern.matches(pack.id)) problems += "معرّف الحزمة غير صالح."
        if (pack.name.isBlank()) problems += "الحزمة بلا اسم."
        if (pack.language.isBlank()) problems += "الحزمة بلا لغة."
        if (pack.words.isEmpty()) problems += "الحزمة بلا كلمات."
        if (pack.lessons.isEmpty()) problems += "الحزمة بلا دروس."

        val wordIds = pack.words.map { it.id }
        if (wordIds.size != wordIds.toSet().size) problems += "معرّفات الكلمات مكرّرة."
        val lessonIds = pack.lessons.map { it.id }
        if (lessonIds.size != lessonIds.toSet().size) problems += "معرّفات الدروس مكرّرة."

        pack.lessons.forEach { lesson ->
            if (lesson.title.isBlank()) problems += "درس بلا عنوان (${lesson.id})."
            if (lesson.wordIds.isEmpty()) problems += "درس بلا كلمات (${lesson.id})."
            lesson.wordIds.filterNot { it in wordIds }.forEach { missing ->
                problems += "الدرس ${lesson.id} يشير إلى كلمة غير موجودة: $missing"
            }
        }
        pack.words.forEach { word ->
            if (word.original.isBlank() || word.meaning.isBlank() || word.arabicPronunciation.isBlank()) {
                problems += "كلمة ناقصة الحقول: ${word.id}"
            }
        }
        // A pack may not smuggle a path or a URL into an id.
        pack.words.forEach { word ->
            if (word.id.contains("..") || word.id.contains("/") || word.id.contains(":")) {
                problems += "معرّف كلمة غير صالح: ${word.id}"
            }
        }
        return problems
    }
}

/**
 * A pack rendered as ordinary app content, so the lesson, word and path screens work
 * on it unchanged. Nothing here can reach outside the pack's own data.
 */
class PackContent(val pack: LessonPack) : LanguageContent {
    override val languageCode: String = pack.language
    override val displayNameArabic: String = pack.name
    override val flagEmoji: String = ""
    override val level: String = "حزمة"
    override val speechLocaleTag: String = when (pack.language) {
        "ko" -> "ko-KR"
        "ru" -> "ru-RU"
        else -> pack.language
    }

    override val alphabet: List<AlphabetEntry> = pack.alphabet.map {
        AlphabetEntry(it.id, pack.language, it.character, it.soundArabic, it.exampleWord)
    }

    override val units: List<LearningUnit> = listOf(
        LearningUnit(
            id = "pack-${pack.id}",
            languageCode = pack.language,
            titleArabic = pack.name,
            descriptionArabic = pack.description,
            order = 1,
            lessonIds = pack.lessons.map { it.id }
        )
    )

    override val lessons: List<LearningLesson> = pack.lessons.map { lesson ->
        LearningLesson(
            id = lesson.id,
            unitId = "pack-${pack.id}",
            titleArabic = lesson.title,
            order = lesson.order,
            wordEntryIds = lesson.wordIds
        )
    }

    override val words: List<WordEntry> = pack.words.map { word ->
        WordEntry(
            id = word.id,
            languageCode = pack.language,
            unitId = "pack-${pack.id}",
            lessonId = pack.lessons.firstOrNull { word.id in it.wordIds }?.id ?: "",
            original = word.original,
            ipa = word.romanization,
            arabicPronunciation = word.arabicPronunciation,
            primaryMeaning = word.meaning,
            additionalMeanings = emptyList(),
            partOfSpeech = runCatching { PartOfSpeech.valueOf(word.partOfSpeech) }.getOrDefault(PartOfSpeech.OTHER),
            examples = word.examples.map { ExampleSentence(it.original, it.arabicMeaning, it.arabicPronunciation) },
            culturalNote = word.note,
            commonArabicSpeakerMistake = word.commonMistake,
            needsReview = false
        )
    }

    override val conversations = emptyList<com.linguaforge.core.content.ConversationScenario>()
}
