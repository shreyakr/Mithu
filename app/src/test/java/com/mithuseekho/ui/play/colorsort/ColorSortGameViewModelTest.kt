package com.mithuseekho.ui.play.colorsort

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

/** Tests for [ColorSortGameViewModel] — bucket setup, drop handling, completion. */
@OptIn(ExperimentalCoroutinesApi::class)
class ColorSortGameViewModelTest {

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
    fun `emits LOADING then PLAYING with four buckets and non-empty queue`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)

        val state = vm.uiState.value
        assertEquals(ColorSortGameViewModel.GamePhase.PLAYING, state.phase)
        assertEquals(4, state.buckets.size)
        assertTrue(state.queue.isNotEmpty())
        assertNotNull(state.currentItem)
    }

    @Test
    fun `queue length equals QUEUE_LENGTH`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)
        assertEquals(ColorSortGameViewModel.QUEUE_LENGTH, vm.uiState.value.queue.size)
    }

    @Test
    fun `buckets correspond to first batch colors`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)
        val wordIds = vm.uiState.value.buckets.map { it.wordId }.toSet()
        assertEquals(
            setOf("color_red", "color_blue", "color_yellow", "color_green"),
            wordIds
        )
    }

    @Test
    fun `every bucket color appears in queue at least once`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)
        val state = vm.uiState.value
        val bucketWordIds = state.buckets.map { it.wordId }.toSet()
        val queueWordIds = state.queue.map { it.wordId }.toSet()
        assertTrue(
            "queue $queueWordIds missing buckets",
            queueWordIds.containsAll(bucketWordIds)
        )
    }

    @Test
    fun `correct drop transitions to ITEM_CORRECT and CELEBRATING`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)
        val state0 = vm.uiState.value
        val matchingBucket = state0.buckets.first { it.wordId == state0.currentItem!!.wordId }

        vm.onItemDropped(matchingBucket.id)

        val state = vm.uiState.value
        assertEquals(ColorSortGameViewModel.GamePhase.ITEM_CORRECT, state.phase)
        assertEquals(MithuMood.CELEBRATING, state.mithuMood)
        assertEquals(matchingBucket.id, state.lastCorrectBucketId)
    }

    @Test
    fun `advances to next item after correct hold`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)
        val state0 = vm.uiState.value
        val matchingBucket = state0.buckets.first { it.wordId == state0.currentItem!!.wordId }

        vm.onItemDropped(matchingBucket.id)
        advanceTimeBy(ColorSortGameViewModel.ITEM_CORRECT_HOLD_MS + 100)

        val state = vm.uiState.value
        assertEquals(ColorSortGameViewModel.GamePhase.PLAYING, state.phase)
        assertEquals(1, state.currentItemIndex)
    }

    @Test
    fun `wrong drop keeps phase PLAYING and sets lastWrongBucketId`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)
        val state0 = vm.uiState.value
        val wrong = state0.buckets.first { it.wordId != state0.currentItem!!.wordId }

        vm.onItemDropped(wrong.id)

        val state = vm.uiState.value
        assertEquals(ColorSortGameViewModel.GamePhase.PLAYING, state.phase)
        assertEquals(wrong.id, state.lastWrongBucketId)
        assertEquals(0, state.currentItemIndex)
    }

    @Test
    fun `lastWrongBucketId clears after wobble delay`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)
        val state0 = vm.uiState.value
        val wrong = state0.buckets.first { it.wordId != state0.currentItem!!.wordId }

        vm.onItemDropped(wrong.id)
        advanceTimeBy(ColorSortGameViewModel.WRONG_DROP_WOBBLE_MS + 50)

        assertNull(vm.uiState.value.lastWrongBucketId)
    }

    @Test
    fun `null bucketId is a noop`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)
        val before = vm.uiState.value

        vm.onItemDropped(null)

        val after = vm.uiState.value
        assertEquals(before.phase, after.phase)
        assertEquals(before.currentItemIndex, after.currentItemIndex)
        assertNull(after.lastCorrectBucketId)
        assertNull(after.lastWrongBucketId)
    }

    @Test
    fun `marks complete after final correct drop`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)

        repeat(ColorSortGameViewModel.QUEUE_LENGTH) {
            val state = vm.uiState.value
            val matching = state.buckets.first { it.wordId == state.currentItem!!.wordId }
            vm.onItemDropped(matching.id)
            advanceTimeBy(ColorSortGameViewModel.ITEM_CORRECT_HOLD_MS + 50)
        }

        val state = vm.uiState.value
        assertEquals(ColorSortGameViewModel.GamePhase.COMPLETE, state.phase)
        assertTrue(state.isComplete)
    }

    @Test
    fun `invalid lessonId emits ERROR`() = runTest {
        lessonRepository.override = null
        val vm = createViewModel()
        advanceUntilIdle()
        assertEquals(ColorSortGameViewModel.GamePhase.ERROR, vm.uiState.value.phase)
    }

    @Test
    fun `onCleared stops audio`() = runTest {
        val mockManager = mockk<AudioCueManager>(relaxed = true)
        val vm = ColorSortGameViewModel(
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

    private fun createViewModel() = ColorSortGameViewModel(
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
