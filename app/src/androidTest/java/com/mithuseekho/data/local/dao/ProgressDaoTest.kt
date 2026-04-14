package com.mithuseekho.data.local.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mithuseekho.data.local.MithuDatabase
import com.mithuseekho.data.local.entity.LessonProgressEntity
import com.mithuseekho.data.local.entity.WordProgressEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProgressDaoTest {

    private lateinit var database: MithuDatabase
    private lateinit var progressDao: ProgressDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            MithuDatabase::class.java
        ).allowMainThreadQueries().build()

        progressDao = database.progressDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    // ── Lesson Progress CRUD ────────────────────────────────────────────

    @Test
    fun upsertAndGetLessonProgress() = runBlocking {
        val entity = createLessonProgressEntity("lesson_1")

        progressDao.upsertLessonProgress(entity)
        val result = progressDao.getLessonProgress("lesson_1")

        assertNotNull(result)
        assertEquals(entity, result)
    }

    @Test
    fun getLessonProgress_returnsNullForNonexistent() = runBlocking {
        val result = progressDao.getLessonProgress("nonexistent")

        assertNull(result)
    }

    @Test
    fun upsertLessonProgress_replacesExistingRecord() = runBlocking {
        val original = createLessonProgressEntity("lesson_1")
        progressDao.upsertLessonProgress(original)

        val updated = original.copy(
            currentPhase = "PRACTICE",
            currentBatchIndex = 3,
            consecutiveCorrect = 2
        )
        progressDao.upsertLessonProgress(updated)

        val result = progressDao.getLessonProgress("lesson_1")
        assertEquals("PRACTICE", result?.currentPhase)
        assertEquals(3, result?.currentBatchIndex)
        assertEquals(2, result?.consecutiveCorrect)
    }

    @Test
    fun getAllLessonProgress_returnsAllRecords() = runBlocking {
        progressDao.upsertLessonProgress(createLessonProgressEntity("lesson_1"))
        progressDao.upsertLessonProgress(createLessonProgressEntity("lesson_2"))
        progressDao.upsertLessonProgress(createLessonProgressEntity("lesson_3"))

        val results = progressDao.getAllLessonProgress()

        assertEquals(3, results.size)
    }

    @Test
    fun getAllLessonProgress_returnsEmptyListWhenNoRecords() = runBlocking {
        val results = progressDao.getAllLessonProgress()

        assertTrue(results.isEmpty())
    }

    @Test
    fun getCompletedLessons_returnsOnlyCompleted() = runBlocking {
        progressDao.upsertLessonProgress(
            createLessonProgressEntity("lesson_1", isCompleted = true)
        )
        progressDao.upsertLessonProgress(
            createLessonProgressEntity("lesson_2", isCompleted = false)
        )
        progressDao.upsertLessonProgress(
            createLessonProgressEntity("lesson_3", isCompleted = true)
        )

        val completed = progressDao.getCompletedLessons()

        assertEquals(2, completed.size)
        assertTrue(completed.all { it.isCompleted })
    }

    @Test
    fun getCompletedLessons_returnsEmptyWhenNoneCompleted() = runBlocking {
        progressDao.upsertLessonProgress(
            createLessonProgressEntity("lesson_1", isCompleted = false)
        )

        val completed = progressDao.getCompletedLessons()

        assertTrue(completed.isEmpty())
    }

    @Test
    fun deleteAllLessonProgress_removesAllRecords() = runBlocking {
        progressDao.upsertLessonProgress(createLessonProgressEntity("lesson_1"))
        progressDao.upsertLessonProgress(createLessonProgressEntity("lesson_2"))

        progressDao.deleteAllLessonProgress()

        assertTrue(progressDao.getAllLessonProgress().isEmpty())
    }

    // ── Word Progress CRUD ──────────────────────────────────────────────

    @Test
    fun upsertAndGetWordProgress() = runBlocking {
        val entity = createWordProgressEntity("word_1", "lesson_1")

        progressDao.upsertWordProgress(entity)
        val result = progressDao.getWordProgress("word_1", "lesson_1")

        assertNotNull(result)
        assertEquals(entity, result)
    }

    @Test
    fun getWordProgress_returnsNullForNonexistent() = runBlocking {
        val result = progressDao.getWordProgress("nonexistent", "lesson_1")

        assertNull(result)
    }

    @Test
    fun upsertWordProgress_replacesExistingRecord() = runBlocking {
        val original = createWordProgressEntity("word_1", "lesson_1")
        progressDao.upsertWordProgress(original)

        val updated = original.copy(
            mastery = "KNOWN",
            consecutiveCorrect = 3,
            totalAttempts = 10,
            totalCorrect = 8
        )
        progressDao.upsertWordProgress(updated)

        val result = progressDao.getWordProgress("word_1", "lesson_1")
        assertEquals("KNOWN", result?.mastery)
        assertEquals(3, result?.consecutiveCorrect)
    }

    @Test
    fun getWordProgressForLesson_returnsAllWordsInLesson() = runBlocking {
        progressDao.upsertWordProgress(createWordProgressEntity("word_1", "lesson_1"))
        progressDao.upsertWordProgress(createWordProgressEntity("word_2", "lesson_1"))
        progressDao.upsertWordProgress(createWordProgressEntity("word_3", "lesson_2"))

        val lesson1Words = progressDao.getWordProgressForLesson("lesson_1")

        assertEquals(2, lesson1Words.size)
        assertTrue(lesson1Words.all { it.lessonId == "lesson_1" })
    }

    @Test
    fun getWordProgressForLesson_returnsEmptyForUnknownLesson() = runBlocking {
        progressDao.upsertWordProgress(createWordProgressEntity("word_1", "lesson_1"))

        val results = progressDao.getWordProgressForLesson("unknown_lesson")

        assertTrue(results.isEmpty())
    }

    @Test
    fun getWordsByMastery_filtersCorrectly() = runBlocking {
        progressDao.upsertWordProgress(
            createWordProgressEntity("word_1", "lesson_1", mastery = "NEW")
        )
        progressDao.upsertWordProgress(
            createWordProgressEntity("word_2", "lesson_1", mastery = "LEARNING")
        )
        progressDao.upsertWordProgress(
            createWordProgressEntity("word_3", "lesson_1", mastery = "KNOWN")
        )
        progressDao.upsertWordProgress(
            createWordProgressEntity("word_4", "lesson_2", mastery = "LEARNING")
        )

        val learningWords = progressDao.getWordsByMastery("LEARNING")

        assertEquals(2, learningWords.size)
        assertTrue(learningWords.all { it.mastery == "LEARNING" })
    }

    @Test
    fun getWordsByMastery_returnsEmptyWhenNoMatch() = runBlocking {
        progressDao.upsertWordProgress(
            createWordProgressEntity("word_1", "lesson_1", mastery = "NEW")
        )

        val knownWords = progressDao.getWordsByMastery("KNOWN")

        assertTrue(knownWords.isEmpty())
    }

    @Test
    fun deleteAllWordProgress_removesAllRecords() = runBlocking {
        progressDao.upsertWordProgress(createWordProgressEntity("word_1", "lesson_1"))
        progressDao.upsertWordProgress(createWordProgressEntity("word_2", "lesson_1"))

        progressDao.deleteAllWordProgress()

        assertTrue(progressDao.getWordProgressForLesson("lesson_1").isEmpty())
    }

    @Test
    fun sameWordInDifferentLessons_trackedIndependently() = runBlocking {
        val wordInLesson1 = createWordProgressEntity("word_1", "lesson_1", mastery = "NEW")
        val wordInLesson2 = createWordProgressEntity("word_1", "lesson_2", mastery = "KNOWN")

        progressDao.upsertWordProgress(wordInLesson1)
        progressDao.upsertWordProgress(wordInLesson2)

        val fromLesson1 = progressDao.getWordProgress("word_1", "lesson_1")
        val fromLesson2 = progressDao.getWordProgress("word_1", "lesson_2")

        assertEquals("NEW", fromLesson1?.mastery)
        assertEquals("KNOWN", fromLesson2?.mastery)
    }

    // ── Helpers ─────────────────────────────────────────────────────────

    private fun createLessonProgressEntity(
        lessonId: String,
        isCompleted: Boolean = false
    ) = LessonProgressEntity(
        lessonId = lessonId,
        currentPhase = "LEARN",
        isCompleted = isCompleted,
        currentBatchIndex = 0,
        practiceRoundsCompleted = 0,
        gamesCompleted = "",
        currentDifficulty = "EASY",
        consecutiveCorrect = 0,
        consecutiveIncorrect = 0
    )

    private fun createWordProgressEntity(
        wordId: String,
        lessonId: String,
        mastery: String = "NEW"
    ) = WordProgressEntity(
        wordId = wordId,
        lessonId = lessonId,
        mastery = mastery,
        consecutiveCorrect = 0,
        totalAttempts = 0,
        totalCorrect = 0
    )
}
