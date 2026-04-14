package com.mithuseekho.data.local.entity

import androidx.room.Entity

/**
 * Room entity tracking a child's progress on a specific word within a lesson.
 *
 * Uses a composite primary key of [wordId] and [lessonId] because the same word
 * could appear across different lessons with independent progress tracking.
 * The [mastery] field stores the [WordMastery] enum as its String name.
 */
@Entity(tableName = "word_progress", primaryKeys = ["wordId", "lessonId"])
data class WordProgressEntity(
    val wordId: String,
    val lessonId: String,
    val mastery: String,
    val consecutiveCorrect: Int,
    val totalAttempts: Int,
    val totalCorrect: Int
)
