package com.mithuseekho.data.repository

import com.mithuseekho.data.bundled.BundledLessonDataSource
import com.mithuseekho.domain.model.Lesson
import com.mithuseekho.domain.repository.LessonRepository

/**
 * Implementation of [LessonRepository] backed by bundled JSON content.
 *
 * Purpose: Bridge between the domain layer's repository interface and the
 *          data layer's bundled JSON content source.
 * Input: Lesson queries by level number or lesson ID.
 * Output: Domain [Lesson] objects from the bundled data source.
 * Assumptions: The bundled data source is already initialized with a valid Context.
 */
class LessonRepositoryImpl(
    private val bundledDataSource: BundledLessonDataSource
) : LessonRepository {

    override suspend fun getLessonsForLevel(levelNumber: Int): List<Lesson> {
        return bundledDataSource.getLessonsForLevel(levelNumber)
    }

    override suspend fun getLesson(lessonId: String): Lesson? {
        return bundledDataSource.getLesson(lessonId)
    }

    override suspend fun getTotalLessonCount(): Int {
        return bundledDataSource.loadAllLessons().size
    }
}
