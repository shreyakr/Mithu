package com.mithuseekho.ui.play.ispy

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mithuseekho.audio.AudioCue
import com.mithuseekho.audio.AudioCueManager
import com.mithuseekho.audio.AudioCueSequence
import com.mithuseekho.audio.AudioResources
import com.mithuseekho.domain.model.Lesson
import com.mithuseekho.domain.model.LessonWord
import com.mithuseekho.domain.model.MithuMood
import com.mithuseekho.domain.repository.LessonRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.random.Random

/**
 * Drives the I Spy Game: Mithu asks the child to "find the [color] one"
 * in a scene of scattered colored objects. Correct taps advance the
 * round with a celebration; wrong taps simply wobble in place.
 *
 * Runs [TOTAL_ROUNDS] rounds. Scene layouts are seeded by round index
 * so the arrangement is deterministic across sessions (and tests) but
 * still feels varied across rounds.
 */
@HiltViewModel
class ISpyGameViewModel @Inject constructor(
    private val lessonRepository: LessonRepository,
    private val audioCueManager: AudioCueManager,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    enum class IspyPhase {
        LOADING, ROUND, FEEDBACK_CORRECT, COMPLETE, ERROR
    }

    /** A single tappable object placed in the scene. */
    data class SceneObject(
        val id: String,
        val wordId: String,
        val colorHex: String,
        val relativeX: Float,
        val relativeY: Float,
        val sizeDp: Int
    )

    data class IspyUiState(
        val phase: IspyPhase = IspyPhase.LOADING,
        val lesson: Lesson? = null,
        val roundIndex: Int = 0,
        val totalRounds: Int = TOTAL_ROUNDS,
        val targetWord: LessonWord? = null,
        val scene: List<SceneObject> = emptyList(),
        val mithuMood: MithuMood = MithuMood.THINKING,
        val lastWrongTapId: String? = null,
        val isComplete: Boolean = false
    )

    private val _uiState = MutableStateFlow(IspyUiState())
    val uiState: StateFlow<IspyUiState> = _uiState.asStateFlow()

    private val lessonId: String = savedStateHandle.get<String>(ARG_LESSON_ID)
        ?: error("I Spy requires a lessonId nav argument")

    init {
        viewModelScope.launch { startGame() }
    }

    private suspend fun startGame() {
        val lesson = lessonRepository.getLesson(lessonId)
        if (lesson == null) {
            _uiState.update { it.copy(phase = IspyPhase.ERROR) }
            return
        }
        _uiState.update { it.copy(lesson = lesson) }
        presentRound(0)
    }

    private fun presentRound(roundIndex: Int) {
        val lesson = _uiState.value.lesson ?: return
        val target = pickTarget(lesson, roundIndex)
        val scene = buildScene(target, lesson.allWords, roundIndex)

        _uiState.update {
            it.copy(
                phase = IspyPhase.ROUND,
                roundIndex = roundIndex,
                targetWord = target,
                scene = scene,
                mithuMood = MithuMood.THINKING,
                lastWrongTapId = null
            )
        }

        playPromptAudio(target)
    }

    private fun pickTarget(lesson: Lesson, roundIndex: Int): LessonWord {
        val random = Random(roundIndex.toLong() + TARGET_SEED_OFFSET)
        return lesson.allWords.shuffled(random).first()
    }

    /**
     * Produces a scene where at least [TARGET_MATCH_COUNT] objects are
     * the target color. Remaining slots are filled with distractor
     * colors drawn from other lesson words. Positions are spaced on a
     * loose grid then jittered for a hand-placed feel.
     */
    private fun buildScene(
        target: LessonWord,
        allWords: List<LessonWord>,
        roundIndex: Int
    ): List<SceneObject> {
        val random = Random(roundIndex.toLong() + SCENE_SEED_OFFSET)
        val distractorPool = allWords.filter { it.id != target.id }
        val objectCount = (MIN_OBJECTS..MAX_OBJECTS).random(random)

        val words = buildList {
            repeat(TARGET_MATCH_COUNT) { add(target) }
            val distractorsNeeded = objectCount - TARGET_MATCH_COUNT
            repeat(distractorsNeeded) {
                add(distractorPool.random(random))
            }
        }.shuffled(random)

        return words.mapIndexed { index, word ->
            val gridRow = index / GRID_COLS
            val gridCol = index % GRID_COLS
            val baseX = (gridCol + 0.5f) / GRID_COLS
            val baseY = (gridRow + 0.5f) / GRID_ROWS
            val jitterX = random.nextFloat() * JITTER_RANGE - JITTER_RANGE / 2f
            val jitterY = random.nextFloat() * JITTER_RANGE - JITTER_RANGE / 2f
            val size = (MIN_OBJECT_DP..MAX_OBJECT_DP).random(random)
            SceneObject(
                id = "r${roundIndex}_$index",
                wordId = word.id,
                colorHex = word.colorHex ?: "#CCCCCC",
                relativeX = (baseX + jitterX).coerceIn(0.1f, 0.9f),
                relativeY = (baseY + jitterY).coerceIn(0.1f, 0.9f),
                sizeDp = size
            )
        }
    }

    private fun playPromptAudio(target: LessonWord) {
        viewModelScope.launch {
            audioCueManager.playSequence(
                AudioCueSequence(
                    cues = listOf(
                        AudioCue.Play(AudioResources.getWordAudio(target.id), "find ${target.id}")
                    ),
                    label = "ispy-prompt-${target.id}"
                )
            )
        }
    }

    /**
     * Called when the child taps one of the scene objects.
     *
     * Correct → transitions to FEEDBACK_CORRECT, briefly celebrates,
     * then advances. Incorrect → sets [lastWrongTapId] for visual
     * feedback and clears it after a short delay (so repeated wrong
     * taps can retrigger the wobble animation).
     */
    fun onObjectTapped(sceneObject: SceneObject) {
        val state = _uiState.value
        if (state.phase != IspyPhase.ROUND) return
        val target = state.targetWord ?: return

        if (sceneObject.wordId == target.id) {
            handleCorrect()
        } else {
            handleWrong(sceneObject)
        }
    }

    private fun handleCorrect() {
        _uiState.update {
            it.copy(
                phase = IspyPhase.FEEDBACK_CORRECT,
                mithuMood = MithuMood.CELEBRATING,
                lastWrongTapId = null
            )
        }
        viewModelScope.launch {
            delay(FEEDBACK_CORRECT_HOLD_MS)
            advanceRound()
        }
    }

    private fun handleWrong(sceneObject: SceneObject) {
        _uiState.update { it.copy(lastWrongTapId = sceneObject.id) }
        viewModelScope.launch {
            delay(WRONG_TAP_WOBBLE_MS)
            _uiState.update {
                if (it.lastWrongTapId == sceneObject.id) it.copy(lastWrongTapId = null) else it
            }
        }
    }

    private fun advanceRound() {
        val state = _uiState.value
        val next = state.roundIndex + 1
        if (next >= state.totalRounds) {
            _uiState.update {
                it.copy(
                    phase = IspyPhase.COMPLETE,
                    mithuMood = MithuMood.CELEBRATING,
                    isComplete = true
                )
            }
        } else {
            presentRound(next)
        }
    }

    /** Replays the current round's prompt audio. */
    fun onReplayPrompt() {
        val target = _uiState.value.targetWord ?: return
        playPromptAudio(target)
    }

    override fun onCleared() {
        super.onCleared()
        audioCueManager.stop()
    }

    companion object {
        internal const val ARG_LESSON_ID = "lessonId"
        internal const val TOTAL_ROUNDS = 3

        /** Hold duration (ms) after a correct tap before advancing. */
        internal const val FEEDBACK_CORRECT_HOLD_MS = 1800L

        /** How long (ms) a wrongly-tapped object shows the wobble state. */
        internal const val WRONG_TAP_WOBBLE_MS = 600L

        internal const val MIN_OBJECTS = 6
        internal const val MAX_OBJECTS = 8
        internal const val TARGET_MATCH_COUNT = 2

        private const val GRID_COLS = 3
        private const val GRID_ROWS = 3
        private const val JITTER_RANGE = 0.15f
        private const val MIN_OBJECT_DP = 64
        private const val MAX_OBJECT_DP = 96

        private const val TARGET_SEED_OFFSET = 1013L
        private const val SCENE_SEED_OFFSET = 4001L
    }
}
