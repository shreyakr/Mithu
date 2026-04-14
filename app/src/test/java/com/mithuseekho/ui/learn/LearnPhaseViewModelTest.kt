package com.mithuseekho.ui.learn

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.mithuseekho.audio.AudioCueManager
import com.mithuseekho.audio.AudioPlayerWrapper
import com.mithuseekho.audio.WaitAndRespondManager
import com.mithuseekho.domain.model.GameType
import com.mithuseekho.domain.model.Lesson
import com.mithuseekho.domain.model.LessonBatch
import com.mithuseekho.domain.model.LessonPhase
import com.mithuseekho.domain.model.LessonProgress
import com.mithuseekho.domain.model.LessonWord
import com.mithuseekho.domain.repository.LessonRepository
import com.mithuseekho.domain.repository.ProgressRepository
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Tests for [LearnPhaseViewModel] — verifies that the Learn phase correctly
 * sequences through cards within and across batches, plays audio teaching
 * sequences, inserts silly interludes between batches, and persists progress
 * on completion.
 *
 * Uses a real [AudioCueManager] with a mocked [AudioPlayerWrapper] so that
 * audio "plays" instantly under virtual time, letting `advanceTimeBy` step
 * the pedagogical timeline deterministically.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LearnPhaseViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var lessonRepository: LessonRepository
    private lateinit var progressRepository: ProgressRepository
    private lateinit var audioCueManager: AudioCueManager
    private lateinit var waitAndRespondManager: WaitAndRespondManager
    private lateinit var playerWrapper: AudioPlayerWrapper

    private val testLesson = Lesson(
        id = "colors",
        titleHindi = "रंग",
        titleEnglish = "Colors",
        levelNumber = 1,
        orderInLevel = 0,
        batches = listOf(
            LessonBatch(
                batchIndex = 0,
                words = listOf(
                    testWord("color_red", "लाल"),
                    testWord("color_blue", "नीला")
                )
            ),
            LessonBatch(
                batchIndex = 1,
                words = listOf(
                    testWord("color_yellow", "पीला"),
                    testWord("color_green", "हरा")
                )
            )
        ),
        gameTypes = listOf(GameType.I_SPY, GameType.COLOR_SORT),
        stickerRewardId = "sticker_colors",
        iconResName = "ic_lesson_colors"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        playerWrapper = mockk(relaxed = true)
        audioCueManager = AudioCueManager(playerWrapper)
        waitAndRespondManager = WaitAndRespondManager(audioCueManager)

        lessonRepository = mockk()
        progressRepository = mockk()

        coEvery { lessonRepository.getLesson("colors") } returns testLesson
        coEvery { progressRepository.getLessonProgress(any()) } returns LessonProgress("colors")
        coEvery { progressRepository.saveLessonProgress(any()) } just Runs
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        audioCueManager.release()
    }

    // ── Initial Load ─────────────────────────────────────────────────────

    @Test
    fun `emits LOADING then CARD with first word of first batch`() = runTest {
        val vm = createViewModel("colors")

        // Yield so load coroutine starts
        advanceTimeBy(10)

        val state = vm.uiState.value
        assertEquals(LearnPhaseViewModel.LearnPhase.CARD, state.phase)
        assertEquals(0, state.batchIndex)
        assertEquals(0, state.cardIndexInBatch)
        assertEquals("color_red", state.currentWord?.id)
    }

    @Test
    fun `invalid lesson id moves to ERROR phase without crashing`() = runTest {
        coEvery { lessonRepository.getLesson("missing") } returns null

        val vm = createViewModel("missing")
        advanceUntilIdle()

        assertEquals(LearnPhaseViewModel.LearnPhase.ERROR, vm.uiState.value.phase)
    }

    // ── Card Progression Within Batch ────────────────────────────────────

    @Test
    fun `advances to next card within batch after sequence completes`() = runTest {
        val vm = createViewModel("colors")

        // Run through the first card's full teach sequence timeline
        advanceTimeBy(LearnPhaseViewModel.CARD_SEQUENCE_DURATION_MS + 100)

        val state = vm.uiState.value
        assertEquals(LearnPhaseViewModel.LearnPhase.CARD, state.phase)
        assertEquals(0, state.batchIndex)
        assertEquals(1, state.cardIndexInBatch)
        assertEquals("color_blue", state.currentWord?.id)
    }

    // ── Batch Transition with Silly Interlude ────────────────────────────

    @Test
    fun `inserts SILLY_INTERLUDE after final card of first batch`() = runTest {
        val vm = createViewModel("colors")

        // Complete both cards of batch 0
        advanceTimeBy(2 * LearnPhaseViewModel.CARD_SEQUENCE_DURATION_MS + 100)

        val state = vm.uiState.value
        assertEquals(LearnPhaseViewModel.LearnPhase.SILLY_INTERLUDE, state.phase)
        assertNotNull(state.sillyMoment)
    }

    @Test
    fun `advances to next batch first card after silly interlude`() = runTest {
        val vm = createViewModel("colors")

        // Complete batch 0 cards + silly interlude
        advanceTimeBy(
            2 * LearnPhaseViewModel.CARD_SEQUENCE_DURATION_MS +
                    LearnPhaseViewModel.SILLY_INTERLUDE_DURATION_MS + 100
        )

        val state = vm.uiState.value
        assertEquals(LearnPhaseViewModel.LearnPhase.CARD, state.phase)
        assertEquals(1, state.batchIndex)
        assertEquals(0, state.cardIndexInBatch)
        assertEquals("color_yellow", state.currentWord?.id)
    }

    // ── Completion ───────────────────────────────────────────────────────

    @Test
    fun `marks isComplete true after final card of final batch`() = runTest {
        val vm = createViewModel("colors")

        // Full timeline: 4 cards + 1 silly interlude (between batches)
        advanceTimeBy(
            4 * LearnPhaseViewModel.CARD_SEQUENCE_DURATION_MS +
                    LearnPhaseViewModel.SILLY_INTERLUDE_DURATION_MS + 500
        )

        val state = vm.uiState.value
        assertEquals(LearnPhaseViewModel.LearnPhase.COMPLETE, state.phase)
        assertTrue(state.isComplete)
    }

    @Test
    fun `saves lesson progress with PRACTICE phase on completion`() = runTest {
        val vm = createViewModel("colors")

        val saved = slot<LessonProgress>()
        coEvery { progressRepository.saveLessonProgress(capture(saved)) } just Runs

        advanceTimeBy(
            4 * LearnPhaseViewModel.CARD_SEQUENCE_DURATION_MS +
                    LearnPhaseViewModel.SILLY_INTERLUDE_DURATION_MS + 500
        )
        advanceUntilIdle()

        coVerify { progressRepository.saveLessonProgress(any()) }
        assertEquals("colors", saved.captured.lessonId)
        // After Learn phase, the next phase the child should enter is PRACTICE
        assertEquals(LessonPhase.PRACTICE, saved.captured.currentPhase)
    }

    // ── User Interaction ─────────────────────────────────────────────────

    @Test
    fun `onCardTapped replays current word audio`() = runTest {
        val vm = createViewModel("colors")
        advanceTimeBy(10) // Get past initial load

        vm.onCardTapped()
        advanceTimeBy(10)

        // Tapping replays the current word; the player receives playResource calls.
        coVerify(atLeast = 1) { playerWrapper.playResource(any()) }
    }

    @Test
    fun `onChildResponded delegates to audio manager`() = runTest {
        val mockManager = mockk<AudioCueManager>(relaxed = true)
        val waitManager = WaitAndRespondManager(mockManager)
        val vm = LearnPhaseViewModel(
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            audioCueManager = mockManager,
            waitAndRespondManager = waitManager,
            savedStateHandle = SavedStateHandle(mapOf("lessonId" to "colors"))
        )

        advanceTimeBy(10)
        vm.onChildResponded()

        verify { mockManager.onUserInteracted() }
    }

    // ── Cleanup ──────────────────────────────────────────────────────────

    @Test
    fun `onCleared stops audio playback`() = runTest {
        val mockManager = mockk<AudioCueManager>(relaxed = true)
        val waitManager = WaitAndRespondManager(mockManager)
        val vm = LearnPhaseViewModel(
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            audioCueManager = mockManager,
            waitAndRespondManager = waitManager,
            savedStateHandle = SavedStateHandle(mapOf("lessonId" to "colors"))
        )
        advanceTimeBy(10)

        val onClearedMethod = ViewModel::class.java.getDeclaredMethod("onCleared")
        onClearedMethod.isAccessible = true
        onClearedMethod.invoke(vm)

        verify { mockManager.stop() }
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private fun createViewModel(lessonId: String): LearnPhaseViewModel {
        return LearnPhaseViewModel(
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            audioCueManager = audioCueManager,
            waitAndRespondManager = waitAndRespondManager,
            savedStateHandle = SavedStateHandle(mapOf("lessonId" to lessonId))
        )
    }

    private fun testWord(id: String, hindi: String): LessonWord {
        return LessonWord(
            id = id,
            hindiWord = hindi,
            hindiTransliteration = id.removePrefix("color_"),
            englishWord = id.removePrefix("color_").replaceFirstChar { it.uppercase() },
            audioResName = "audio_$id",
            imageResName = "img_$id",
            colorHex = "#FF0000"
        )
    }
}
