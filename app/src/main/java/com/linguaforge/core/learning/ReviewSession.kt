package com.linguaforge.core.learning

/**
 * A real review session: the learner is prompted, has to produce or recall the answer,
 * and grades the result. Every grade is an SM-2 quality, so the schedule moves.
 */
enum class ReviewDirection {
    /** Shown the foreign word, must recall the Arabic meaning. */
    FOREIGN_TO_ARABIC,

    /** Shown the Arabic meaning, must produce the foreign word. */
    ARABIC_TO_FOREIGN
}

enum class ReviewGrade(val quality: Int, val labelArabic: String) {
    AGAIN(1, "لم أتذكر"),
    HARD(3, "صعب"),
    GOOD(4, "جيد"),
    EASY(5, "سهل")
}

enum class AutoAnswerVerdict { CORRECT, NEAR, WRONG }

data class ReviewCandidate(
    val wordId: String,
    val original: String,
    val primaryMeaning: String,
    val arabicPronunciation: String,
    val ipa: String,
    val repetitions: Int,
    val intervalDays: Int,
    val easeFactor: Double,
    val dueEpochDay: Long?,
    val order: Int
)

data class ReviewCard(
    val wordId: String,
    val direction: ReviewDirection,
    val original: String,
    val primaryMeaning: String,
    val arabicPronunciation: String,
    val ipa: String,
    val priorEase: Double,
    val priorRepetitions: Int,
    val priorIntervalDays: Int
) {
    val prompt: String
        get() = when (direction) {
            ReviewDirection.FOREIGN_TO_ARABIC -> original
            ReviewDirection.ARABIC_TO_FOREIGN -> primaryMeaning
        }

    val answer: String
        get() = when (direction) {
            ReviewDirection.FOREIGN_TO_ARABIC -> primaryMeaning
            ReviewDirection.ARABIC_TO_FOREIGN -> original
        }
}

data class GradedCard(
    val wordId: String,
    val grade: ReviewGrade,
    val quality: Int,
    val nextIntervalDays: Int
)

data class ReviewSession(
    val cards: List<ReviewCard>,
    val index: Int = 0,
    val revealed: Boolean = false,
    val typedAnswer: String = "",
    val autoVerdict: AutoAnswerVerdict? = null,
    val graded: List<GradedCard> = emptyList()
) {
    init {
        require(cards.isNotEmpty()) { "A review session needs at least one card" }
        require(index in 0..cards.size) { "Review index is out of range" }
    }

    val current: ReviewCard? get() = cards.getOrNull(index)
    val finished: Boolean get() = index >= cards.size
    val total: Int get() = cards.size
    val position: Int get() = (index + 1).coerceAtMost(cards.size)

    val needsTypedAnswer: Boolean
        get() = current?.direction == ReviewDirection.ARABIC_TO_FOREIGN

    val rememberedCount: Int get() = graded.count { it.quality >= 3 }
}

object ReviewSessionEngine {
    fun start(cards: List<ReviewCard>): ReviewSession = ReviewSession(cards)

    fun reveal(session: ReviewSession): ReviewSession =
        if (session.finished) session else session.copy(revealed = true)

    fun typeAnswer(session: ReviewSession, text: String): ReviewSession =
        if (session.finished) session else session.copy(typedAnswer = text, autoVerdict = null)

    /** Checks a typed production answer and reveals the correct spelling. */
    fun checkTypedAnswer(session: ReviewSession): ReviewSession {
        val card = session.current ?: return session
        if (card.direction != ReviewDirection.ARABIC_TO_FOREIGN) return session
        val typed = session.typedAnswer
        val verdict = when {
            PronunciationCoach.normalize(typed) == PronunciationCoach.normalize(card.original) ->
                AutoAnswerVerdict.CORRECT

            PronunciationCoach.score(card.original, typed) >= 70 -> AutoAnswerVerdict.NEAR
            else -> AutoAnswerVerdict.WRONG
        }
        return session.copy(revealed = true, autoVerdict = verdict)
    }

    fun suggestedGrade(verdict: AutoAnswerVerdict?): ReviewGrade = when (verdict) {
        AutoAnswerVerdict.CORRECT -> ReviewGrade.GOOD
        AutoAnswerVerdict.NEAR -> ReviewGrade.HARD
        AutoAnswerVerdict.WRONG -> ReviewGrade.AGAIN
        null -> ReviewGrade.GOOD
    }

    /**
     * Records the grade, moves the SM-2 state forward and advances to the next card.
     * The returned pair is the new session and the interval the card was given.
     */
    fun grade(session: ReviewSession, grade: ReviewGrade): Pair<ReviewSession, GradedCard?> {
        val card = session.current ?: return session to null
        val scheduled = Sm2Scheduler.schedule(
            ReviewState(card.priorEase, card.priorRepetitions, card.priorIntervalDays),
            grade.quality
        )
        val gradedCard = GradedCard(
            wordId = card.wordId,
            grade = grade,
            quality = grade.quality,
            nextIntervalDays = scheduled.dueInDays
        )
        val next = session.copy(
            index = session.index + 1,
            revealed = false,
            typedAnswer = "",
            autoVerdict = null,
            graded = session.graded + gradedCard
        )
        return next to gradedCard
    }

    /** What each grade would do to the schedule, for the button labels. */
    fun previewIntervals(card: ReviewCard): Map<ReviewGrade, Int> =
        ReviewGrade.entries.associateWith { grade ->
            Sm2Scheduler.schedule(
                ReviewState(card.priorEase, card.priorRepetitions, card.priorIntervalDays),
                grade.quality
            ).dueInDays
        }
}

object ReviewQueueBuilder {
    /**
     * Due cards first, oldest due date first, then new words to fill the session.
     * A word that has been reviewed at least once is asked in production
     * (Arabic meaning -> foreign word); a word never reviewed is asked in
     * recognition first, because producing it would be guesswork.
     */
    fun build(
        candidates: List<ReviewCandidate>,
        todayEpochDay: Long,
        limit: Int = 20
    ): List<ReviewCard> {
        require(limit > 0) { "A review session needs a positive size" }
        val unique = candidates.distinctBy { it.wordId }
        val due = unique
            .filter { it.dueEpochDay != null && it.dueEpochDay <= todayEpochDay }
            .sortedWith(compareBy({ it.dueEpochDay }, { it.order }))
        val fresh = unique
            .filter { it.dueEpochDay == null }
            .sortedBy { it.order }

        val selected = (due.take(limit) + fresh.take((limit - due.size).coerceAtLeast(0)))
            .take(limit)

        return selected.map { candidate ->
            ReviewCard(
                wordId = candidate.wordId,
                direction = if (candidate.repetitions >= 1) {
                    ReviewDirection.ARABIC_TO_FOREIGN
                } else {
                    ReviewDirection.FOREIGN_TO_ARABIC
                },
                original = candidate.original,
                primaryMeaning = candidate.primaryMeaning,
                arabicPronunciation = candidate.arabicPronunciation,
                ipa = candidate.ipa,
                priorEase = candidate.easeFactor,
                priorRepetitions = candidate.repetitions,
                priorIntervalDays = candidate.intervalDays
            )
        }
    }
}
