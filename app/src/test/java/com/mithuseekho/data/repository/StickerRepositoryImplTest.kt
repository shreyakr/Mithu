package com.mithuseekho.data.repository

import com.mithuseekho.domain.model.Sticker
import com.mithuseekho.domain.model.StickerBook
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [StickerRepositoryImpl].
 *
 * Uses [FakeStickerDao] (defined in ProgressRepositoryImplTest.kt) to verify
 * repository behavior in isolation from Room.
 */
class StickerRepositoryImplTest {

    private lateinit var fakeStickerDao: FakeStickerDao
    private lateinit var repository: StickerRepositoryImpl

    @Before
    fun setUp() {
        fakeStickerDao = FakeStickerDao()
        repository = StickerRepositoryImpl(fakeStickerDao)
    }

    // ── getAllStickers ────────────────────────────────────────────────────

    @Test
    fun `getAllStickers returns empty list initially`() = runTest {
        val stickers = repository.getAllStickers()

        assertTrue(stickers.isEmpty())
    }

    @Test
    fun `awardSticker then getAllStickers returns awarded sticker`() = runTest {
        val sticker = Sticker(
            id = "sticker_star",
            lessonId = "lesson_1",
            imageResName = "ic_sticker_star",
            nameHindi = "तारा",
            isNew = true
        )

        repository.awardSticker(sticker)
        val stickers = repository.getAllStickers()

        assertEquals(1, stickers.size)
        assertEquals(sticker, stickers.first())
    }

    @Test
    fun `awarding multiple stickers returns all of them`() = runTest {
        val sticker1 = Sticker("s1", "lesson_1", "ic_star", "तारा", true)
        val sticker2 = Sticker("s2", "lesson_2", "ic_heart", "दिल", true)
        val sticker3 = Sticker("s3", "lesson_3", "ic_moon", "चाँद", true)

        repository.awardSticker(sticker1)
        repository.awardSticker(sticker2)
        repository.awardSticker(sticker3)

        val stickers = repository.getAllStickers()

        assertEquals(3, stickers.size)
    }

    // ── getStickersForLesson ─────────────────────────────────────────────

    @Test
    fun `getStickersForLesson returns empty when no stickers for that lesson`() = runTest {
        repository.awardSticker(Sticker("s1", "lesson_1", "ic_star", "तारा", true))

        val stickers = repository.getStickersForLesson("lesson_2")

        assertTrue(stickers.isEmpty())
    }

    @Test
    fun `getStickersForLesson filters by lessonId`() = runTest {
        repository.awardSticker(Sticker("s1", "lesson_1", "ic_star", "तारा", true))
        repository.awardSticker(Sticker("s2", "lesson_2", "ic_heart", "दिल", true))
        repository.awardSticker(Sticker("s3", "lesson_1", "ic_moon", "चाँद", true))

        val lesson1Stickers = repository.getStickersForLesson("lesson_1")

        assertEquals(2, lesson1Stickers.size)
        assertTrue(lesson1Stickers.all { it.lessonId == "lesson_1" })
    }

    // ── markStickerSeen ──────────────────────────────────────────────────

    @Test
    fun `markStickerSeen sets isNew to false`() = runTest {
        val sticker = Sticker("s1", "lesson_1", "ic_star", "तारा", isNew = true)
        repository.awardSticker(sticker)

        repository.markStickerSeen("s1")

        val stickers = repository.getAllStickers()
        assertEquals(1, stickers.size)
        assertFalse(stickers.first().isNew)
    }

    @Test
    fun `markStickerSeen does not affect other stickers`() = runTest {
        repository.awardSticker(Sticker("s1", "lesson_1", "ic_star", "तारा", isNew = true))
        repository.awardSticker(Sticker("s2", "lesson_2", "ic_heart", "दिल", isNew = true))

        repository.markStickerSeen("s1")

        val stickers = repository.getAllStickers()
        val s1 = stickers.find { it.id == "s1" }!!
        val s2 = stickers.find { it.id == "s2" }!!

        assertFalse(s1.isNew)
        assertTrue(s2.isNew)
    }

    @Test
    fun `markStickerSeen for nonexistent sticker does not throw`() = runTest {
        // Should be a no-op, not an error
        repository.markStickerSeen("nonexistent")

        assertTrue(repository.getAllStickers().isEmpty())
    }

    // ── getStickerBook ───────────────────────────────────────────────────

    @Test
    fun `getStickerBook returns empty book initially`() = runTest {
        val book = repository.getStickerBook()

        assertTrue(book.stickers.isEmpty())
        assertEquals(0, book.earnedCount)
        assertEquals(6, book.totalSlots)
        assertTrue(book.isEmpty)
    }

    @Test
    fun `getStickerBook returns correct structure with earned stickers`() = runTest {
        repository.awardSticker(Sticker("s1", "lesson_1", "ic_star", "तारा", true))
        repository.awardSticker(Sticker("s2", "lesson_2", "ic_heart", "दिल", true))

        val book = repository.getStickerBook()

        assertEquals(2, book.stickers.size)
        assertEquals(2, book.earnedCount)
        assertEquals(6, book.totalSlots)
        assertFalse(book.isEmpty)
    }

    @Test
    fun `getStickerBook totalSlots is always TOTAL_STICKER_SLOTS`() = runTest {
        // Even with many stickers, totalSlots stays fixed
        repeat(5) { i ->
            repository.awardSticker(
                Sticker("s$i", "lesson_$i", "ic_$i", "sticker_$i", true)
            )
        }

        val book = repository.getStickerBook()

        assertEquals(5, book.earnedCount)
        assertEquals(StickerRepositoryImpl.TOTAL_STICKER_SLOTS, book.totalSlots)
    }
}
