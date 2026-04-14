package com.mithuseekho.domain.usecase

import com.mithuseekho.domain.model.LessonProgress
import com.mithuseekho.domain.model.WordProgress
import com.mithuseekho.domain.repository.ProgressRepository
import javax.inject.Inject

/**
 * Records the outcome of a single practice-phase word attempt.
 *
 * Coordinates two pieces of state:
 * 1. **Word-level mastery** — updates the [WordProgress] bucket via
 *    [WordProgress.recordCorrect] / [WordProgress.recordIncorrect] so a
 *    word can be promoted NEW → LEARNING → KNOWN (or demoted).
 * 2. **Lesson-level difficulty** — updates the [LessonProgress]
 *    difficulty tier via
 *    [LessonProgress.recordCorrectForDifficulty] /
 *    [LessonProgress.recordIncorrectForDifficulty] so the game can
 *    grow or shrink the number of choices over time.
 *
 * Both results are persisted and returned together so the ViewModel can
 * inspect them for UI feedback without re-reading the repository.
 */
class RecordWordAttemptUseCase @Inject constructor(
    private val progressRepository: ProgressRepository
) {

    /** Outcome snapshot returned to the caller after a successful persist. */
    data class Result(
        val updatedWordProgress: WordProgress,
        val updatedLessonProgress: LessonProgress
    )

    /**
     * @param lessonId the lesson the attempt belongs to
     * @param wordId the specific word that was shown as the question
     * @param wasCorrect whether the child tapped the correct choice
     */
    suspend operator fun invoke(
        lessonId: String,
        wordId: String,
        wasCorrect: Boolean
    ): Result {
        val word = progressRepository.getWordProgress(wordId, lessonId)
        val lesson = progressRepository.getLessonProgress(lessonId)

        val updatedWord = if (wasCorrect) word.recordCorrect() else word.recordIncorrect()
        val updatedLesson = if (wasCorrect) {
            lesson.recordCorrectForDifficulty()
        } else {
            lesson.recordIncorrectForDifficulty()
        }

        progressRepository.saveWordProgress(updatedWord)
        progressRepository.saveLessonProgress(updatedLesson)

        return Result(updatedWord, updatedLesson)
    }
}
