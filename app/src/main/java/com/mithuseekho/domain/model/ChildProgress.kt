package com.mithuseekho.domain.model

/**
 * Overall progress of the child across all lessons.
 *
 * @param completedLessonIds Set of lesson IDs that have been completed
 * @param totalStickersEarned Number of stickers earned
 * @param currentLevelNumber Current level the child is on
 */
data class ChildProgress(
    val completedLessonIds: Set<String> = emptySet(),
    val totalStickersEarned: Int = 0,
    val currentLevelNumber: Int = 1
) {
    /** Whether a specific lesson has been completed */
    fun isLessonCompleted(lessonId: String): Boolean =
        lessonId in completedLessonIds

    /** Whether a lesson is unlocked (first lesson always unlocked, others need previous completed) */
    fun isLessonUnlocked(lessonId: String, allLessons: List<Lesson>): Boolean {
        val lesson = allLessons.find { it.id == lessonId } ?: return false
        if (lesson.orderInLevel == 0) return true
        val previousLesson = allLessons.find {
            it.levelNumber == lesson.levelNumber && it.orderInLevel == lesson.orderInLevel - 1
        }
        return previousLesson?.let { isLessonCompleted(it.id) } ?: false
    }
}
