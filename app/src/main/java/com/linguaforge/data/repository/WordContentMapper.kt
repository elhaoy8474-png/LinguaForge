package com.linguaforge.data.repository

import com.linguaforge.core.content.WordEntry
import com.linguaforge.data.local.WordContentEntity
import kotlinx.serialization.encodeToString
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
}
