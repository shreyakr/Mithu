package com.mithuseekho.domain.repository

import com.mithuseekho.domain.model.Lesson

/**
 * Provides access to lesson content data.
 *
 * Lessons are bundled with the app and loaded at startup. This abstraction
 * allows the data source (currently bundled JSON) to be swapped without
 * affecting the domain or presentation layers.
 */
interface LessonRepository {

    /** Get all lessons for a given level, ordered by [Lesson.orderInLevel]. */
    suspend fun getLessonsForLevel(levelNumber: Int): List<Lesson>

    /** Get a specific lesson by its unique ID, or null if not found. */
    suspend fun getLesson(lessonId: String): Lesson?

    /** Get the total number of lessons across all levels. */
    suspend fun getTotalLessonCount(): Int
}
