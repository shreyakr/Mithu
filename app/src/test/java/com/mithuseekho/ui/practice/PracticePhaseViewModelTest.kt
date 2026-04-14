package com.mithuseekho.ui.practice

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.mithuseekho.audio.AudioCueManager
import com.mithuseekho.audio.AudioPlayerWrapper
import com.mithuseekho.domain.model.ChildProgress
import com.mithuseekho.domain.model.DifficultyTier
import com.mithuseekho.domain.model.GameType
import com.mithuseekho.domain.model.Lesson
import com.mithuseekho.domain.model.LessonBatch
import com.mithuseekho.domain.model.LessonPhase
import com.mithuseekho.domain.model.LessonProgress
import com.mithuseekho.domain.model.LessonWord
import com.mithuseekho.domain.model.MithuMood
import com.mithuseekho.domain.model.WordMastery
import com.mithuseekho.domain.model.WordProgress
import com.mithuseekho.domain.repository.LessonRepository
import com.mithuseekho.domain.repository.ProgressRepository
import com.mithuseekho.domain.usecase.RecordWordAttemptUseCase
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Tests for [PracticePhaseViewModel] — verifies question presentation,
 * feedback transitions, difficulty progression, and round advancement.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PracticePhaseViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var lessonRepository: FakeLessonRepository
    private lateinit var progressRepository: FakeProgressRepository
    private lateinit var recordAttempt: RecordWordAttemptUseCase
    private lateinit var audioCueManager: AudioCueManager

    private val lesson = Lesson(
        id = "colors",
        titleHindi = "रंग",
        titleEnglish = "Colors",
        levelNumber = 1,
        orderInLevel = 0,
        batches = listOf(
            LessonBatch(
                batchIndex = 0,
                words = listOf(
                    word("color_red"), word("color_blue"),
                    word("color_yellow"), word("color_green")
                )
            ),
            LessonBatch(
                batchIndex = 1,
                words = listOf(
                    word("color_orange"), word("color_purple"),
                    word("color_pink"), word("color_white")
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

        val player = mockk<AudioPlayerWrapper>(relaxed = true)
        audioCueManager = AudioCueManager(player)

        lessonRepository = FakeLessonRepository(lesson)
        progressRepository = FakeProgressRepository()
        recordAttempt = RecordWordAttemptUseCase(progressRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        audioCueManager.release()
    }

    // ── Initial Load ─────────────────────────────────────────────────────

    @Test
    fun `emits LOADING then QUESTION with first round state`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)

        val state = vm.uiState.value
        assertEquals(PracticePhaseViewModel.PracticePhase.QUESTION, state.phase)
        assertEquals(0, state.roundIndex)
        assertEquals(8, state.totalRounds)
        assertNotNull(state.targetWord)
    }

    @Test
    fun `choice count equals current difficulty choiceCount (EASY default = 2)`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)

        assertEquals(2, vm.uiState.value.choices.size)
        assertEquals(DifficultyTier.EASY, vm.uiState.value.difficulty)
    }

    @Test
    fun `invalid lessonId emits ERROR phase`() = runTest {
        lessonRepository.override = null
        val vm = createViewModel()
        advanceUntilIdle()

        assertEquals(PracticePhaseViewModel.PracticePhase.ERROR, vm.uiState.value.phase)
    }

    // ── Target word prioritization ───────────────────────────────────────

    @Test
    fun `prioritizes NEW mastery words over KNOWN`() = runTest {
        // Mark every word KNOWN except color_pink — VM must pick color_pink.
        progressRepository.seedWordProgress(
            lesson.allWords.mapNotNull {
                if (it.id == "color_pink") null
                else WordProgress(it.id, "colors", mastery = WordMastery.KNOWN)
            }
        )

        val vm = createViewModel()
        advanceTimeBy(20)

        assertEquals("color_pink", vm.uiState.value.targetWord?.id)
    }

    // ── Feedback transitions ─────────────────────────────────────────────

    @Test
    fun `correct answer transitions to FEEDBACK_CORRECT with CELEBRATING mood`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)
        val target = vm.uiState.value.targetWord!!

        vm.onChoiceSelected(target)
        advanceTimeBy(20)

        val state = vm.uiState.value
        assertEquals(PracticePhaseViewModel.PracticePhase.FEEDBACK_CORRECT, state.phase)
        assertEquals(MithuMood.CELEBRATING, state.mithuMood)
        assertEquals(target.id, state.selectedWordId)
    }

    @Test
    fun `incorrect answer transitions to FEEDBACK_INCORRECT with ENCOURAGING and selected`() =
        runTest {
            val vm = createViewModel()
            advanceTimeBy(20)
            val state0 = vm.uiState.value
            val wrongChoice = state0.choices.first { it.id != state0.targetWord!!.id }

            vm.onChoiceSelected(wrongChoice)
            advanceTimeBy(20)

            val state = vm.uiState.value
            assertEquals(PracticePhaseViewModel.PracticePhase.FEEDBACK_INCORRECT, state.phase)
            assertEquals(MithuMood.ENCOURAGING, state.mithuMood)
            assertEquals(wrongChoice.id, state.selectedWordId)
        }

    @Test
    fun `advances to next round after feedback hold`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)
        vm.onChoiceSelected(vm.uiState.value.targetWord!!)

        advanceTimeBy(PracticePhaseViewModel.FEEDBACK_CORRECT_HOLD_MS + 100)

        val state = vm.uiState.value
        assertEquals(PracticePhaseViewModel.PracticePhase.QUESTION, state.phase)
        assertEquals(1, state.roundIndex)
    }

    // ── Difficulty progression ───────────────────────────────────────────

    @Test
    fun `three correct in a row promotes difficulty and next round has more choices`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)

        repeat(3) {
            val target = vm.uiState.value.targetWord!!
            vm.onChoiceSelected(target)
            advanceTimeBy(PracticePhaseViewModel.FEEDBACK_CORRECT_HOLD_MS + 50)
        }

        val state = vm.uiState.value
        assertEquals(DifficultyTier.MEDIUM, state.difficulty)
        assertEquals(4, state.choices.size)
    }

    @Test
    fun `two incorrect in a row demotes difficulty`() = runTest {
        // Start at MEDIUM so we can observe demotion.
        progressRepository.lessonProgress = LessonProgress(
            lessonId = "colors",
            currentDifficulty = DifficultyTier.MEDIUM
        )

        val vm = createViewModel()
        advanceTimeBy(20)

        repeat(2) {
            val state0 = vm.uiState.value
            val wrong = state0.choices.first { it.id != state0.targetWord!!.id }
            vm.onChoiceSelected(wrong)
            advanceTimeBy(PracticePhaseViewModel.FEEDBACK_INCORRECT_HOLD_MS + 50)
        }

        assertEquals(DifficultyTier.EASY, vm.uiState.value.difficulty)
    }

    // ── Completion ───────────────────────────────────────────────────────

    @Test
    fun `marks complete after totalRounds and saves currentPhase PLAY`() = runTest {
        val vm = createViewModel()
        advanceTimeBy(20)

        repeat(8) {
            val target = vm.uiState.value.targetWord!!
            vm.onChoiceSelected(target)
            advanceTimeBy(PracticePhaseViewModel.FEEDBACK_CORRECT_HOLD_MS + 50)
        }

        val state = vm.uiState.value
        assertEquals(PracticePhaseViewModel.PracticePhase.COMPLETE, state.phase)
        assertTrue(state.isComplete)
        assertEquals(LessonPhase.PLAY, progressRepository.lessonProgress.currentPhase)
    }

    // ── Cleanup ──────────────────────────────────────────────────────────

    @Test
    fun `onCleared stops audio playback`() = runTest {
        val mockManager = mockk<AudioCueManager>(relaxed = true)
        val vm = PracticePhaseViewModel(
            lessonRepository = lessonRepository,
            progressRepository = progressRepository,
            recordWordAttempt = recordAttempt,
            audioCueManager = mockManager,
            savedStateHandle = SavedStateHandle(mapOf("lessonId" to "colors"))
        )
        advanceTimeBy(20)

        val onCleared = ViewModel::class.java.getDeclaredMethod("onCleared")
        onCleared.isAccessible = true
        onCleared.invoke(vm)

        verify { mockManager.stop() }
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private fun createViewModel(): PracticePhaseViewModel = PracticePhaseViewModel(
        lessonRepository = lessonRepository,
        progressRepository = progressRepository,
        recordWordAttempt = recordAttempt,
        audioCueManager = audioCueManager,
        savedStateHandle = SavedStateHandle(mapOf("lessonId" to "colors"))
    )

    private fun word(id: String): LessonWord = LessonWord(
        id = id,
        hindiWord = id,
        hindiTransliteration = id,
        englishWord = id,
        audioResName = "audio_$id",
        imageResName = "img_$id",
        colorHex = "#FF0000"
    )

    private class FakeLessonRepository(private val defaultLesson: Lesson) : LessonRepository {
        var override: Lesson? = defaultLesson
        override suspend fun getLessonsForLevel(levelNumber: Int): List<Lesson> =
            listOfNotNull(override)
        override suspend fun getLesson(lessonId: String): Lesson? = override
        override suspend fun getTotalLessonCount(): Int = 1
    }

    private class FakeProgressRepository : ProgressRepository {
        var lessonProgress: LessonProgress = LessonProgress("colors")
        private val wordProgressByKey = mutableMapOf<Pair<String, String>, WordProgress>()

        fun seedWordProgress(entries: List<WordProgress>) {
            entries.forEach { wordProgressByKey[it.wordId to it.lessonId] = it }
        }

        override suspend fun getLessonProgress(lessonId: String): LessonProgress = lessonProgress
        override suspend fun saveLessonProgress(progress: LessonProgress) {
            lessonProgress = progress
        }

        override suspend fun getWordProgress(wordId: String, lessonId: String): WordProgress =
            wordProgressByKey[wordId to lessonId] ?: WordProgress(wordId, lessonId)

        override suspend fun getWordProgressForLesson(lessonId: String): List<WordProgress> =
            wordProgressByKey.values.filter { it.lessonId == lessonId }

        override suspend fun saveWordProgress(progress: WordProgress) {
            wordProgressByKey[progress.wordId to progress.lessonId] = progress
        }

        override suspend fun getChildProgress(): ChildProgress = ChildProgress()
        override suspend fun getWordsByMastery(mastery: WordMastery): List<WordProgress> =
            wordProgressByKey.values.filter { it.mastery == mastery }
    }
}
