package com.mithuseekho.data.repository

import com.mithuseekho.data.local.dao.ProgressDao
import com.mithuseekho.data.local.dao.StickerDao
import com.mithuseekho.data.local.mapper.toDomain
import com.mithuseekho.data.local.mapper.toEntity
import com.mithuseekho.domain.model.ChildProgress
import com.mithuseekho.domain.model.LessonProgress
import com.mithuseekho.domain.model.WordMastery
import com.mithuseekho.domain.model.WordProgress
import com.mithuseekho.domain.repository.ProgressRepository

/**
 * Implementation of [ProgressRepository] backed by Room via [ProgressDao] and [StickerDao].
 *
 * When no existing record is found for a lesson or word, a default-constructed
 * domain object is returned so callers never need to handle null.
 *
 * [ChildProgress] is computed on-the-fly from completed lesson records and sticker count,
 * deriving the current level from the highest completed lesson's level number.
 */
class ProgressRepositoryImpl(
    private val progressDao: ProgressDao,
    private val stickerDao: StickerDao
) : ProgressRepository {

    override suspend fun getLessonProgress(lessonId: String): LessonProgress {
        val entity = progressDao.getLessonProgress(lessonId)
        return entity?.toDomain() ?: LessonProgress(lessonId = lessonId)
    }

    override suspend fun saveLessonProgress(progress: LessonProgress) {
        progressDao.upsertLessonProgress(progress.toEntity())
    }

    override suspend fun getWordProgress(wordId: String, lessonId: String): WordProgress {
        val entity = progressDao.getWordProgress(wordId, lessonId)
        return entity?.toDomain() ?: WordProgress(wordId = wordId, lessonId = lessonId)
    }

    override suspend fun getWordProgressForLesson(lessonId: String): List<WordProgress> {
        return progressDao.getWordProgressForLesson(lessonId).map { it.toDomain() }
    }

    override suspend fun saveWordProgress(progress: WordProgress) {
        progressDao.upsertWordProgress(progress.toEntity())
    }

    override suspend fun getChildProgress(): ChildProgress {
        val completedLessons = progressDao.getCompletedLessons()
        val completedIds = completedLessons.map { it.lessonId }.toSet()
        val stickerCount = stickerDao.getStickerCount()

        // Derive current level: one above the highest completed lesson's level,
        // or 1 if no lessons are completed yet.
        // Since lesson entities store only the lessonId (not levelNumber), we default to 1.
        // The actual level derivation will be enhanced when LessonRepository provides
        // level information in Task 6.
        val currentLevel = 1

        return ChildProgress(
            completedLessonIds = completedIds,
            totalStickersEarned = stickerCount,
            currentLevelNumber = currentLevel
        )
    }

    override suspend fun getWordsByMastery(mastery: WordMastery): List<WordProgress> {
        return progressDao.getWordsByMastery(mastery.name).map { it.toDomain() }
    }
}
