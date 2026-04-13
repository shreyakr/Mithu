package com.mithuseekho.domain.model

import org.junit.Assert.*
import org.junit.Test

class LessonProgressTest {

    private fun newProgress() = LessonProgress(lessonId = "colors")

    @Test
    fun `starts with LEARN phase and EASY difficulty`() {
        val progress = newProgress()
        assertEquals(LessonPhase.LEARN, progress.currentPhase)
        assertEquals(DifficultyTier.EASY, progress.currentDifficulty)
        assertFalse(progress.isCompleted)
    }

    @Test
    fun `3 consecutive correct promotes difficulty`() {
        val progress = newProgress()
            .recordCorrectForDifficulty()
            .recordCorrectForDifficulty()
            .recordCorrectForDifficulty()
        assertEquals(DifficultyTier.MEDIUM, progress.currentDifficulty)
        assertEquals(0, progress.consecutiveCorrect) // resets after promotion
    }

    @Test
    fun `2 consecutive incorrect demotes difficulty`() {
        // First get to MEDIUM
        val medium = newProgress()
            .recordCorrectForDifficulty()
            .recordCorrectForDifficulty()
            .recordCorrectForDifficulty()
        assertEquals(DifficultyTier.MEDIUM, medium.currentDifficulty)

        // Now demote
        val demoted = medium
            .recordIncorrectForDifficulty()
            .recordIncorrectForDifficulty()
        assertEquals(DifficultyTier.EASY, demoted.currentDifficulty)
    }

    @Test
    fun `correct answer resets incorrect counter`() {
        val progress = newProgress()
            .recordIncorrectForDifficulty()
            .recordCorrectForDifficulty()
        assertEquals(0, progress.consecutiveIncorrect)
        assertEquals(1, progress.consecutiveCorrect)
    }

    @Test
    fun `incorrect answer resets correct counter`() {
        val progress = newProgress()
            .recordCorrectForDifficulty()
            .recordCorrectForDifficulty()
            .recordIncorrectForDifficulty()
        assertEquals(0, progress.consecutiveCorrect)
        assertEquals(1, progress.consecutiveIncorrect)
    }

    @Test
    fun `difficulty cannot go below EASY`() {
        val progress = newProgress()
            .recordIncorrectForDifficulty()
            .recordIncorrectForDifficulty() // triggers demote on EASY
        assertEquals(DifficultyTier.EASY, progress.currentDifficulty)
    }

    @Test
    fun `difficulty can promote from EASY to HARD with 6 consecutive correct`() {
        val progress = newProgress()
            .recordCorrectForDifficulty()
            .recordCorrectForDifficulty()
            .recordCorrectForDifficulty() // -> MEDIUM
            .recordCorrectForDifficulty()
            .recordCorrectForDifficulty()
            .recordCorrectForDifficulty() // -> HARD
        assertEquals(DifficultyTier.HARD, progress.currentDifficulty)
    }
}
