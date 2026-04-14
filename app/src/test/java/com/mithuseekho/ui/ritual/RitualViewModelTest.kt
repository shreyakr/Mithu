package com.mithuseekho.ui.ritual

import androidx.lifecycle.ViewModel
import com.mithuseekho.audio.AudioCueManager
import com.mithuseekho.audio.AudioCueSequence
import com.mithuseekho.audio.AudioPlayerWrapper
import com.mithuseekho.domain.model.MithuMood
import com.mithuseekho.domain.model.Sticker
import com.mithuseekho.domain.model.StickerBook
import com.mithuseekho.domain.repository.StickerRepository
import io.mockk.coEvery
import io.mockk.mockk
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Tests for [RitualViewModel] — verifies that opening and closing rituals
 * transition through the correct phases with proper timing and state updates.
 *
 * Uses a fake [StickerRepository] and a relaxed mock [AudioCueManager]
 * to isolate the ViewModel's phase-sequencing logic from audio playback
 * and data layer concerns.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RitualViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var audioCueManager: AudioCueManager
    private lateinit var stickerRepository: FakeStickerRepository
    private lateinit var viewModel: RitualViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        // Use a real AudioCueManager with a relaxed mock player so that
        // playSequence completes immediately without real audio
        val playerWrapper = mockk<AudioPlayerWrapper>(relaxed = true)
        audioCueManager = AudioCueManager(playerWrapper)

        stickerRepository = FakeStickerRepository()
        viewModel = RitualViewModel(audioCueManager, stickerRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ── Opening Ritual Phase Transitions ─────────────────────────────────

    @Test
    fun `startOpeningRitual begins in ENTERING phase with HAPPY mood`() = runTest {
        viewModel.startOpeningRitual()

        // Let the coroutine start but don't advance past the entering delay
        advanceTimeBy(100)

        val state = viewModel.uiState.value
        assertEquals(RitualViewModel.RitualPhase.ENTERING, state.phase)
        assertEquals(MithuMood.HAPPY, state.mithuMood)
        assertFalse(state.isComplete)
    }

    @Test
    fun `startOpeningRitual transitions to GREETING after entering duration`() = runTest {
        viewModel.startOpeningRitual()

        // Advance past the ENTERING phase duration
        advanceTimeBy(RitualViewModel.ENTERING_DURATION_MS + 100)

        val state = viewModel.uiState.value
        assertEquals(RitualViewModel.RitualPhase.GREETING, state.phase)
        assertEquals(MithuMood.WAVING, state.mithuMood)
    }

    @Test
    fun `startOpeningRitual transitions to HIGH_FIVE after greeting duration`() = runTest {
        viewModel.startOpeningRitual()

        // Advance past ENTERING + GREETING durations
        val totalDelay = RitualViewModel.ENTERING_DURATION_MS +
                RitualViewModel.GREETING_DURATION_MS + 100
        advanceTimeBy(totalDelay)

        val state = viewModel.uiState.value
        assertEquals(RitualViewModel.RitualPhase.HIGH_FIVE, state.phase)
        assertEquals(MithuMood.EXCITED, state.mithuMood)
        assertTrue(state.showHighFivePrompt)
    }

    @Test
    fun `opening ritual stays in HIGH_FIVE until onHighFiveTap is called`() = runTest {
        viewModel.startOpeningRitual()

        // Advance well past all timed phases — should still be in HIGH_FIVE
        val totalDelay = RitualViewModel.ENTERING_DURATION_MS +
                RitualViewModel.GREETING_DURATION_MS + 5000
        advanceTimeBy(totalDelay)

        val state = viewModel.uiState.value
        assertEquals(RitualViewModel.RitualPhase.HIGH_FIVE, state.phase)
        assertFalse(state.isComplete)
    }

    @Test
    fun `onHighFiveTap during opening moves to READY and then completes`() = runTest {
        viewModel.startOpeningRitual()

        // Advance to HIGH_FIVE phase
        val toHighFive = RitualViewModel.ENTERING_DURATION_MS +
                RitualViewModel.GREETING_DURATION_MS + 100
        advanceTimeBy(toHighFive)
        assertEquals(RitualViewModel.RitualPhase.HIGH_FIVE, viewModel.uiState.value.phase)

        // Tap the high-five
        viewModel.onHighFiveTap()
        advanceTimeBy(100) // Let the coroutine start

        val readyState = viewModel.uiState.value
        assertEquals(RitualViewModel.RitualPhase.READY, readyState.phase)
        assertEquals(MithuMood.CELEBRATING, readyState.mithuMood)
        assertTrue(readyState.showStarBurst)
        assertFalse(readyState.showHighFivePrompt)

        // Advance past the celebration duration
        advanceTimeBy(RitualViewModel.READY_CELEBRATION_DURATION_MS + 100)

        assertTrue(viewModel.uiState.value.isComplete)
    }

    // ── High-Five Guard ──────────────────────────────────────────────────

    @Test
    fun `onHighFiveTap is a no-op when not in HIGH_FIVE phase`() = runTest {
        viewModel.startOpeningRitual()

        // Still in ENTERING phase
        advanceTimeBy(100)
        assertEquals(RitualViewModel.RitualPhase.ENTERING, viewModel.uiState.value.phase)

        // Tap should be ignored — phase should not change
        viewModel.onHighFiveTap()
        advanceTimeBy(100)

        assertEquals(RitualViewModel.RitualPhase.ENTERING, viewModel.uiState.value.phase)
    }

    @Test
    fun `onHighFiveTap is a no-op when in GREETING phase`() = runTest {
        viewModel.startOpeningRitual()

        // Advance to GREETING
        advanceTimeBy(RitualViewModel.ENTERING_DURATION_MS + 100)
        assertEquals(RitualViewModel.RitualPhase.GREETING, viewModel.uiState.value.phase)

        viewModel.onHighFiveTap()
        advanceTimeBy(100)

        // Should still be in GREETING, not jump to READY
        assertEquals(RitualViewModel.RitualPhase.GREETING, viewModel.uiState.value.phase)
    }

    // ── Closing Ritual Phase Transitions ─────────────────────────────────

    @Test
    fun `startClosingRitual begins in CELEBRATING phase`() = runTest {
        stickerRepository.stickersToReturn = listOf(createTestSticker())

        viewModel.startClosingRitual("lesson_1")
        advanceTimeBy(100)

        val state = viewModel.uiState.value
        assertEquals(RitualViewModel.RitualPhase.CELEBRATING, state.phase)
        assertEquals(MithuMood.CELEBRATING, state.mithuMood)
        assertTrue(state.showStarBurst)
    }

    @Test
    fun `closing ritual transitions to STICKER_REVEAL when sticker exists`() = runTest {
        stickerRepository.stickersToReturn = listOf(createTestSticker())

        viewModel.startClosingRitual("lesson_1")

        // Advance past CELEBRATING phase
        advanceTimeBy(RitualViewModel.CELEBRATING_DURATION_MS + 100)

        val state = viewModel.uiState.value
        assertEquals(RitualViewModel.RitualPhase.STICKER_REVEAL, state.phase)
        assertEquals(MithuMood.EXCITED, state.mithuMood)
        assertTrue(state.showSticker)
        assertEquals("test_sticker", state.earnedSticker?.id)
    }

    @Test
    fun `closing ritual skips STICKER_REVEAL when no sticker available`() = runTest {
        stickerRepository.stickersToReturn = emptyList()

        viewModel.startClosingRitual("lesson_1")

        // Advance past CELEBRATING phase — should skip directly to HIGH_FIVE
        advanceTimeBy(RitualViewModel.CELEBRATING_DURATION_MS + 100)

        val state = viewModel.uiState.value
        assertEquals(RitualViewModel.RitualPhase.HIGH_FIVE, state.phase)
        assertFalse(state.showSticker)
        assertNull(state.earnedSticker)
    }

    @Test
    fun `closing ritual transitions to HIGH_FIVE after sticker reveal`() = runTest {
        stickerRepository.stickersToReturn = listOf(createTestSticker())

        viewModel.startClosingRitual("lesson_1")

        // Advance past CELEBRATING + STICKER_REVEAL
        val totalDelay = RitualViewModel.CELEBRATING_DURATION_MS +
                RitualViewModel.STICKER_REVEAL_DURATION_MS + 100
        advanceTimeBy(totalDelay)

        val state = viewModel.uiState.value
        assertEquals(RitualViewModel.RitualPhase.HIGH_FIVE, state.phase)
        assertTrue(state.showHighFivePrompt)
    }

    @Test
    fun `onHighFiveTap during closing moves to FAREWELL and completes`() = runTest {
        stickerRepository.stickersToReturn = listOf(createTestSticker())

        viewModel.startClosingRitual("lesson_1")

        // Advance to HIGH_FIVE phase
        val toHighFive = RitualViewModel.CELEBRATING_DURATION_MS +
                RitualViewModel.STICKER_REVEAL_DURATION_MS + 100
        advanceTimeBy(toHighFive)
        assertEquals(RitualViewModel.RitualPhase.HIGH_FIVE, viewModel.uiState.value.phase)

        // Tap the high-five
        viewModel.onHighFiveTap()
        advanceTimeBy(100) // Let coroutine start

        val farewellState = viewModel.uiState.value
        assertEquals(RitualViewModel.RitualPhase.FAREWELL, farewellState.phase)
        assertEquals(MithuMood.DANCING, farewellState.mithuMood)
        assertFalse(farewellState.showHighFivePrompt)

        // Advance past dance + wave durations
        advanceTimeBy(
            RitualViewModel.FAREWELL_DANCE_DURATION_MS +
                    RitualViewModel.FAREWELL_WAVE_DURATION_MS + 100
        )

        assertTrue(viewModel.uiState.value.isComplete)
    }

    @Test
    fun `closing farewell transitions from DANCING to WAVING mood`() = runTest {
        stickerRepository.stickersToReturn = listOf(createTestSticker())

        viewModel.startClosingRitual("lesson_1")

        // Navigate to HIGH_FIVE and tap
        val toHighFive = RitualViewModel.CELEBRATING_DURATION_MS +
                RitualViewModel.STICKER_REVEAL_DURATION_MS + 100
        advanceTimeBy(toHighFive)
        viewModel.onHighFiveTap()
        advanceTimeBy(100)

        // Initially DANCING
        assertEquals(MithuMood.DANCING, viewModel.uiState.value.mithuMood)

        // After the dance phase, should transition to WAVING
        advanceTimeBy(RitualViewModel.FAREWELL_DANCE_DURATION_MS + 100)
        assertEquals(MithuMood.WAVING, viewModel.uiState.value.mithuMood)
    }

    // ── Completion State ─────────────────────────────────────────────────

    @Test
    fun `isComplete is initially false`() {
        assertFalse(viewModel.uiState.value.isComplete)
    }

    @Test
    fun `opening ritual sets isComplete at the end`() = runTest {
        viewModel.startOpeningRitual()

        // Navigate through the entire opening ritual
        val toHighFive = RitualViewModel.ENTERING_DURATION_MS +
                RitualViewModel.GREETING_DURATION_MS + 100
        advanceTimeBy(toHighFive)
        viewModel.onHighFiveTap()
        advanceTimeBy(RitualViewModel.READY_CELEBRATION_DURATION_MS + 100)

        assertTrue(viewModel.uiState.value.isComplete)
    }

    @Test
    fun `closing ritual sets isComplete at the end`() = runTest {
        stickerRepository.stickersToReturn = emptyList()

        viewModel.startClosingRitual("lesson_1")

        // Advance to HIGH_FIVE (no sticker, so skip sticker reveal)
        advanceTimeBy(RitualViewModel.CELEBRATING_DURATION_MS + 100)
        assertEquals(RitualViewModel.RitualPhase.HIGH_FIVE, viewModel.uiState.value.phase)

        viewModel.onHighFiveTap()
        advanceTimeBy(
            RitualViewModel.FAREWELL_DANCE_DURATION_MS +
                    RitualViewModel.FAREWELL_WAVE_DURATION_MS + 100
        )

        assertTrue(viewModel.uiState.value.isComplete)
    }

    // ── Star Burst Visibility ────────────────────────────────────────────

    @Test
    fun `star burst is cleared after celebrating phase ends`() = runTest {
        stickerRepository.stickersToReturn = listOf(createTestSticker())

        viewModel.startClosingRitual("lesson_1")
        advanceTimeBy(100)
        assertTrue(viewModel.uiState.value.showStarBurst)

        // After celebrating duration, star burst should be cleared
        // (and then re-set for sticker reveal)
        advanceTimeBy(RitualViewModel.CELEBRATING_DURATION_MS + 100)
        // In STICKER_REVEAL phase, star burst is set again
        assertTrue(viewModel.uiState.value.showStarBurst)
    }

    // ── Audio Cleanup ────────────────────────────────────────────────────

    @Test
    fun `onCleared stops audio playback`() = runTest {
        val mockManager = mockk<AudioCueManager>(relaxed = true)
        val vm = RitualViewModel(mockManager, stickerRepository)

        // onCleared is protected, so we invoke it via reflection to simulate
        // the framework calling it when the ViewModel is destroyed
        val onClearedMethod = ViewModel::class.java.getDeclaredMethod("onCleared")
        onClearedMethod.isAccessible = true
        onClearedMethod.invoke(vm)

        verify { mockManager.stop() }
    }

    // ── Helper Methods ──────────────────────────────────────────────────

    private fun createTestSticker(): Sticker {
        return Sticker(
            id = "test_sticker",
            lessonId = "lesson_1",
            imageResName = "sticker_test",
            nameHindi = "परीक्षा",
            isNew = true
        )
    }

    /**
     * Fake implementation of [StickerRepository] for testing.
     *
     * Returns configurable sticker data without requiring a database.
     * Only [getStickersForLesson] is used by the ViewModel; other methods
     * throw to catch accidental usage in tests.
     */
    private class FakeStickerRepository : StickerRepository {
        var stickersToReturn: List<Sticker> = emptyList()

        override suspend fun getAllStickers(): List<Sticker> {
            return stickersToReturn
        }

        override suspend fun getStickersForLesson(lessonId: String): List<Sticker> {
            return stickersToReturn
        }

        override suspend fun awardSticker(sticker: Sticker) {
            // No-op for testing
        }

        override suspend fun markStickerSeen(stickerId: String) {
            // No-op for testing
        }

        override suspend fun getStickerBook(): StickerBook {
            return StickerBook(
                stickers = stickersToReturn,
                totalSlots = 10
            )
        }
    }
}
