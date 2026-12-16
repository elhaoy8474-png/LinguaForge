package com.linguaforge.data.repository

import com.linguaforge.core.content.WordEntry
import com.linguaforge.data.local.WordContentEntity
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import com.linguaforge.core.content.PartOfSpeech
import kotlinx.serialization.json.Json

object WordContentMapper {
    private val json = Json { encodeDefaults = true }

    fun toEntity(word: WordEntry): WordContentEntity = WordContentEntity(
        id = word.id,
        languageCode = word.languageCode,
        unitId = word.unitId,
        lessonId = word.lessonId,
        original = word.original,
        ipa = word.ipa,
        arabicPronunciation = word.arabicPronunciation,
        primaryMeaning = word.primaryMeaning,
        additionalMeaningsJson = json.encodeToString(word.additionalMeanings),
        partOfSpeech = word.partOfSpeech.name,
        examplesJson = json.encodeToString(word.examples),
        culturalNote = word.culturalNote,
        commonArabicSpeakerMistake = word.commonArabicSpeakerMistake,
        needsReview = word.needsReview
    )
    fun fromEntity(entity: WordContentEntity): WordEntry = WordEntry(
        id = entity.id,
        languageCode = entity.languageCode,
        unitId = entity.unitId,
        lessonId = entity.lessonId,
        original = entity.original,
        ipa = entity.ipa,
        arabicPronunciation = entity.arabicPronunciation,
        primaryMeaning = entity.primaryMeaning,
        additionalMeanings = runCatching {
            json.decodeFromString<List<String>>(entity.additionalMeaningsJson)
        }.getOrDefault(emptyList()),
        partOfSpeech = runCatching { PartOfSpeech.valueOf(entity.partOfSpeech) }.getOrDefault(PartOfSpeech.OTHER),
        examples = runCatching {
            json.decodeFromString<List<com.linguaforge.core.content.ExampleSentence>>(entity.examplesJson)
        }.getOrDefault(emptyList()),
        culturalNote = entity.culturalNote,
        commonArabicSpeakerMistake = entity.commonArabicSpeakerMistake,
        needsReview = entity.needsReview
    )
}
