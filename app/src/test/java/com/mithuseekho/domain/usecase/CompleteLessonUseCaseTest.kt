package com.mithuseekho.domain.usecase

import com.mithuseekho.domain.model.ChildProgress
import com.mithuseekho.domain.model.GameType
import com.mithuseekho.domain.model.Lesson
import com.mithuseekho.domain.model.LessonBatch
import com.mithuseekho.domain.model.LessonPhase
import com.mithuseekho.domain.model.LessonProgress
import com.mithuseekho.domain.model.LessonWord
import com.mithuseekho.domain.model.Sticker
import com.mithuseekho.domain.model.StickerBook
import com.mithuseekho.domain.model.WordMastery
import com.mithuseekho.domain.model.WordProgress
import com.mithuseekho.domain.repository.LessonRepository
import com.mithuseekho.domain.repository.ProgressRepository
import com.mithuseekho.domain.repository.StickerRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Tests for [CompleteLessonUseCase] — completion, sticker awarding, idempotency. */
class CompleteLessonUseCaseTest {

    private val lesson = Lesson(
        id = "colors",
        titleHindi = "रंग",
        titleEnglish = "Colors",
        levelNumber = 1,
        orderInLevel = 0,
        batches = listOf(LessonBatch(0, listOf(
            LessonWord("color_red", "लाल", "laal", "Red", "audio_laal", "img", "#FF0000")
        ))),
        gameTypes = listOf(GameType.I_SPY),
        stickerRewardId = "sticker_colors",
        iconResName = "ic"
    )

    private lateinit var lessonRepo: FakeLessonRepository
    private lateinit var progressRepo: FakeProgressRepository
    private lateinit var stickerRepo: FakeStickerRepository
    private lateinit var useCase: CompleteLessonUseCase

    @Before
    fun setUp() {
        lessonRepo = FakeLessonRepository(lesson)
        progressRepo = FakeProgressRepository()
        stickerRepo = FakeStickerRepository()
        useCase = CompleteLessonUseCase(lessonRepo, progressRepo, stickerRepo)
    }

    @Test
    fun `marks lesson completed and sets PLAY phase`() = runTest {
        useCase.invoke("colors")

        val saved = progressRepo.lessonProgress
        assertTrue(saved.isCompleted)
        assertEquals(LessonPhase.PLAY, saved.currentPhase)
    }

    @Test
    fun `awards sticker with correct id name and lesson id`() = runTest {
        val result = useCase.invoke("colors")

        assertEquals("sticker_colors", result.awardedSticker?.id)
        assertEquals("रंग", result.awardedSticker?.nameHindi)
        assertEquals("colors", result.awardedSticker?.lessonId)
        assertEquals(1, stickerRepo.awarded.size)
    }

    @Test
    fun `skips duplicate award when sticker already exists`() = runTest {
        stickerRepo.forLesson = listOf(
            Sticker("sticker_colors", "colors", "img", "रंग", isNew = false)
        )

        val result = useCase.invoke("colors")

        assertEquals(0, stickerRepo.awarded.size)
        assertEquals("sticker_colors", result.awardedSticker?.id)
    }

    @Test
    fun `invalid lesson id returns null and does not persist`() = runTest {
        lessonRepo.override = null

        val result = useCase.invoke("missing")

        assertNull(result.awardedSticker)
        assertEquals(0, stickerRepo.awarded.size)
    }

    @Test
    fun `is idempotent across repeated invocations`() = runTest {
        useCase.invoke("colors")
        useCase.invoke("colors")

        assertEquals(1, stickerRepo.awarded.size)
    }

    // Fakes ─────────────────────────────────────────────────────────────

    private class FakeLessonRepository(defaultLesson: Lesson) : LessonRepository {
        var override: Lesson? = defaultLesson
        override suspend fun getLessonsForLevel(levelNumber: Int) = listOfNotNull(override)
        override suspend fun getLesson(lessonId: String) = override
        override suspend fun getTotalLessonCount(): Int = 1
    }

    private class FakeProgressRepository : ProgressRepository {
        var lessonProgress: LessonProgress = LessonProgress("colors")
        override suspend fun getLessonProgress(lessonId: String) = lessonProgress
        override suspend fun saveLessonProgress(progress: LessonProgress) {
            lessonProgress = progress
        }

        override suspend fun getWordProgress(wordId: String, lessonId: String) =
            WordProgress(wordId, lessonId)

        override suspend fun getWordProgressForLesson(lessonId: String) = emptyList<WordProgress>()
        override suspend fun saveWordProgress(progress: WordProgress) {}
        override suspend fun getChildProgress() = ChildProgress()
        override suspend fun getWordsByMastery(mastery: WordMastery) = emptyList<WordProgress>()
    }

    private class FakeStickerRepository : StickerRepository {
        val awarded = mutableListOf<Sticker>()
        var forLesson: List<Sticker> = emptyList()

        override suspend fun getAllStickers() = awarded.toList()
        override suspend fun getStickersForLesson(lessonId: String) = forLesson
        override suspend fun awardSticker(sticker: Sticker) {
            awarded += sticker
            // Simulate DB — subsequent lookups see the new sticker so
            // idempotency works on repeat invocations
            forLesson = forLesson + sticker
        }
        override suspend fun markStickerSeen(stickerId: String) {}
        override suspend fun getStickerBook() = StickerBook(stickers = awarded, totalSlots = 6)
    }
}
