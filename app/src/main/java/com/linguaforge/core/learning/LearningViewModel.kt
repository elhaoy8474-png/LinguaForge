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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LearningViewModel(
    private val repository: ProgressRepository
) : ViewModel() {
    val russianStats: StateFlow<LanguageStatsEntity?> =
        repository.observeLanguageStats("ru").stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            null
        )

    val weeklyActivity: StateFlow<List<DailyActivityEntity>> =
        repository.observeDailyActivity("ru", LocalDate.now().minusDays(6)).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    val monthlyActivity: StateFlow<List<DailyActivityEntity>> =
        repository.observeDailyActivity("ru", LocalDate.now().minusDays(29)).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    val dueRussianWords: StateFlow<List<WordProgressEntity>> =
        repository.observeDueWords(LocalDate.now()).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    fun displayedStreak(stats: LanguageStatsEntity): Int = repository.displayedStreak(stats)

    fun recordAnswer(wordId: String, quality: Int) {
        viewModelScope.launch { repository.recordWordAnswer(wordId, quality) }
    }

    fun completeLesson(lessonId: String, score: Int) {
        viewModelScope.launch {
            repository.completeLesson(
                lessonId = lessonId,
                languageCode = "ru",
                score = score,
                xpEarned = 20
            )
        }
    }

    suspend fun getTodayChallenge(): DailyChallengeEntity? =
        repository.getDailyChallenge()

    fun completeDailyChallenge(score: Int, onSaved: (Boolean) -> Unit) {
        viewModelScope.launch {
            onSaved(repository.completeDailyChallenge(score))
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
