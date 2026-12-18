package com.linguaforge.core.content

import kotlinx.serialization.Serializable

@Serializable
enum class PartOfSpeech {
    NOUN, VERB, ADJECTIVE, ADVERB, PRONOUN, PREPOSITION, PARTICLE, PHRASE, INTERJECTION, OTHER
}

@Serializable
data class ExampleSentence(
    val original: String,
    val arabicMeaning: String,
    val arabicPronunciation: String
)

@Serializable
data class WordEntry(
    val id: String,
    val languageCode: String,
    val unitId: String,
    val lessonId: String,
    val original: String,
    val ipa: String,
    val arabicPronunciation: String,
    val primaryMeaning: String,
    val additionalMeanings: List<String> = emptyList(),
    val partOfSpeech: PartOfSpeech,
    val examples: List<ExampleSentence>,
    val culturalNote: String,
    val commonArabicSpeakerMistake: String,
    val needsReview: Boolean = false
)

@Serializable
data class AlphabetEntry(
    val id: String,
    val languageCode: String,
    val character: String,
    val sound: String,
    val exampleWord: String
)

@Serializable
data class LearningUnit(
    val id: String,
    val languageCode: String,
    val titleArabic: String,
    val descriptionArabic: String,
    val order: Int,
    val lessonIds: List<String>
)

@Serializable
data class LearningLesson(
    val id: String,
    val unitId: String,
    val titleArabic: String,
    val order: Int,
    val wordEntryIds: List<String>
) {
    init {
        // Built-in lessons are held to 8–12 items by their own content tests. A pack is
        // allowed a shorter lesson, because a pack author may ship a three-word drill.
        require(wordEntryIds.isNotEmpty()) {
            "A lesson must contain at least one learning item"
        }
    }
}

enum class ExerciseType {
    LISTENING,
    MULTIPLE_CHOICE,
    WORD_ORDER,
    MATCHING,
    WRITING,
    PRONUNCIATION
}

@Serializable
data class ConversationReply(
    val original: String,
    val arabicTranslation: String,
    val arabicPronunciation: String,
    val coachCommentArabic: String
)

@Serializable
data class ConversationStep(
    val systemPhrase: String,
    val arabicTranslation: String,
    val arabicPronunciation: String,
    val replies: List<ConversationReply>
) {
    init {
        require(replies.size in 3..4) {
            "Each conversation step must provide 3–4 learner replies"
        }
    }
}

@Serializable
data class ConversationScenario(
    val id: String,
    val languageCode: String,
    val titleArabic: String,
    val setting: String,
    val steps: List<ConversationStep>
) {
    init {
        require(steps.size in 3..5) {
            "A conversation must contain 3–5 steps"
        }
    }
}
