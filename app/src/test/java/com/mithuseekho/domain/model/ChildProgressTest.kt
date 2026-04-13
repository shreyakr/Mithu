package com.mithuseekho.domain.model

import org.junit.Assert.*
import org.junit.Test

class ChildProgressTest {

    private val testLessons = listOf(
        Lesson(
            id = "colors",
            titleHindi = "रंग",
            titleEnglish = "Colors",
            levelNumber = 1,
            orderInLevel = 0,
            batches = listOf(
                LessonBatch(0, listOf(
                    LessonWord("red", "लाल", "laal", "Red", "audio_red", "img_red", "#FF0000")
                ))
            ),
            gameTypes = listOf(GameType.I_SPY),
            stickerRewardId = "sticker_colors",
            iconResName = "ic_colors"
        ),
        Lesson(
            id = "fruits",
            titleHindi = "फल",
            titleEnglish = "Fruits",
            levelNumber = 1,
            orderInLevel = 1,
            batches = listOf(
                LessonBatch(0, listOf(
                    LessonWord("apple", "सेब", "seb", "Apple", "audio_apple", "img_apple")
                ))
            ),
            gameTypes = listOf(GameType.I_SPY),
            stickerRewardId = "sticker_fruits",
            iconResName = "ic_fruits"
        )
    )

    @Test
    fun `first lesson in level is always unlocked`() {
        val progress = ChildProgress()
        assertTrue(progress.isLessonUnlocked("colors", testLessons))
    }

    @Test
    fun `second lesson is locked until first is completed`() {
        val progress = ChildProgress()
        assertFalse(progress.isLessonUnlocked("fruits", testLessons))
    }

    @Test
    fun `second lesson unlocks after first is completed`() {
        val progress = ChildProgress(completedLessonIds = setOf("colors"))
        assertTrue(progress.isLessonUnlocked("fruits", testLessons))
    }

    @Test
    fun `isLessonCompleted returns correct value`() {
        val progress = ChildProgress(completedLessonIds = setOf("colors"))
        assertTrue(progress.isLessonCompleted("colors"))
        assertFalse(progress.isLessonCompleted("fruits"))
    }

    @Test
    fun `unknown lesson is not unlocked`() {
        val progress = ChildProgress()
        assertFalse(progress.isLessonUnlocked("unknown", testLessons))
    }
}
