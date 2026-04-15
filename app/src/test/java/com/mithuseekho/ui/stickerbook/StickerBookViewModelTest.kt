package com.mithuseekho.ui.stickerbook

import com.mithuseekho.domain.model.Sticker
import com.mithuseekho.domain.model.StickerBook
import com.mithuseekho.domain.repository.StickerRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StickerBookViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var repo: FakeStickerRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repo = FakeStickerRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads stickers on init`() = runTest {
        repo.book = StickerBook(stickers = listOf(sticker("s1", isNew = false)), totalSlots = 6)
        val vm = StickerBookViewModel(repo)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isLoading)
        assertEquals(1, vm.uiState.value.book.stickers.size)
    }

    @Test
    fun `empty book renders with zero earned stickers`() = runTest {
        val vm = StickerBookViewModel(repo)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.book.isEmpty)
    }

    @Test
    fun `new stickers are marked seen after first load`() = runTest {
        repo.book = StickerBook(
            stickers = listOf(sticker("s1", isNew = true), sticker("s2", isNew = false)),
            totalSlots = 6
        )
        StickerBookViewModel(repo)
        advanceUntilIdle()

        assertEquals(listOf("s1"), repo.markedSeen)
    }

    @Test
    fun `non-new stickers are not marked seen`() = runTest {
        repo.book = StickerBook(
            stickers = listOf(sticker("s1", isNew = false)),
            totalSlots = 6
        )
        StickerBookViewModel(repo)
        advanceUntilIdle()

        assertTrue(repo.markedSeen.isEmpty())
    }

    private fun sticker(id: String, isNew: Boolean) = Sticker(
        id = id, lessonId = id, imageResName = "img", nameHindi = id, isNew = isNew
    )

    private class FakeStickerRepository : StickerRepository {
        var book: StickerBook = StickerBook()
        val markedSeen = mutableListOf<String>()
        override suspend fun getAllStickers() = book.stickers
        override suspend fun getStickersForLesson(lessonId: String) =
            book.stickers.filter { it.lessonId == lessonId }
        override suspend fun awardSticker(sticker: Sticker) {}
        override suspend fun markStickerSeen(stickerId: String) { markedSeen += stickerId }
        override suspend fun getStickerBook() = book
    }
}
