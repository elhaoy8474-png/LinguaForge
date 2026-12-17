package com.linguaforge.core.learning

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.linguaforge.data.local.DailyActivityEntity
import com.linguaforge.data.local.DailyChallengeEntity
import com.linguaforge.data.local.LanguageStatsEntity
import com.linguaforge.data.local.WordProgressEntity
import com.linguaforge.data.repository.ProgressRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * Everything here is asked for one language at a time, so the same view model
 * serves whichever track the learner has selected.
 */
class LearningViewModel(
    private val repository: ProgressRepository
) : ViewModel() {
    fun languageStats(languageCode: String): Flow<LanguageStatsEntity?> =
        repository.observeLanguageStats(languageCode)

    fun weeklyActivity(languageCode: String): Flow<List<DailyActivityEntity>> =
        repository.observeDailyActivity(languageCode, LocalDate.now().minusDays(6))

    fun monthlyActivity(languageCode: String): Flow<List<DailyActivityEntity>> =
        repository.observeDailyActivity(languageCode, LocalDate.now().minusDays(29))

    fun dueWords(languageCode: String): Flow<List<WordProgressEntity>> =
        repository.observeDueWords(languageCode, LocalDate.now())

    fun displayedStreak(stats: LanguageStatsEntity): Int = repository.displayedStreak(stats)

    fun recordAnswer(wordId: String, languageCode: String, quality: Int) {
        viewModelScope.launch { repository.recordWordAnswer(wordId, quality, languageCode) }
    }

    fun completeLesson(lessonId: String, languageCode: String, score: Int) {
        viewModelScope.launch {
            repository.completeLesson(
                lessonId = lessonId,
                languageCode = languageCode,
                score = score,
                xpEarned = 20
            )
        }
    }

    suspend fun getTodayChallenge(): DailyChallengeEntity? =
        repository.getDailyChallenge()

    fun completeDailyChallenge(score: Int, languageCode: String, onSaved: (Boolean) -> Unit) {
        viewModelScope.launch {
            onSaved(repository.completeDailyChallenge(score, languageCode))
        }
    }

    fun resetLanguageProgress(languageCode: String) {
        viewModelScope.launch { repository.resetLanguageProgress(languageCode) }
    }
}

class LearningViewModelFactory(
    private val repository: ProgressRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (!modelClass.isAssignableFrom(LearningViewModel::class.java)) {
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
        return LearningViewModel(repository) as T
    }
}
