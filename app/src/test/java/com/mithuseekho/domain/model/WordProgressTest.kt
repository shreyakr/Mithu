package com.mithuseekho.domain.model

import org.junit.Assert.*
import org.junit.Test

class WordProgressTest {

    private fun newWordProgress() = WordProgress(
        wordId = "color_red",
        lessonId = "colors"
    )

    @Test
    fun `new word starts with NEW mastery`() {
        val progress = newWordProgress()
        assertEquals(WordMastery.NEW, progress.mastery)
        assertEquals(0, progress.consecutiveCorrect)
        assertEquals(0, progress.totalAttempts)
    }

    @Test
    fun `first correct answer moves NEW to LEARNING`() {
        val progress = newWordProgress().recordCorrect()
        assertEquals(WordMastery.LEARNING, progress.mastery)
        assertEquals(1, progress.consecutiveCorrect)
        assertEquals(1, progress.totalAttempts)
        assertEquals(1, progress.totalCorrect)
    }

    @Test
    fun `3 consecutive correct answers promotes to KNOWN`() {
        val progress = newWordProgress()
            .recordCorrect()
            .recordCorrect()
            .recordCorrect()
        assertEquals(WordMastery.KNOWN, progress.mastery)
        assertEquals(3, progress.consecutiveCorrect)
        assertEquals(3, progress.totalCorrect)
    }

    @Test
    fun `incorrect answer resets consecutive counter`() {
        val progress = newWordProgress()
            .recordCorrect()
            .recordCorrect()
            .recordIncorrect()
        assertEquals(WordMastery.LEARNING, progress.mastery)
        assertEquals(0, progress.consecutiveCorrect)
        assertEquals(3, progress.totalAttempts)
        assertEquals(2, progress.totalCorrect)
    }

    @Test
    fun `incorrect answer on NEW word moves to LEARNING`() {
        val progress = newWordProgress().recordIncorrect()
        assertEquals(WordMastery.LEARNING, progress.mastery)
        assertEquals(0, progress.consecutiveCorrect)
    }

    @Test
    fun `incorrect answer on KNOWN word demotes to LEARNING`() {
        val knownProgress = newWordProgress()
            .recordCorrect()
            .recordCorrect()
            .recordCorrect()
        assertEquals(WordMastery.KNOWN, knownProgress.mastery)

        val demoted = knownProgress.recordIncorrect()
        assertEquals(WordMastery.LEARNING, demoted.mastery)
        assertEquals(0, demoted.consecutiveCorrect)
    }

    @Test
    fun `can re-master word after demotion`() {
        val progress = newWordProgress()
            .recordCorrect()
            .recordCorrect()
            .recordCorrect() // KNOWN
            .recordIncorrect() // back to LEARNING
            .recordCorrect()
            .recordCorrect()
            .recordCorrect() // KNOWN again
        assertEquals(WordMastery.KNOWN, progress.mastery)
    }
}
