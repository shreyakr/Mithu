package com.mithuseekho.ui.play.ispy

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.mithuseekho.audio.AudioCueManager
import com.mithuseekho.audio.AudioPlayerWrapper
import com.mithuseekho.domain.model.GameType
import com.mithuseekho.domain.model.Lesson
import com.mithuseekho.domain.model.LessonBatch
import com.mithuseekho.domain.model.LessonWord
import com.mithuseekho.domain.model.MithuMood
import com.mithuseekho.domain.repository.LessonRepository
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Tests for [ISpyGameViewModel] — scene generation, tap handling, round advancement. */
@OptIn(ExperimentalCoroutinesApi::class)
class ISpyGameViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val lesson = Lesson(
        id = "colors",
        titleHindi = "रंग",
        titleEnglish = "Colors",
        levelNumber = 1,
        orderInLevel = 0,
        batches = listOf(
            LessonBatch(
                0,
                listOf(
                    word("color_red", "#FF0000"),
                    word("color_blue", "#0000FF"),
                    word("color_yellow", "#FFFF00"),
                    word("color_green", "#00FF00")
                )
            ),
            LessonBatch(
                1,
                listOf(
                    word("color_orange", "#FFA500"),
                    word("color_purple", "#800080"),
                    word("color_pink", "#FFC0CB"),
                    word("color_white", "#FFFFFF")
                )
            )
        ),
        gameTypes = listOf(GameType.I_SPY, GameType.COLOR_SORT),
        stickerRewardId = "sticker_colors",
        iconResName = "ic_lesson_colors"
    )

    private lateinit var lessonRepository: FakeLessonRepository
    private lateinit var audioCueManager: AudioCueManager

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val player = mockk<AudioPlayerWrapper>(relaxed = true)
        audioCueManager = AudioCueManager(player)
        lessonRepository = FakeLessonRepository(lesson)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        audioCueManager.release()
    }

    @Test
    fun `emits LOADING then ROUND with first target and scene`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)

        val state = vm.uiState.value
        assertEquals(ISpyGameViewModel.IspyPhase.ROUND, state.phase)
        assertNotNull(state.targetWord)
        assertTrue(state.scene.isNotEmpty())
    }

    @Test
    fun `scene contains at least one object matching target`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)

        val state = vm.uiState.value
        val matches = state.scene.count { it.wordId == state.targetWord!!.id }
        assertTrue("expected at least 1 target match, got $matches", matches >= 1)
    }

    @Test
    fun `scene total objects within expected bounds`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)

        val count = vm.uiState.value.scene.size
        assertTrue(
            "scene count $count should be within 6..8",
            count in ISpyGameViewModel.MIN_OBJECTS..ISpyGameViewModel.MAX_OBJECTS
        )
    }

    @Test
    fun `tap on matching color transitions to FEEDBACK_CORRECT and CELEBRATING`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)
        val state0 = vm.uiState.value
        val match = state0.scene.first { it.wordId == state0.targetWord!!.id }

        vm.onObjectTapped(match)

        val state = vm.uiState.value
        assertEquals(ISpyGameViewModel.IspyPhase.FEEDBACK_CORRECT, state.phase)
        assertEquals(MithuMood.CELEBRATING, state.mithuMood)
    }

    @Test
    fun `tap on wrong color sets lastWrongTapId and keeps phase ROUND`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)
        val state0 = vm.uiState.value
        val wrong = state0.scene.first { it.wordId != state0.targetWord!!.id }

        vm.onObjectTapped(wrong)

        val state = vm.uiState.value
        assertEquals(ISpyGameViewModel.IspyPhase.ROUND, state.phase)
        assertEquals(wrong.id, state.lastWrongTapId)
    }

    @Test
    fun `lastWrongTapId clears after wobble delay`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)
        val state0 = vm.uiState.value
        val wrong = state0.scene.first { it.wordId != state0.targetWord!!.id }

        vm.onObjectTapped(wrong)
        advanceTimeBy(ISpyGameViewModel.WRONG_TAP_WOBBLE_MS + 50)

        assertNull(vm.uiState.value.lastWrongTapId)
    }

    @Test
    fun `advances to next round after correct feedback hold`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)
        val state0 = vm.uiState.value
        val match = state0.scene.first { it.wordId == state0.targetWord!!.id }

        vm.onObjectTapped(match)
        advanceTimeBy(ISpyGameViewModel.FEEDBACK_CORRECT_HOLD_MS + 100)

        val state = vm.uiState.value
        assertEquals(ISpyGameViewModel.IspyPhase.ROUND, state.phase)
        assertEquals(1, state.roundIndex)
    }

    @Test
    fun `marks complete after three rounds and sets isComplete`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)

        repeat(ISpyGameViewModel.TOTAL_ROUNDS) {
            val state0 = vm.uiState.value
            val match = state0.scene.first { it.wordId == state0.targetWord!!.id }
            vm.onObjectTapped(match)
            advanceTimeBy(ISpyGameViewModel.FEEDBACK_CORRECT_HOLD_MS + 50)
        }

        val state = vm.uiState.value
        assertEquals(ISpyGameViewModel.IspyPhase.COMPLETE, state.phase)
        assertTrue(state.isComplete)
    }

    @Test
    fun `invalid lessonId emits ERROR`() = runTest {
        lessonRepository.override = null
        val vm = createViewModel()
        advanceUntilIdle()

        assertEquals(ISpyGameViewModel.IspyPhase.ERROR, vm.uiState.value.phase)
    }

    @Test
    fun `onCleared stops audio`() = runTest {
        val mockManager = mockk<AudioCueManager>(relaxed = true)
        val vm = ISpyGameViewModel(
            lessonRepository = lessonRepository,
            audioCueManager = mockManager,
            savedStateHandle = SavedStateHandle(mapOf("lessonId" to "colors"))
        )
        advanceTimeBy(20)

        val m = ViewModel::class.java.getDeclaredMethod("onCleared")
        m.isAccessible = true
        m.invoke(vm)

        verify { mockManager.stop() }
    }

    private fun createViewModel() = ISpyGameViewModel(
        lessonRepository = lessonRepository,
        audioCueManager = audioCueManager,
        savedStateHandle = SavedStateHandle(mapOf("lessonId" to "colors"))
    )

    private fun word(id: String, hex: String): LessonWord = LessonWord(
        id = id,
        hindiWord = id,
        hindiTransliteration = id,
        englishWord = id,
        audioResName = "audio_$id",
        imageResName = "img_$id",
        colorHex = hex
    )

    private class FakeLessonRepository(private val defaultLesson: Lesson) : LessonRepository {
        var override: Lesson? = defaultLesson
        override suspend fun getLessonsForLevel(levelNumber: Int) = listOfNotNull(override)
        override suspend fun getLesson(lessonId: String) = override
        override suspend fun getTotalLessonCount(): Int = 1
    }
}
