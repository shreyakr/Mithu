package com.mithuseekho.domain.usecase

import com.mithuseekho.domain.model.ChildProgress
import com.mithuseekho.domain.model.DifficultyTier
import com.mithuseekho.domain.model.LessonProgress
import com.mithuseekho.domain.model.WordMastery
import com.mithuseekho.domain.model.WordProgress
import com.mithuseekho.domain.repository.ProgressRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Tests for [RecordWordAttemptUseCase] — verifies that a single attempt
 * correctly propagates through both the word-mastery rules and the
 * lesson-level difficulty rules, and that the persisted state matches
 * what the use case returns.
 */
class RecordWordAttemptUseCaseTest {

    private lateinit var repository: FakeProgressRepository
    private lateinit var useCase: RecordWordAttemptUseCase

    @Before
    fun setUp() {
        repository = FakeProgressRepository()
        useCase = RecordWordAttemptUseCase(repository)
    }

    @Test
    fun `first correct attempt promotes NEW word to LEARNING`() = runTest {
        repository.wordProgress = WordProgress("color_red", "colors", mastery = WordMastery.NEW)
        repository.lessonProgress = LessonProgress("colors")

        val result = useCase.invoke("colors", "color_red", wasCorrect = true)

        assertEquals(WordMastery.LEARNING, result.updatedWordProgress.mastery)
        assertEquals(1, result.updatedWordProgress.consecutiveCorrect)
        assertEquals(1, repository.savedWordCalls)
        assertEquals(WordMastery.LEARNING, repository.wordProgress.mastery)
    }

    @Test
    fun `three consecutive correct promotes word to KNOWN`() = runTest {
        repository.wordProgress = WordProgress(
            "color_red", "colors",
            mastery = WordMastery.LEARNING,
            consecutiveCorrect = 2
        )
        repository.lessonProgress = LessonProgress("colors")

        val result = useCase.invoke("colors", "color_red", wasCorrect = true)

        assertEquals(WordMastery.KNOWN, result.updatedWordProgress.mastery)
        assertEquals(3, result.updatedWordProgress.consecutiveCorrect)
    }

    @Test
    fun `three consecutive correct promotes lesson difficulty from EASY to MEDIUM`() = runTest {
        repository.wordProgress = WordProgress("color_red", "colors")
        repository.lessonProgress = LessonProgress(
            "colors",
            currentDifficulty = DifficultyTier.EASY,
            consecutiveCorrect = 2
        )

        val result = useCase.invoke("colors", "color_red", wasCorrect = true)

        assertEquals(DifficultyTier.MEDIUM, result.updatedLessonProgress.currentDifficulty)
        assertEquals(0, result.updatedLessonProgress.consecutiveCorrect)
    }

    @Test
    fun `incorrect resets word consecutiveCorrect and increments lesson consecutiveIncorrect`() =
        runTest {
            repository.wordProgress = WordProgress(
                "color_red", "colors",
                mastery = WordMastery.LEARNING,
                consecutiveCorrect = 2
            )
            repository.lessonProgress = LessonProgress("colors")

            val result = useCase.invoke("colors", "color_red", wasCorrect = false)

            assertEquals(0, result.updatedWordProgress.consecutiveCorrect)
            assertEquals(1, result.updatedLessonProgress.consecutiveIncorrect)
        }

    @Test
    fun `two consecutive incorrect demotes difficulty from MEDIUM to EASY`() = runTest {
        repository.wordProgress = WordProgress("color_red", "colors")
        repository.lessonProgress = LessonProgress(
            "colors",
            currentDifficulty = DifficultyTier.MEDIUM,
            consecutiveIncorrect = 1
        )

        val result = useCase.invoke("colors", "color_red", wasCorrect = false)

        assertEquals(DifficultyTier.EASY, result.updatedLessonProgress.currentDifficulty)
        assertEquals(0, result.updatedLessonProgress.consecutiveIncorrect)
    }

    @Test
    fun `persisted snapshots match returned result`() = runTest {
        repository.wordProgress = WordProgress("color_red", "colors")
        repository.lessonProgress = LessonProgress("colors")

        val result = useCase.invoke("colors", "color_red", wasCorrect = true)

        assertEquals(result.updatedWordProgress, repository.wordProgress)
        assertEquals(result.updatedLessonProgress, repository.lessonProgress)
        assertTrue(repository.savedWordCalls == 1 && repository.savedLessonCalls == 1)
    }

    /** Fake repository backed by in-memory state for deterministic tests. */
    private class FakeProgressRepository : ProgressRepository {
        var wordProgress: WordProgress = WordProgress("", "")
        var lessonProgress: LessonProgress = LessonProgress("")
        var savedWordCalls = 0
        var savedLessonCalls = 0

        override suspend fun getLessonProgress(lessonId: String): LessonProgress = lessonProgress

        override suspend fun saveLessonProgress(progress: LessonProgress) {
            lessonProgress = progress
            savedLessonCalls++
        }

        override suspend fun getWordProgress(wordId: String, lessonId: String): WordProgress =
            wordProgress

        override suspend fun getWordProgressForLesson(lessonId: String): List<WordProgress> =
            listOf(wordProgress)

        override suspend fun saveWordProgress(progress: WordProgress) {
            wordProgress = progress
            savedWordCalls++
        }

        override suspend fun getChildProgress(): ChildProgress = ChildProgress()

        override suspend fun getWordsByMastery(mastery: WordMastery): List<WordProgress> =
            listOf(wordProgress).filter { it.mastery == mastery }
    }
}
