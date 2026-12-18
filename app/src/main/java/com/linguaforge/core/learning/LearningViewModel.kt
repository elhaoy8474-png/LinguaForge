package com.linguaforge.core.learning

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.linguaforge.core.content.LanguageCatalog
import com.linguaforge.data.local.DailyActivityEntity
import com.linguaforge.data.local.DailyChallengeEntity
import com.linguaforge.data.local.LanguageStatsEntity
import com.linguaforge.data.local.WordProgressEntity
import com.linguaforge.data.repository.ContentRepository
import com.linguaforge.data.repository.ProgressRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReviewCounts(val due: Int = 0, val fresh: Int = 0) {
    val total: Int get() = due + fresh
}

/**
 * Everything here is asked for one language at a time, so the same view model
 * serves whichever track the learner has selected.
 */
class LearningViewModel(
    private val repository: ProgressRepository,
    private val contentRepository: ContentRepository
) : ViewModel() {
    fun languageStats(languageCode: String): Flow<LanguageStatsEntity?> =
        repository.observeLanguageStats(languageCode)

    fun weeklyActivity(languageCode: String): Flow<List<DailyActivityEntity>> =
        repository.observeDailyActivity(languageCode, LocalDate.now().minusDays(6))

    fun monthlyActivity(languageCode: String): Flow<List<DailyActivityEntity>> =
        repository.observeDailyActivity(languageCode, LocalDate.now().minusDays(29))

    fun dueWords(languageCode: String): Flow<List<WordProgressEntity>> =
        repository.observeDueWords(languageCode, LocalDate.now())

    private val _reviewSession = MutableStateFlow<ReviewSession?>(null)
    val reviewSession: StateFlow<ReviewSession?> = _reviewSession.asStateFlow()

    private val _reviewCounts = MutableStateFlow(ReviewCounts())
    val reviewCounts: StateFlow<ReviewCounts> = _reviewCounts.asStateFlow()

    /** The track the open session was built from, so every grade lands on the right language. */
    private var reviewLanguage: String = LanguageCatalog.default.languageCode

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
        viewModelScope.launch {
            repository.resetLanguageProgress(languageCode)
            refreshReviewCounts(languageCode)
        }
    }

    fun refreshReviewCounts(languageCode: String) {
        viewModelScope.launch {
            val today = LocalDate.now().toEpochDay()
            val progress = repository.allWordProgress(languageCode)
            _reviewCounts.value = ReviewCounts(
                due = progress.count { it.dueAtEpochDay != null && it.dueAtEpochDay <= today },
                fresh = progress.count { it.dueAtEpochDay == null }
            )
        }
    }

    /**
     * Builds the session from what is actually due, then fills it with words the learner
     * has never answered. Without that fallback the review screen would stay empty for
     * a learner who has not finished a lesson yet.
     */
    fun startReviewSession(languageCode: String, limit: Int = SESSION_SIZE) {
        viewModelScope.launch {
            reviewLanguage = languageCode
            val cards = ReviewQueueBuilder.build(
                candidates = loadCandidates(languageCode),
                todayEpochDay = LocalDate.now().toEpochDay(),
                limit = limit
            )
            _reviewSession.value = if (cards.isEmpty()) null else ReviewSessionEngine.start(cards)
        }
    }

    fun revealCard() {
        _reviewSession.update { current -> current?.let(ReviewSessionEngine::reveal) }
    }

    fun updateTypedAnswer(text: String) {
        _reviewSession.update { current ->
            current?.let { ReviewSessionEngine.typeAnswer(it, text) }
        }
    }

    fun checkTypedAnswer() {
        _reviewSession.update { current ->
            current?.let(ReviewSessionEngine::checkTypedAnswer)
        }
    }

    fun gradeCurrentCard(grade: ReviewGrade) {
        val current = _reviewSession.value ?: return
        val (next, graded) = ReviewSessionEngine.grade(current, grade)
        _reviewSession.value = next
        if (graded != null) {
            recordAnswer(graded.wordId, reviewLanguage, graded.quality)
            refreshReviewCounts(reviewLanguage)
        }
    }

    fun endReviewSession() {
        _reviewSession.value = null
    }

    private suspend fun loadCandidates(languageCode: String): List<ReviewCandidate> {
        val words = contentRepository.observeWords(languageCode).first()
        val progress = repository.allWordProgress(languageCode).associateBy { it.wordId }
        return words.mapIndexed { index, word ->
            val row = progress[word.id]
            ReviewCandidate(
                wordId = word.id,
                original = word.original,
                primaryMeaning = word.primaryMeaning,
                arabicPronunciation = word.arabicPronunciation,
                ipa = word.ipa,
                repetitions = row?.repetitions ?: 0,
                intervalDays = row?.intervalDays ?: 0,
                easeFactor = row?.easeFactor ?: Sm2Scheduler.EASE_START,
                dueEpochDay = row?.dueAtEpochDay,
                order = index
            )
        }
    }

    companion object {
        const val SESSION_SIZE = 20
    }
}

class LearningViewModelFactory(
    private val repository: ProgressRepository,
    private val contentRepository: ContentRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (!modelClass.isAssignableFrom(LearningViewModel::class.java)) {
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
        return LearningViewModel(repository, contentRepository) as T
    }
}
