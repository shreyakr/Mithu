package com.mithuseekho.data.repository

import com.mithuseekho.data.local.dao.ProgressDao
import com.mithuseekho.data.local.dao.StickerDao
import com.mithuseekho.data.local.entity.LessonProgressEntity
import com.mithuseekho.data.local.entity.StickerEntity
import com.mithuseekho.data.local.entity.WordProgressEntity
import com.mithuseekho.domain.model.DifficultyTier
import com.mithuseekho.domain.model.GameType
import com.mithuseekho.domain.model.LessonPhase
import com.mithuseekho.domain.model.LessonProgress
import com.mithuseekho.domain.model.WordMastery
import com.mithuseekho.domain.model.WordProgress
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [ProgressRepositoryImpl].
 *
 * Uses [FakeProgressDao] and [FakeStickerDao] to verify repository behavior
 * in isolation from Room. Fakes use in-memory maps to simulate database operations.
 */
class ProgressRepositoryImplTest {

    private lateinit var fakeProgressDao: FakeProgressDao
    private lateinit var fakeStickerDao: FakeStickerDao
    private lateinit var repository: ProgressRepositoryImpl

    @Before
    fun setUp() {
        fakeProgressDao = FakeProgressDao()
        fakeStickerDao = FakeStickerDao()
        repository = ProgressRepositoryImpl(fakeProgressDao, fakeStickerDao)
    }

    // ── getLessonProgress ────────────────────────────────────────────────

    @Test
    fun `getLessonProgress returns default when no entry exists`() = runTest {
        val progress = repository.getLessonProgress("lesson_1")

        assertEquals("lesson_1", progress.lessonId)
        assertEquals(LessonPhase.LEARN, progress.currentPhase)
        assertFalse(progress.isCompleted)
        assertEquals(0, progress.currentBatchIndex)
        assertEquals(0, progress.practiceRoundsCompleted)
        assertEquals(emptyList<GameType>(), progress.gamesCompleted)
        assertEquals(DifficultyTier.EASY, progress.currentDifficulty)
        assertEquals(0, progress.consecutiveCorrect)
        assertEquals(0, progress.consecutiveIncorrect)
    }

    @Test
    fun `saveLessonProgress then getLessonProgress returns saved data`() = runTest {
        val progress = LessonProgress(
            lessonId = "lesson_1",
            currentPhase = LessonPhase.PRACTICE,
            isCompleted = false,
            currentBatchIndex = 2,
            practiceRoundsCompleted = 3,
            gamesCompleted = listOf(GameType.I_SPY),
            currentDifficulty = DifficultyTier.MEDIUM,
            consecutiveCorrect = 1,
            consecutiveIncorrect = 0
        )

        repository.saveLessonProgress(progress)
        val retrieved = repository.getLessonProgress("lesson_1")

        assertEquals(progress, retrieved)
    }

    @Test
    fun `saveLessonProgress overwrites existing entry`() = runTest {
        val initial = LessonProgress(
            lessonId = "lesson_1",
            currentPhase = LessonPhase.LEARN,
            currentBatchIndex = 0
        )
        repository.saveLessonProgress(initial)

        val updated = initial.copy(
            currentPhase = LessonPhase.PLAY,
            currentBatchIndex = 3,
            isCompleted = true
        )
        repository.saveLessonProgress(updated)

        val retrieved = repository.getLessonProgress("lesson_1")
        assertEquals(LessonPhase.PLAY, retrieved.currentPhase)
        assertEquals(3, retrieved.currentBatchIndex)
        assertTrue(retrieved.isCompleted)
    }

    @Test
    fun `getLessonProgress for different IDs returns independent defaults`() = runTest {
        val progress1 = repository.getLessonProgress("lesson_1")
        val progress2 = repository.getLessonProgress("lesson_2")

        assertEquals("lesson_1", progress1.lessonId)
        assertEquals("lesson_2", progress2.lessonId)
        assertEquals(progress1.currentPhase, progress2.currentPhase)
    }

    // ── getWordProgress ──────────────────────────────────────────────────

    @Test
    fun `getWordProgress returns default when no entry exists`() = runTest {
        val progress = repository.getWordProgress("word_1", "lesson_1")

        assertEquals("word_1", progress.wordId)
        assertEquals("lesson_1", progress.lessonId)
        assertEquals(WordMastery.NEW, progress.mastery)
        assertEquals(0, progress.consecutiveCorrect)
        assertEquals(0, progress.totalAttempts)
        assertEquals(0, progress.totalCorrect)
    }

    @Test
    fun `saveWordProgress then getWordProgress returns saved data`() = runTest {
        val progress = WordProgress(
            wordId = "word_apple",
            lessonId = "lesson_1",
            mastery = WordMastery.LEARNING,
            consecutiveCorrect = 2,
            totalAttempts = 5,
            totalCorrect = 3
        )

        repository.saveWordProgress(progress)
        val retrieved = repository.getWordProgress("word_apple", "lesson_1")

        assertEquals(progress, retrieved)
    }

    @Test
    fun `saveWordProgress overwrites existing entry`() = runTest {
        val initial = WordProgress(wordId = "word_1", lessonId = "lesson_1")
        repository.saveWordProgress(initial)

        val updated = initial.copy(
            mastery = WordMastery.KNOWN,
            consecutiveCorrect = 3,
            totalAttempts = 10,
            totalCorrect = 8
        )
        repository.saveWordProgress(updated)

        val retrieved = repository.getWordProgress("word_1", "lesson_1")
        assertEquals(WordMastery.KNOWN, retrieved.mastery)
        assertEquals(3, retrieved.consecutiveCorrect)
    }

    @Test
    fun `same wordId in different lessons has independent progress`() = runTest {
        val progress1 = WordProgress(
            wordId = "word_red",
            lessonId = "lesson_colors",
            mastery = WordMastery.KNOWN,
            totalAttempts = 5
        )
        val progress2 = WordProgress(
            wordId = "word_red",
            lessonId = "lesson_review",
            mastery = WordMastery.NEW,
            totalAttempts = 0
        )

        repository.saveWordProgress(progress1)
        repository.saveWordProgress(progress2)

        val retrieved1 = repository.getWordProgress("word_red", "lesson_colors")
        val retrieved2 = repository.getWordProgress("word_red", "lesson_review")

        assertEquals(WordMastery.KNOWN, retrieved1.mastery)
        assertEquals(WordMastery.NEW, retrieved2.mastery)
    }

    // ── getWordProgressForLesson ─────────────────────────────────────────

    @Test
    fun `getWordProgressForLesson returns empty when no entries exist`() = runTest {
        val progress = repository.getWordProgressForLesson("lesson_1")

        assertEquals(emptyList<WordProgress>(), progress)
    }

    @Test
    fun `getWordProgressForLesson returns all words for the lesson`() = runTest {
        repository.saveWordProgress(WordProgress("word_1", "lesson_1", WordMastery.LEARNING))
        repository.saveWordProgress(WordProgress("word_2", "lesson_1", WordMastery.KNOWN))
        repository.saveWordProgress(WordProgress("word_3", "lesson_2", WordMastery.NEW))

        val lessonWords = repository.getWordProgressForLesson("lesson_1")

        assertEquals(2, lessonWords.size)
        assertTrue(lessonWords.any { it.wordId == "word_1" })
        assertTrue(lessonWords.any { it.wordId == "word_2" })
    }

    // ── getChildProgress ─────────────────────────────────────────────────

    @Test
    fun `getChildProgress returns defaults when no progress exists`() = runTest {
        val childProgress = repository.getChildProgress()

        assertTrue(childProgress.completedLessonIds.isEmpty())
        assertEquals(0, childProgress.totalStickersEarned)
        assertEquals(1, childProgress.currentLevelNumber)
    }

    @Test
    fun `getChildProgress computes completed lesson count correctly`() = runTest {
        repository.saveLessonProgress(
            LessonProgress(lessonId = "lesson_1", isCompleted = true)
        )
        repository.saveLessonProgress(
            LessonProgress(lessonId = "lesson_2", isCompleted = true)
        )
        repository.saveLessonProgress(
            LessonProgress(lessonId = "lesson_3", isCompleted = false)
        )

        val childProgress = repository.getChildProgress()

        assertEquals(setOf("lesson_1", "lesson_2"), childProgress.completedLessonIds)
        assertEquals(2, childProgress.completedLessonIds.size)
    }

    @Test
    fun `getChildProgress includes sticker count from StickerDao`() = runTest {
        fakeStickerDao.insertSticker(
            StickerEntity("s1", "lesson_1", "sticker_star", "तारा", true)
        )
        fakeStickerDao.insertSticker(
            StickerEntity("s2", "lesson_2", "sticker_heart", "दिल", false)
        )

        val childProgress = repository.getChildProgress()

        assertEquals(2, childProgress.totalStickersEarned)
    }

    // ── getWordsByMastery ────────────────────────────────────────────────

    @Test
    fun `getWordsByMastery returns empty when no words match`() = runTest {
        repository.saveWordProgress(WordProgress("word_1", "lesson_1", WordMastery.NEW))

        val knownWords = repository.getWordsByMastery(WordMastery.KNOWN)

        assertEquals(emptyList<WordProgress>(), knownWords)
    }

    @Test
    fun `getWordsByMastery filters correctly by mastery bucket`() = runTest {
        repository.saveWordProgress(WordProgress("word_1", "lesson_1", WordMastery.NEW))
        repository.saveWordProgress(WordProgress("word_2", "lesson_1", WordMastery.LEARNING))
        repository.saveWordProgress(WordProgress("word_3", "lesson_1", WordMastery.KNOWN))
        repository.saveWordProgress(WordProgress("word_4", "lesson_2", WordMastery.LEARNING))

        val newWords = repository.getWordsByMastery(WordMastery.NEW)
        val learningWords = repository.getWordsByMastery(WordMastery.LEARNING)
        val knownWords = repository.getWordsByMastery(WordMastery.KNOWN)

        assertEquals(1, newWords.size)
        assertEquals("word_1", newWords.first().wordId)

        assertEquals(2, learningWords.size)
        assertTrue(learningWords.any { it.wordId == "word_2" })
        assertTrue(learningWords.any { it.wordId == "word_4" })

        assertEquals(1, knownWords.size)
        assertEquals("word_3", knownWords.first().wordId)
    }

    @Test
    fun `getWordsByMastery returns words across all lessons`() = runTest {
        repository.saveWordProgress(WordProgress("word_1", "lesson_1", WordMastery.KNOWN))
        repository.saveWordProgress(WordProgress("word_2", "lesson_2", WordMastery.KNOWN))
        repository.saveWordProgress(WordProgress("word_3", "lesson_3", WordMastery.KNOWN))

        val knownWords = repository.getWordsByMastery(WordMastery.KNOWN)

        assertEquals(3, knownWords.size)
    }
}

// ── Fake DAOs ────────────────────────────────────────────────────────────────

/**
 * In-memory fake of [ProgressDao] for unit testing.
 *
 * Uses maps keyed by lessonId (for lesson progress) and by "wordId:lessonId"
 * composite key (for word progress) to simulate Room's upsert behavior.
 */
class FakeProgressDao : ProgressDao {

    private val lessonProgressMap = mutableMapOf<String, LessonProgressEntity>()
    private val wordProgressMap = mutableMapOf<String, WordProgressEntity>()

    private fun wordKey(wordId: String, lessonId: String) = "$wordId:$lessonId"

    override suspend fun getLessonProgress(lessonId: String): LessonProgressEntity? {
        return lessonProgressMap[lessonId]
    }

    override suspend fun getAllLessonProgress(): List<LessonProgressEntity> {
        return lessonProgressMap.values.toList()
    }

    override suspend fun getCompletedLessons(): List<LessonProgressEntity> {
        return lessonProgressMap.values.filter { it.isCompleted }
    }

    override suspend fun upsertLessonProgress(progress: LessonProgressEntity) {
        lessonProgressMap[progress.lessonId] = progress
    }

    override suspend fun deleteAllLessonProgress() {
        lessonProgressMap.clear()
    }

    override suspend fun getWordProgressForLesson(lessonId: String): List<WordProgressEntity> {
        return wordProgressMap.values.filter { it.lessonId == lessonId }
    }

    override suspend fun getWordProgress(wordId: String, lessonId: String): WordProgressEntity? {
        return wordProgressMap[wordKey(wordId, lessonId)]
    }

    override suspend fun getWordsByMastery(mastery: String): List<WordProgressEntity> {
        return wordProgressMap.values.filter { it.mastery == mastery }
    }

    override suspend fun upsertWordProgress(progress: WordProgressEntity) {
        wordProgressMap[wordKey(progress.wordId, progress.lessonId)] = progress
    }

    override suspend fun deleteAllWordProgress() {
        wordProgressMap.clear()
    }
}

/**
 * In-memory fake of [StickerDao] for unit testing.
 *
 * Uses a map keyed by sticker ID to simulate Room's insert-or-replace behavior.
 */
class FakeStickerDao : StickerDao {

    private val stickersMap = mutableMapOf<String, StickerEntity>()

    override suspend fun getAllStickers(): List<StickerEntity> {
        return stickersMap.values.toList()
    }

    override suspend fun getStickersForLesson(lessonId: String): List<StickerEntity> {
        return stickersMap.values.filter { it.lessonId == lessonId }
    }

    override suspend fun insertSticker(sticker: StickerEntity) {
        stickersMap[sticker.id] = sticker
    }

    override suspend fun markStickerSeen(stickerId: String) {
        stickersMap[stickerId]?.let { existing ->
            stickersMap[stickerId] = existing.copy(isNew = false)
        }
    }

    override suspend fun getStickerCount(): Int {
        return stickersMap.size
    }

    override suspend fun deleteAllStickers() {
        stickersMap.clear()
    }
}
