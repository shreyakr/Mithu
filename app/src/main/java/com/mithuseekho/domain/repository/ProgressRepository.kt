package com.mithuseekho.domain.repository

import com.mithuseekho.domain.model.ChildProgress
import com.mithuseekho.domain.model.LessonProgress
import com.mithuseekho.domain.model.WordMastery
import com.mithuseekho.domain.model.WordProgress

/**
 * Manages persistence of lesson and word progress.
 *
 * Progress data is stored locally in Room. When no existing record is found,
 * default progress objects are returned so callers never need null-checks.
 */
interface ProgressRepository {

    /** Get lesson progress, returning a default [LessonProgress] if none exists. */
    suspend fun getLessonProgress(lessonId: String): LessonProgress

    /** Save or update lesson progress. */
    suspend fun saveLessonProgress(progress: LessonProgress)

    /** Get word progress for a specific word in a lesson, returning a default if none exists. */
    suspend fun getWordProgress(wordId: String, lessonId: String): WordProgress

    /** Get all word progress entries for a lesson. */
    suspend fun getWordProgressForLesson(lessonId: String): List<WordProgress>

    /** Save or update word progress. */
    suspend fun saveWordProgress(progress: WordProgress)

    /** Get overall child progress computed from lesson progress and sticker data. */
    suspend fun getChildProgress(): ChildProgress

    /** Get all word progress entries filtered by the given mastery bucket. */
    suspend fun getWordsByMastery(mastery: WordMastery): List<WordProgress>
}
