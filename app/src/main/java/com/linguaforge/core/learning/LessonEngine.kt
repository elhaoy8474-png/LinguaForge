package com.linguaforge.core.learning

import com.linguaforge.core.content.ExerciseType

const val MAX_LESSON_ATTEMPTS = 3

data class LessonItemProgress(
    val itemId: String,
    val attempts: Int = 0,
    val completed: Boolean = false,
    val queuedForReview: Boolean = false,
    val sm2Quality: Int? = null
)

sealed interface LessonAnswerResult {
    data class Retry(val attemptsRemaining: Int) : LessonAnswerResult
    data class Completed(val quality: Int) : LessonAnswerResult
    data object MovedToReviewAndEnded : LessonAnswerResult
}

data class LessonSession(
    val itemIds: List<String>,
    val currentIndex: Int = 0,
    val currentAttempts: Int = 0,
    val completedQualities: Map<String, Int> = emptyMap(),
    val reviewQueue: List<String> = emptyList(),
    val isEnded: Boolean = false
) {
    init {
        require(itemIds.isNotEmpty()) { "A lesson must contain at least one item" }
        require(itemIds.distinct().size == itemIds.size) { "Lesson item IDs must be unique" }
        require(currentIndex in 0..itemIds.size)
    }

    val currentItemId: String?
        get() = if (!isEnded && currentIndex < itemIds.size) itemIds[currentIndex] else null
}

object LessonEngine {
    val supportedExerciseTypes = ExerciseType.entries.toSet()

    fun submitAnswer(session: LessonSession, isCorrect: Boolean): Pair<LessonSession, LessonAnswerResult> {
        require(!session.isEnded) { "Cannot answer an ended lesson" }
        require(session.currentItemId != null) { "There is no current lesson item" }

        val attempts = session.currentAttempts + 1
        if (isCorrect) {
            val quality = if (attempts == 1) 5 else 3
            val nextIndex = session.currentIndex + 1
            val ended = nextIndex >= session.itemIds.size
            val next = session.copy(
                currentIndex = nextIndex,
                currentAttempts = 0,
                completedQualities = session.completedQualities + (session.itemIds[session.currentIndex] to quality),
                isEnded = ended
            )
            return next to LessonAnswerResult.Completed(quality)
        }

        if (attempts >= MAX_LESSON_ATTEMPTS) {
            val failedId = session.itemIds[session.currentIndex]
            val ended = session.copy(
                currentAttempts = attempts,
                reviewQueue = session.reviewQueue + failedId,
                isEnded = true
            )
            return ended to LessonAnswerResult.MovedToReviewAndEnded
        }

        return session.copy(currentAttempts = attempts) to
            LessonAnswerResult.Retry(MAX_LESSON_ATTEMPTS - attempts)
    }

    fun markUnanswered(session: LessonSession): LessonSession {
        require(!session.isEnded) { "Cannot skip an ended lesson" }
        val itemId = requireNotNull(session.currentItemId)
        val nextIndex = session.currentIndex + 1
        return session.copy(
            currentIndex = nextIndex,
            currentAttempts = 0,
            completedQualities = session.completedQualities + (itemId to 1),
            isEnded = nextIndex >= session.itemIds.size
        )
    }
}
