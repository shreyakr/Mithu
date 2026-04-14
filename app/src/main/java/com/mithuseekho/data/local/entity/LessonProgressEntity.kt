package com.mithuseekho.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity representing a child's progress through a lesson.
 *
 * Enums are stored as their String name for readability and forward compatibility.
 * The [gamesCompleted] field stores a comma-separated list of [GameType] names
 * (empty string when no games are completed).
 */
@Entity(tableName = "lesson_progress")
data class LessonProgressEntity(
    @PrimaryKey val lessonId: String,
    val currentPhase: String,
    val isCompleted: Boolean,
    val currentBatchIndex: Int,
    val practiceRoundsCompleted: Int,
    val gamesCompleted: String,
    val currentDifficulty: String,
    val consecutiveCorrect: Int,
    val consecutiveIncorrect: Int
)
