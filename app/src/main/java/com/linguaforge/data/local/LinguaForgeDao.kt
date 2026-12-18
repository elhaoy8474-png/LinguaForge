package com.linguaforge.data.local

import androidx.room.Dao
import com.linguaforge.data.local.DailyChallengeEntity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface LinguaForgeDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWordContent(items: List<WordContentEntity>)

    @Query("SELECT * FROM word_content WHERE languageCode = :languageCode ORDER BY unitId, lessonId, original")
    fun observeWords(languageCode: String): Flow<List<WordContentEntity>>

    @Query("SELECT * FROM word_content WHERE id = :wordId LIMIT 1")
    suspend fun getWord(wordId: String): WordContentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWordProgress(progress: WordProgressEntity)

    @Query("SELECT * FROM word_progress WHERE wordId = :wordId LIMIT 1")
    suspend fun getWordProgress(wordId: String): WordProgressEntity?

    /**
     * Every progress row for one language, for building a review session: the queue
     * needs both what is due and what has never been answered.
     */
    @Query(
        """
        SELECT p.* FROM word_progress p
        INNER JOIN word_content c ON c.id = p.wordId
        WHERE c.languageCode = :languageCode
        """
    )
    suspend fun getAllWordProgress(languageCode: String): List<WordProgressEntity>

    /**
     * Due reviews for one language only. word_progress has no language column, so the
     * language comes from the word content the progress row points at.
     */
    @Query(
        """
        SELECT p.* FROM word_progress p
        INNER JOIN word_content c ON c.id = p.wordId
        WHERE c.languageCode = :languageCode
          AND p.dueAtEpochDay IS NOT NULL
          AND p.dueAtEpochDay <= :todayEpochDay
        ORDER BY p.dueAtEpochDay
        """
    )
    fun observeDueWords(languageCode: String, todayEpochDay: Long): Flow<List<WordProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLessonProgress(progress: LessonProgressEntity)

    @Query("SELECT * FROM lesson_progress WHERE lessonId = :lessonId LIMIT 1")
    suspend fun getLessonProgress(lessonId: String): LessonProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLanguageStats(stats: LanguageStatsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyActivity(activity: DailyActivityEntity)

    @Query("SELECT * FROM daily_activity WHERE languageCode = :languageCode AND dateEpochDay >= :startEpochDay ORDER BY dateEpochDay")
    fun observeDailyActivity(languageCode: String, startEpochDay: Long): Flow<List<DailyActivityEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDailyChallengeIfAbsent(challenge: DailyChallengeEntity): Long

    @Query("SELECT * FROM daily_challenge WHERE dateEpochDay = :dateEpochDay LIMIT 1")
    suspend fun getDailyChallenge(dateEpochDay: Long): DailyChallengeEntity?

    @Query("SELECT * FROM language_stats WHERE languageCode = :languageCode LIMIT 1")
    fun observeLanguageStats(languageCode: String): Flow<LanguageStatsEntity?>

    @Query("SELECT * FROM language_stats WHERE languageCode = :languageCode LIMIT 1")
    suspend fun getLanguageStats(languageCode: String): LanguageStatsEntity?

    @Query("DELETE FROM word_progress WHERE wordId IN (SELECT id FROM word_content WHERE languageCode = :languageCode)")
    suspend fun deleteWordProgressForLanguage(languageCode: String)

    @Query("DELETE FROM lesson_progress WHERE lessonId LIKE :lessonPrefix || '%'")
    suspend fun deleteLessonProgressForPrefix(lessonPrefix: String)

    @Query("DELETE FROM language_stats WHERE languageCode = :languageCode")
    suspend fun deleteLanguageStats(languageCode: String)

    @Query("DELETE FROM daily_challenge")
    suspend fun deleteDailyChallenges()

    @Query("DELETE FROM daily_activity WHERE languageCode = :languageCode")
    suspend fun deleteDailyActivityForLanguage(languageCode: String)

    @Transaction
    suspend fun resetLanguageProgress(languageCode: String) {
        deleteWordProgressForLanguage(languageCode)
        deleteLessonProgressForPrefix("$languageCode-")
        deleteLanguageStats(languageCode)
        deleteDailyActivityForLanguage(languageCode)
        // daily_challenge is keyed by date only and is drawn from the selected language,
        // so resetting any language clears it rather than leaving a stale score behind.
        deleteDailyChallenges()
    }

    /**
     * Content writes are deliberately isolated from progress writes. This
     * transaction only touches word_content and cannot reset word_progress.
     */
    @Transaction
    suspend fun replaceLanguageContent(languageCode: String, items: List<WordContentEntity>) {
        require(items.all { it.languageCode == languageCode }) {
            "All imported content must match the requested language"
        }
        upsertWordContent(items)
    }
}
