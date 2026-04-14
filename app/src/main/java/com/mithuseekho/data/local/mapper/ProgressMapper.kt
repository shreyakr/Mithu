package com.mithuseekho.data.local.mapper

import com.mithuseekho.data.local.entity.LessonProgressEntity
import com.mithuseekho.data.local.entity.WordProgressEntity
import com.mithuseekho.domain.model.DifficultyTier
import com.mithuseekho.domain.model.GameType
import com.mithuseekho.domain.model.LessonPhase
import com.mithuseekho.domain.model.LessonProgress
import com.mithuseekho.domain.model.WordMastery
import com.mithuseekho.domain.model.WordProgress

// ── LessonProgress ↔ LessonProgressEntity ───────────────────────────────

/**
 * Converts a [LessonProgressEntity] (database row) to a [LessonProgress] domain model.
 *
 * Enum fields are restored via [valueOf]; the [gamesCompleted] CSV string is split
 * back into a list of [GameType] values (empty string yields an empty list).
 */
fun LessonProgressEntity.toDomain(): LessonProgress = LessonProgress(
    lessonId = lessonId,
    currentPhase = LessonPhase.valueOf(currentPhase),
    isCompleted = isCompleted,
    currentBatchIndex = currentBatchIndex,
    practiceRoundsCompleted = practiceRoundsCompleted,
    gamesCompleted = if (gamesCompleted.isBlank()) {
        emptyList()
    } else {
        gamesCompleted.split(",").map { GameType.valueOf(it) }
    },
    currentDifficulty = DifficultyTier.valueOf(currentDifficulty),
    consecutiveCorrect = consecutiveCorrect,
    consecutiveIncorrect = consecutiveIncorrect
)

/**
 * Converts a [LessonProgress] domain model to a [LessonProgressEntity] for storage.
 *
 * Enum values are stored as their [name] string; [gamesCompleted] is joined with commas.
 */
fun LessonProgress.toEntity(): LessonProgressEntity = LessonProgressEntity(
    lessonId = lessonId,
    currentPhase = currentPhase.name,
    isCompleted = isCompleted,
    currentBatchIndex = currentBatchIndex,
    practiceRoundsCompleted = practiceRoundsCompleted,
    gamesCompleted = gamesCompleted.joinToString(",") { it.name },
    currentDifficulty = currentDifficulty.name,
    consecutiveCorrect = consecutiveCorrect,
    consecutiveIncorrect = consecutiveIncorrect
)

// ── WordProgress ↔ WordProgressEntity ───────────────────────────────────

/**
 * Converts a [WordProgressEntity] (database row) to a [WordProgress] domain model.
 */
fun WordProgressEntity.toDomain(): WordProgress = WordProgress(
    wordId = wordId,
    lessonId = lessonId,
    mastery = WordMastery.valueOf(mastery),
    consecutiveCorrect = consecutiveCorrect,
    totalAttempts = totalAttempts,
    totalCorrect = totalCorrect
)

/**
 * Converts a [WordProgress] domain model to a [WordProgressEntity] for storage.
 */
fun WordProgress.toEntity(): WordProgressEntity = WordProgressEntity(
    wordId = wordId,
    lessonId = lessonId,
    mastery = mastery.name,
    consecutiveCorrect = consecutiveCorrect,
    totalAttempts = totalAttempts,
    totalCorrect = totalCorrect
)
