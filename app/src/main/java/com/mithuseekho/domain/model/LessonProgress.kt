package com.mithuseekho.domain.model

/**
 * Tracks overall progress through a lesson.
 *
 * @param lessonId The lesson being tracked
 * @param currentPhase Which phase the child is currently in
 * @param isCompleted Whether the lesson has been fully completed
 * @param currentBatchIndex Which batch they're on in Learn phase (0-based)
 * @param practiceRoundsCompleted Number of practice rounds done
 * @param gamesCompleted Which game types have been completed
 * @param currentDifficulty Auto-adjusting difficulty level
 * @param consecutiveCorrect Running count for difficulty adjustment
 * @param consecutiveIncorrect Running count for difficulty demotion
 */
data class LessonProgress(
    val lessonId: String,
    val currentPhase: LessonPhase = LessonPhase.LEARN,
    val isCompleted: Boolean = false,
    val currentBatchIndex: Int = 0,
    val practiceRoundsCompleted: Int = 0,
    val gamesCompleted: List<GameType> = emptyList(),
    val currentDifficulty: DifficultyTier = DifficultyTier.EASY,
    val consecutiveCorrect: Int = 0,
    val consecutiveIncorrect: Int = 0
) {
    /**
     * Records a correct answer for difficulty adjustment.
     * Promotes difficulty after 3 consecutive correct.
     */
    fun recordCorrectForDifficulty(): LessonProgress {
        val newConsecutive = consecutiveCorrect + 1
        return if (newConsecutive >= 3) {
            copy(
                currentDifficulty = currentDifficulty.promote(),
                consecutiveCorrect = 0,
                consecutiveIncorrect = 0
            )
        } else {
            copy(
                consecutiveCorrect = newConsecutive,
                consecutiveIncorrect = 0
            )
        }
    }

    /**
     * Records an incorrect answer for difficulty adjustment.
     * Demotes difficulty after 2 consecutive incorrect.
     */
    fun recordIncorrectForDifficulty(): LessonProgress {
        val newConsecutive = consecutiveIncorrect + 1
        return if (newConsecutive >= 2) {
            copy(
                currentDifficulty = currentDifficulty.demote(),
                consecutiveCorrect = 0,
                consecutiveIncorrect = 0
            )
        } else {
            copy(
                consecutiveIncorrect = newConsecutive,
                consecutiveCorrect = 0
            )
        }
    }
}
