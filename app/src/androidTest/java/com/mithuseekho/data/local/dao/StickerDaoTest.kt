package com.mithuseekho.data.local.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mithuseekho.data.local.MithuDatabase
import com.mithuseekho.data.local.entity.StickerEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StickerDaoTest {

    private lateinit var database: MithuDatabase
    private lateinit var stickerDao: StickerDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            MithuDatabase::class.java
        ).allowMainThreadQueries().build()

        stickerDao = database.stickerDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertAndGetAllStickers() = runBlocking {
        val sticker = createStickerEntity("sticker_1", "lesson_1")

        stickerDao.insertSticker(sticker)
        val results = stickerDao.getAllStickers()

        assertEquals(1, results.size)
        assertEquals(sticker, results.first())
    }

    @Test
    fun getAllStickers_returnsEmptyWhenNoStickers() = runBlocking {
        val results = stickerDao.getAllStickers()

        assertTrue(results.isEmpty())
    }

    @Test
    fun insertSticker_replacesOnConflict() = runBlocking {
        val original = createStickerEntity("sticker_1", "lesson_1", nameHindi = "तोता")
        stickerDao.insertSticker(original)

        val updated = original.copy(nameHindi = "मोर")
        stickerDao.insertSticker(updated)

        val results = stickerDao.getAllStickers()
        assertEquals(1, results.size)
        assertEquals("मोर", results.first().nameHindi)
    }

    @Test
    fun getStickersForLesson_filtersCorrectly() = runBlocking {
        stickerDao.insertSticker(createStickerEntity("sticker_1", "lesson_1"))
        stickerDao.insertSticker(createStickerEntity("sticker_2", "lesson_1"))
        stickerDao.insertSticker(createStickerEntity("sticker_3", "lesson_2"))

        val lesson1Stickers = stickerDao.getStickersForLesson("lesson_1")

        assertEquals(2, lesson1Stickers.size)
        assertTrue(lesson1Stickers.all { it.lessonId == "lesson_1" })
    }

    @Test
    fun getStickersForLesson_returnsEmptyForUnknownLesson() = runBlocking {
        stickerDao.insertSticker(createStickerEntity("sticker_1", "lesson_1"))

        val results = stickerDao.getStickersForLesson("unknown_lesson")

        assertTrue(results.isEmpty())
    }

    @Test
    fun markStickerSeen_setsIsNewToFalse() = runBlocking {
        val sticker = createStickerEntity("sticker_1", "lesson_1", isNew = true)
        stickerDao.insertSticker(sticker)

        stickerDao.markStickerSeen("sticker_1")

        val result = stickerDao.getAllStickers().first()
        assertFalse(result.isNew)
    }

    @Test
    fun markStickerSeen_doesNotAffectOtherStickers() = runBlocking {
        stickerDao.insertSticker(createStickerEntity("sticker_1", "lesson_1", isNew = true))
        stickerDao.insertSticker(createStickerEntity("sticker_2", "lesson_1", isNew = true))

        stickerDao.markStickerSeen("sticker_1")

        val stickers = stickerDao.getAllStickers()
        val sticker1 = stickers.first { it.id == "sticker_1" }
        val sticker2 = stickers.first { it.id == "sticker_2" }
        assertFalse(sticker1.isNew)
        assertTrue(sticker2.isNew)
    }

    @Test
    fun getStickerCount_returnsCorrectCount() = runBlocking {
        assertEquals(0, stickerDao.getStickerCount())

        stickerDao.insertSticker(createStickerEntity("sticker_1", "lesson_1"))
        assertEquals(1, stickerDao.getStickerCount())

        stickerDao.insertSticker(createStickerEntity("sticker_2", "lesson_1"))
        assertEquals(2, stickerDao.getStickerCount())
    }

    @Test
    fun getStickerCount_doesNotDoubleCountOnReplace() = runBlocking {
        stickerDao.insertSticker(createStickerEntity("sticker_1", "lesson_1"))
        stickerDao.insertSticker(createStickerEntity("sticker_1", "lesson_1", nameHindi = "updated"))

        assertEquals(1, stickerDao.getStickerCount())
    }

    @Test
    fun deleteAllStickers_removesAllRecords() = runBlocking {
        stickerDao.insertSticker(createStickerEntity("sticker_1", "lesson_1"))
        stickerDao.insertSticker(createStickerEntity("sticker_2", "lesson_2"))

        stickerDao.deleteAllStickers()

        assertTrue(stickerDao.getAllStickers().isEmpty())
        assertEquals(0, stickerDao.getStickerCount())
    }

    // ── Helpers ─────────────────────────────────────────────────────────

    private fun createStickerEntity(
        id: String,
        lessonId: String,
        nameHindi: String = "तोता",
        isNew: Boolean = true
    ) = StickerEntity(
        id = id,
        lessonId = lessonId,
        imageResName = "ic_sticker_$id",
        nameHindi = nameHindi,
        isNew = isNew
    )
}
