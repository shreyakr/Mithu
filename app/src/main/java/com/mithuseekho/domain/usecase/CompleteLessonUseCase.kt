package com.mithuseekho.domain.usecase

import com.mithuseekho.domain.model.LessonPhase
import com.mithuseekho.domain.model.Sticker
import com.mithuseekho.domain.repository.LessonRepository
import com.mithuseekho.domain.repository.ProgressRepository
import com.mithuseekho.domain.repository.StickerRepository
import javax.inject.Inject

/**
 * Marks a lesson as fully completed and awards its reward sticker.
 *
 * Called at the end of the Play phase (from the Game Complete screen).
 * Idempotent: replaying the flow will not double-award the sticker.
 *
 * Side effects:
 * 1. Updates [com.mithuseekho.domain.model.LessonProgress] — sets
 *    `isCompleted = true` and `currentPhase = PLAY`.
 * 2. Awards the lesson's reward sticker via [StickerRepository], unless
 *    a sticker with the same id already exists for that lesson.
 */
class CompleteLessonUseCase @Inject constructor(
    private val lessonRepository: LessonRepository,
    private val progressRepository: ProgressRepository,
    private val stickerRepository: StickerRepository
) {

    /** The sticker awarded (or an already-existing one if idempotent skip). */
    data class Result(val awardedSticker: Sticker?)

    suspend operator fun invoke(lessonId: String): Result {
        val lesson = lessonRepository.getLesson(lessonId) ?: return Result(null)

        val progress = progressRepository.getLessonProgress(lessonId)
        progressRepository.saveLessonProgress(
            progress.copy(isCompleted = true, currentPhase = LessonPhase.PLAY)
        )

        val existing = stickerRepository.getStickersForLesson(lessonId)
        val duplicate = existing.firstOrNull { it.id == lesson.stickerRewardId }
        if (duplicate != null) return Result(duplicate)

        val sticker = Sticker(
            id = lesson.stickerRewardId,
            lessonId = lessonId,
            imageResName = "sticker_${lessonId}",
            nameHindi = lesson.titleHindi,
            isNew = true
        )
        stickerRepository.awardSticker(sticker)
        return Result(sticker)
    }
}
