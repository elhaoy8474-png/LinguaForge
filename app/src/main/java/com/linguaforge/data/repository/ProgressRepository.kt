package com.linguaforge.data.repository

import com.linguaforge.core.content.LanguageCatalog
import com.linguaforge.core.learning.ReviewState
import com.linguaforge.core.learning.Sm2Scheduler
import com.linguaforge.core.learning.StreakCalculator
import com.linguaforge.core.learning.StreakState
import com.linguaforge.data.local.DailyActivityEntity
import com.linguaforge.data.local.DailyChallengeEntity
import com.linguaforge.data.local.LanguageStatsEntity
import com.linguaforge.data.local.LinguaForgeDao
import com.linguaforge.data.local.LessonProgressEntity
import com.linguaforge.data.local.WordProgressEntity
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

class ProgressRepository(private val dao: LinguaForgeDao) {
    suspend fun resetLanguageProgress(languageCode: String) {
        require(LanguageCatalog.isSupported(languageCode)) { "Unsupported language: $languageCode" }
        dao.resetLanguageProgress(languageCode)
    }

    fun observeLanguageStats(languageCode: String): Flow<LanguageStatsEntity?> =
        dao.observeLanguageStats(languageCode)

    fun observeDueWords(languageCode: String, today: LocalDate): Flow<List<WordProgressEntity>> =
        dao.observeDueWords(languageCode, today.toEpochDay())

    suspend fun allWordProgress(languageCode: String): List<WordProgressEntity> =
        dao.getAllWordProgress(languageCode)

    fun observeDailyActivity(languageCode: String, startDate: LocalDate): Flow<List<DailyActivityEntity>> =
        dao.observeDailyActivity(languageCode, startDate.toEpochDay())

    fun displayedStreak(stats: LanguageStatsEntity, today: LocalDate = LocalDate.now()): Int =
        StreakCalculator.displayedCount(
            StreakState(stats.streakCount, stats.lastActivityEpochDay?.let { LocalDate.ofEpochDay(it) }),
            today
        )

    suspend fun recordWordAnswer(
        wordId: String,
        quality: Int,
        languageCode: String,
        today: LocalDate = LocalDate.now()
    ): WordProgressEntity {
        val previous = dao.getWordProgress(wordId) ?: WordProgressEntity(wordId = wordId)
        val scheduled = Sm2Scheduler.schedule(
            ReviewState(previous.easeFactor, previous.repetitions, previous.intervalDays),
            quality
        )
        val updated = previous.copy(
            easeFactor = scheduled.state.easeFactor,
            repetitions = scheduled.state.repetitions,
            intervalDays = scheduled.state.intervalDays,
            dueAtEpochDay = today.plusDays(scheduled.dueInDays.toLong()).toEpochDay(),
            lastQuality = quality,
            timesSeen = previous.timesSeen + 1,
            timesCorrect = previous.timesCorrect + if (quality >= 3) 1 else 0
        )
        dao.upsertWordProgress(updated)
        val answerXp = when (quality) { 5 -> 5; 4 -> 4; 3 -> 3; else -> 0 }
        recordDailyActivity(languageCode, answerXp, today, activityIncrement = 1)
        return updated
    }

    suspend fun completeLesson(
        lessonId: String,
        languageCode: String,
        score: Int,
        xpEarned: Int,
        today: LocalDate = LocalDate.now()
    ) {
        require(score in 0..100)
        require(xpEarned >= 0)
        val wasAlreadyCompleted = dao.getLessonProgress(lessonId)?.isCompleted == true
        dao.upsertLessonProgress(
            LessonProgressEntity(
                lessonId = lessonId,
                isCompleted = true,
                completedAtEpochMillis = System.currentTimeMillis(),
                score = score
            )
        )
        if (!wasAlreadyCompleted) recordDailyActivity(languageCode, xpEarned, today, activityIncrement = 0)
    }

    suspend fun getDailyChallenge(today: LocalDate = LocalDate.now()): DailyChallengeEntity? =
        dao.getDailyChallenge(today.toEpochDay())

    /**
     * A daily challenge can award XP only once for a local calendar date.
     * Each correct answer is worth 10 XP, doubled by the daily challenge.
     */
    suspend fun completeDailyChallenge(
        scoreOutOfFive: Int,
        languageCode: String,
        today: LocalDate = LocalDate.now()
    ): Boolean {
        require(scoreOutOfFive in 0..5)
        val day = today.toEpochDay()
        val insertedRow = dao.insertDailyChallengeIfAbsent(
            DailyChallengeEntity(
                dateEpochDay = day,
                scoreOutOfFive = scoreOutOfFive,
                completedAtEpochMillis = System.currentTimeMillis()
            )
        )
        if (insertedRow == -1L) return false
        recordDailyActivity(languageCode, scoreOutOfFive * 20, today, activityIncrement = 0)
        return true
    }

    suspend fun recordDailyActivity(
        languageCode: String,
        xpEarned: Int,
        today: LocalDate = LocalDate.now(),
        activityIncrement: Int = 1
    ) {
        require(xpEarned >= 0)
        require(activityIncrement >= 0)
        val current = dao.getLanguageStats(languageCode) ?: LanguageStatsEntity(languageCode)
        val streak = StreakCalculator.recordActivity(
            StreakState(
                count = current.streakCount,
                lastActivityDate = current.lastActivityEpochDay?.let { LocalDate.ofEpochDay(it) }
            ),
            today
        )
        val sameDay = current.lastActivityEpochDay == today.toEpochDay()
        val nextDailyXp = (if (sameDay) current.dailyXp else 0) + xpEarned
        val nextDailyCount = (if (sameDay) current.dailyActivityCount else 0) + activityIncrement
        dao.upsertLanguageStats(
            current.copy(
                xp = current.xp + xpEarned,
                dailyXp = nextDailyXp,
                dailyActivityCount = nextDailyCount,
                streakCount = streak.count,
                lastActivityEpochDay = streak.lastActivityDate?.toEpochDay()
            )
        )
        dao.upsertDailyActivity(
            DailyActivityEntity(
                languageCode = languageCode,
                dateEpochDay = today.toEpochDay(),
                completedItems = nextDailyCount,
                xpEarned = nextDailyXp
            )
        )
    }
}
