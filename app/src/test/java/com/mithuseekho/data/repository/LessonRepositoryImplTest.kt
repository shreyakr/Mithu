package com.mithuseekho.data.repository

import com.mithuseekho.data.bundled.BundledLessonDataSource
import com.mithuseekho.domain.model.GameType
import com.mithuseekho.domain.model.Lesson
import com.mithuseekho.domain.model.LessonBatch
import com.mithuseekho.domain.model.LessonWord
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [LessonRepositoryImpl] verifying that the repository correctly
 * delegates to and returns data from the [BundledLessonDataSource].
 *
 * Uses MockK to mock the data source, keeping tests focused on repository behavior
 * without needing Android Context or real JSON files.
 */
class LessonRepositoryImplTest {

    private lateinit var dataSource: BundledLessonDataSource
    private lateinit var repository: LessonRepositoryImpl

    private val colorsLesson = Lesson(
        id = "colors",
        titleHindi = "रंग",
        titleEnglish = "Colors",
        levelNumber = 1,
        orderInLevel = 0,
        batches = listOf(
            LessonBatch(
                batchIndex = 0,
                words = listOf(
                    LessonWord("color_red", "लाल", "laal", "Red", "audio_laal", "img_color_red", "#FF0000"),
                    LessonWord("color_blue", "नीला", "neela", "Blue", "audio_neela", "img_color_blue", "#0000FF"),
                    LessonWord("color_yellow", "पीला", "peela", "Yellow", "audio_peela", "img_color_yellow", "#FFD700"),
                    LessonWord("color_green", "हरा", "hara", "Green", "audio_hara", "img_color_green", "#00AA00")
                )
            ),
            LessonBatch(
                batchIndex = 1,
                words = listOf(
                    LessonWord("color_orange", "नारंगी", "narangi", "Orange", "audio_narangi", "img_color_orange", "#FF8C00"),
                    LessonWord("color_purple", "बैंगनी", "baingani", "Purple", "audio_baingani", "img_color_purple", "#800080"),
                    LessonWord("color_pink", "गुलाबी", "gulabi", "Pink", "audio_gulabi", "img_color_pink", "#FF69B4"),
                    LessonWord("color_white", "सफ़ेद", "safed", "White", "audio_safed", "img_color_white", "#FFFFFF")
                )
            )
        ),
        gameTypes = listOf(GameType.I_SPY, GameType.COLOR_SORT),
        stickerRewardId = "sticker_colors",
        iconResName = "ic_lesson_colors"
    )

    @Before
    fun setUp() {
        dataSource = mockk()
        every { dataSource.loadAllLessons() } returns listOf(colorsLesson)
        every { dataSource.getLessonsForLevel(1) } returns listOf(colorsLesson)
        every { dataSource.getLessonsForLevel(neq(1)) } returns emptyList()
        every { dataSource.getLesson("colors") } returns colorsLesson
        every { dataSource.getLesson(neq("colors")) } returns null

        repository = LessonRepositoryImpl(dataSource)
    }

    // ── getLessonsForLevel ────────────────────────────────────────────────

    @Test
    fun `getLessonsForLevel 1 returns the Colors lesson`() = runTest {
        val lessons = repository.getLessonsForLevel(1)

        assertEquals(1, lessons.size)
        assertEquals("colors", lessons.first().id)
        assertEquals("Colors", lessons.first().titleEnglish)
    }

    @Test
    fun `getLessonsForLevel with nonexistent level returns empty list`() = runTest {
        val lessons = repository.getLessonsForLevel(99)

        assertEquals(0, lessons.size)
    }

    // ── getLesson ────────────────────────────────────────────────────────

    @Test
    fun `getLesson with valid ID returns the Colors lesson with correct data`() = runTest {
        val lesson = repository.getLesson("colors")

        assertNotNull(lesson)
        assertEquals("colors", lesson!!.id)
        assertEquals("रंग", lesson.titleHindi)
        assertEquals("Colors", lesson.titleEnglish)
        assertEquals(1, lesson.levelNumber)
        assertEquals(0, lesson.orderInLevel)
        assertEquals(2, lesson.batches.size)
        assertEquals(2, lesson.gameTypes.size)
        assertEquals(GameType.I_SPY, lesson.gameTypes[0])
        assertEquals(GameType.COLOR_SORT, lesson.gameTypes[1])
    }

    @Test
    fun `getLesson with nonexistent ID returns null`() = runTest {
        val lesson = repository.getLesson("nonexistent")

        assertNull(lesson)
    }

    // ── getTotalLessonCount ──────────────────────────────────────────────

    @Test
    fun `getTotalLessonCount returns 1`() = runTest {
        val count = repository.getTotalLessonCount()

        assertEquals(1, count)
    }

    // ── Edge cases ──────────────────────────────────────────────────────

    @Test
    fun `getLesson with empty string returns null`() = runTest {
        assertNull(repository.getLesson(""))
    }

    @Test
    fun `getLessonsForLevel with zero returns empty list`() = runTest {
        assertEquals(emptyList<Lesson>(), repository.getLessonsForLevel(0))
    }
}
