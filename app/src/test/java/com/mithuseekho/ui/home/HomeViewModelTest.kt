package com.mithuseekho.ui.home

import com.mithuseekho.domain.model.ChildProgress
import com.mithuseekho.domain.model.GameType
import com.mithuseekho.domain.model.Lesson
import com.mithuseekho.domain.model.LessonBatch
import com.mithuseekho.domain.model.LessonWord
import com.mithuseekho.domain.model.MithuMood
import com.mithuseekho.domain.model.Sticker
import com.mithuseekho.domain.model.StickerBook
import com.mithuseekho.domain.model.LessonProgress
import com.mithuseekho.domain.model.WordMastery
import com.mithuseekho.domain.model.WordProgress
import com.mithuseekho.domain.repository.LessonRepository
import com.mithuseekho.domain.repository.ProgressRepository
import com.mithuseekho.domain.repository.StickerRepository
import com.mithuseekho.ui.components.LessonNodeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.advanceTimeBy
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
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    // -- Fake repositories -------------------------------------------------------

    private val testLessons = listOf(
        createTestLesson("colors", "रंग", orderInLevel = 0),
        createTestLesson("animals", "जानवर", orderInLevel = 1),
        createTestLesson("fruits", "फल", orderInLevel = 2)
    )

    private var fakeChildProgress = ChildProgress()
    private var fakeStickerBook = StickerBook()

    private val fakeLessonRepository = object : LessonRepository {
        override suspend fun getLessonsForLevel(levelNumber: Int): List<Lesson> = testLessons
        override suspend fun getLesson(lessonId: String): Lesson? =
            testLessons.find { it.id == lessonId }
        override suspend fun getTotalLessonCount(): Int = testLessons.size
    }

    private val fakeProgressRepository = object : ProgressRepository {
        override suspend fun getLessonProgress(lessonId: String): LessonProgress =
            LessonProgress(lessonId = lessonId)
        override suspend fun saveLessonProgress(progress: LessonProgress) {}
        override suspend fun getWordProgress(wordId: String, lessonId: String): WordProgress =
            WordProgress(wordId = wordId, lessonId = lessonId)
        override suspend fun getWordProgressForLesson(lessonId: String): List<WordProgress> =
            emptyList()
        override suspend fun saveWordProgress(progress: WordProgress) {}
        override suspend fun getChildProgress(): ChildProgress = fakeChildProgress
        override suspend fun getWordsByMastery(mastery: WordMastery): List<WordProgress> =
            emptyList()
    }

    private val fakeStickerRepository = object : StickerRepository {
        override suspend fun getAllStickers(): List<Sticker> = emptyList()
        override suspend fun getStickersForLesson(lessonId: String): List<Sticker> = emptyList()
        override suspend fun awardSticker(sticker: Sticker) {}
        override suspend fun markStickerSeen(stickerId: String) {}
        override suspend fun getStickerBook(): StickerBook = fakeStickerBook
    }

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        fakeChildProgress = ChildProgress()
        fakeStickerBook = StickerBook()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): HomeViewModel {
        return HomeViewModel(
            lessonRepository = fakeLessonRepository,
            progressRepository = fakeProgressRepository,
            stickerRepository = fakeStickerRepository
        )
    }

    // -- Data loading tests -------------------------------------------------------

    @Test
    fun `initial state is loading`() = runTest {
        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `loadHomeData sets first lesson as CURRENT when no progress exists`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(3, state.lessonNodes.size)
        assertEquals(LessonNodeState.CURRENT, state.lessonNodes[0].state)
        assertEquals(LessonNodeState.LOCKED, state.lessonNodes[1].state)
        assertEquals(LessonNodeState.LOCKED, state.lessonNodes[2].state)
    }

    @Test
    fun `loadHomeData marks completed lessons and unlocks next`() = runTest {
        fakeChildProgress = ChildProgress(completedLessonIds = setOf("colors"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(LessonNodeState.COMPLETED, state.lessonNodes[0].state)
        assertEquals(LessonNodeState.CURRENT, state.lessonNodes[1].state)
        assertEquals(LessonNodeState.LOCKED, state.lessonNodes[2].state)
    }

    @Test
    fun `loadHomeData uses Hindi title for node labels`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals("रंग", viewModel.uiState.value.lessonNodes[0].title)
        assertEquals("जानवर", viewModel.uiState.value.lessonNodes[1].title)
    }

    @Test
    fun `loadHomeData sets totalStickers from sticker book`() = runTest {
        val earnedStickers = listOf(
            Sticker("s1", "colors", "img_s1", "स्टिकर", isNew = false),
            Sticker("s2", "animals", "img_s2", "स्टिकर", isNew = true)
        )
        fakeStickerBook = StickerBook(stickers = earnedStickers, totalSlots = 6)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.totalStickers)
        assertEquals(6, viewModel.uiState.value.totalStickerSlots)
    }

    @Test
    fun `loadHomeData sets mood to HAPPY after loading`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(MithuMood.HAPPY, viewModel.uiState.value.mithuMood)
    }

    // -- Parent gate tests --------------------------------------------------------

    @Test
    fun `onParentGateRequested sets showParentGate to true`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onParentGateRequested()

        assertTrue(viewModel.uiState.value.showParentGate)
    }

    @Test
    fun `onParentGateDismissed sets showParentGate to false`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onParentGateRequested()
        assertTrue(viewModel.uiState.value.showParentGate)

        viewModel.onParentGateDismissed()
        assertFalse(viewModel.uiState.value.showParentGate)
    }

    // -- Mithu interaction tests --------------------------------------------------

    @Test
    fun `onMithuTapped changes mood to EXCITED`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onMithuTapped()

        assertEquals(MithuMood.EXCITED, viewModel.uiState.value.mithuMood)
    }

    @Test
    fun `onMithuTapped mood reverts to HAPPY after delay`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onMithuTapped()
        assertEquals(MithuMood.EXCITED, viewModel.uiState.value.mithuMood)

        advanceTimeBy(HomeViewModel.MITHU_REACTION_DURATION_MS + 100)

        assertEquals(MithuMood.HAPPY, viewModel.uiState.value.mithuMood)
    }

    @Test
    fun `onLockedLessonTapped changes mood to ENCOURAGING`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onLockedLessonTapped()

        assertEquals(MithuMood.ENCOURAGING, viewModel.uiState.value.mithuMood)
    }

    @Test
    fun `onLockedLessonTapped mood reverts to HAPPY after delay`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onLockedLessonTapped()
        assertEquals(MithuMood.ENCOURAGING, viewModel.uiState.value.mithuMood)

        advanceTimeBy(HomeViewModel.MITHU_REACTION_DURATION_MS + 100)

        assertEquals(MithuMood.HAPPY, viewModel.uiState.value.mithuMood)
    }

    // -- Edge case tests ----------------------------------------------------------

    @Test
    fun `all lessons completed shows all as COMPLETED`() = runTest {
        fakeChildProgress = ChildProgress(
            completedLessonIds = setOf("colors", "animals", "fruits")
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.lessonNodes.all { it.state == LessonNodeState.COMPLETED })
    }

    // -- Test helpers -------------------------------------------------------------

    companion object {
        /**
         * Creates a minimal test lesson with a single word in a single batch.
         * Reduces boilerplate in tests that don't care about lesson content.
         */
        fun createTestLesson(
            id: String,
            titleHindi: String,
            orderInLevel: Int
        ): Lesson = Lesson(
            id = id,
            titleHindi = titleHindi,
            titleEnglish = id.replaceFirstChar { it.uppercase() },
            levelNumber = 1,
            orderInLevel = orderInLevel,
            batches = listOf(
                LessonBatch(
                    batchIndex = 0,
                    words = listOf(
                        LessonWord(
                            id = "${id}_word1",
                            hindiWord = "शब्द",
                            hindiTransliteration = "shabd",
                            englishWord = "Word",
                            audioResName = "audio_${id}_word1",
                            imageResName = "img_${id}_word1"
                        )
                    )
                )
            ),
            gameTypes = listOf(GameType.I_SPY),
            stickerRewardId = "sticker_$id",
            iconResName = "ic_$id"
        )
    }
}
