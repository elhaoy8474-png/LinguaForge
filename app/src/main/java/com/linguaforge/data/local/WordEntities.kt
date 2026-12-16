package com.linguaforge.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "word_content")
data class WordContentEntity(
    @PrimaryKey val id: String,
    val languageCode: String,
    val unitId: String,
    val lessonId: String,
    val original: String,
    val ipa: String,
    val arabicPronunciation: String,
    val primaryMeaning: String,
    val additionalMeaningsJson: String,
    val partOfSpeech: String,
    val examplesJson: String,
    val culturalNote: String,
    val commonArabicSpeakerMistake: String,
    val needsReview: Boolean
)

/**
 * Intentionally has no foreign key to word_content. Replacing/upserting revised
 * content must not cascade-delete a learner's independent progress record.
 */
@Entity(tableName = "word_progress")
data class WordProgressEntity(
    @PrimaryKey val wordId: String,
    val easeFactor: Double = 2.5,
    val repetitions: Int = 0,
    val intervalDays: Int = 0,
    val dueAtEpochDay: Long? = null,
    val lastQuality: Int? = null,
    val timesSeen: Int = 0,
    val timesCorrect: Int = 0,
    val isCustomWord: Boolean = false
)

@Entity(tableName = "lesson_progress")
data class LessonProgressEntity(
    @PrimaryKey val lessonId: String,
    val isCompleted: Boolean = false,
    val completedAtEpochMillis: Long? = null,
    val score: Int = 0
)

@Entity(tableName = "language_stats")
data class LanguageStatsEntity(
    @PrimaryKey val languageCode: String,
    val xp: Int = 0,
    val dailyXp: Int = 0,
    val dailyActivityCount: Int = 0,
    val streakCount: Int = 0,
    val lastActivityEpochDay: Long? = null,
    val dailyGoal: Int = 10
)

@Entity(tableName = "daily_challenge")
data class DailyChallengeEntity(
    @PrimaryKey val dateEpochDay: Long,
    val scoreOutOfFive: Int,
    val completedAtEpochMillis: Long
)

@Entity(
    tableName = "daily_activity",
    primaryKeys = ["languageCode", "dateEpochDay"]
)
data class DailyActivityEntity(
    val languageCode: String,
    val dateEpochDay: Long,
    val completedItems: Int,
    val xpEarned: Int
)
