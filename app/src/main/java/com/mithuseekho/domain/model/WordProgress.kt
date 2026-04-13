package com.mithuseekho.domain.model

/**
 * Tracks a child's progress on a specific word.
 *
 * @param wordId The word being tracked
 * @param lessonId The lesson this word belongs to
 * @param mastery Current mastery bucket
 * @param consecutiveCorrect Number of correct answers in a row (resets on incorrect)
 * @param totalAttempts Total number of times this word has been attempted
 * @param totalCorrect Total number of correct answers
 */
data class WordProgress(
    val wordId: String,
    val lessonId: String,
    val mastery: WordMastery = WordMastery.NEW,
    val consecutiveCorrect: Int = 0,
    val totalAttempts: Int = 0,
    val totalCorrect: Int = 0
) {
    /**
     * Records a correct answer and returns updated progress.
     * Promotes to KNOWN after 3 consecutive correct.
     */
    fun recordCorrect(): WordProgress {
        val newConsecutive = consecutiveCorrect + 1
        val newMastery = when {
            newConsecutive >= 3 -> WordMastery.KNOWN
            mastery == WordMastery.NEW -> WordMastery.LEARNING
            else -> mastery
        }
        return copy(
            mastery = newMastery,
            consecutiveCorrect = newConsecutive,
            totalAttempts = totalAttempts + 1,
            totalCorrect = totalCorrect + 1
        )
    }

    /**
     * Records an incorrect answer and returns updated progress.
     * Resets consecutive counter, demotes KNOWN -> LEARNING.
     */
    fun recordIncorrect(): WordProgress {
        val newMastery = when (mastery) {
            WordMastery.NEW -> WordMastery.LEARNING
            WordMastery.KNOWN -> WordMastery.LEARNING
            WordMastery.LEARNING -> WordMastery.LEARNING
        }
        return copy(
            mastery = newMastery,
            consecutiveCorrect = 0,
            totalAttempts = totalAttempts + 1
        )
    }
}
