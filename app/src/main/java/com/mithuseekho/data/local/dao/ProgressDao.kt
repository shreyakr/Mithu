package com.mithuseekho.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mithuseekho.data.local.entity.LessonProgressEntity
import com.mithuseekho.data.local.entity.WordProgressEntity

/**
 * Data access object for lesson and word progress.
 *
 * All operations are suspend functions to enforce off-main-thread access.
 * Upsert semantics (insert-or-replace) are used so callers don't need to
 * distinguish between creating and updating progress records.
 */
@Dao
interface ProgressDao {

    // ── Lesson progress ─────────────────────────────────────────────────

    @Query("SELECT * FROM lesson_progress WHERE lessonId = :lessonId")
    suspend fun getLessonProgress(lessonId: String): LessonProgressEntity?

    @Query("SELECT * FROM lesson_progress")
    suspend fun getAllLessonProgress(): List<LessonProgressEntity>

    @Query("SELECT * FROM lesson_progress WHERE isCompleted = 1")
    suspend fun getCompletedLessons(): List<LessonProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLessonProgress(progress: LessonProgressEntity)

    @Query("DELETE FROM lesson_progress")
    suspend fun deleteAllLessonProgress()

    // ── Word progress ───────────────────────────────────────────────────

    @Query("SELECT * FROM word_progress WHERE lessonId = :lessonId")
    suspend fun getWordProgressForLesson(lessonId: String): List<WordProgressEntity>

    @Query("SELECT * FROM word_progress WHERE wordId = :wordId AND lessonId = :lessonId")
    suspend fun getWordProgress(wordId: String, lessonId: String): WordProgressEntity?

    @Query("SELECT * FROM word_progress WHERE mastery = :mastery")
    suspend fun getWordsByMastery(mastery: String): List<WordProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWordProgress(progress: WordProgressEntity)

    @Query("DELETE FROM word_progress")
    suspend fun deleteAllWordProgress()
}
