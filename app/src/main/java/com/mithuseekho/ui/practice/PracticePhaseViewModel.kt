package com.mithuseekho.ui.practice

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mithuseekho.audio.AudioCue
import com.mithuseekho.audio.AudioCueManager
import com.mithuseekho.audio.AudioCueSequence
import com.mithuseekho.audio.AudioResources
import com.mithuseekho.domain.model.DifficultyTier
import com.mithuseekho.domain.model.Lesson
import com.mithuseekho.domain.model.LessonPhase
import com.mithuseekho.domain.model.LessonWord
import com.mithuseekho.domain.model.MithuMood
import com.mithuseekho.domain.model.WordMastery
import com.mithuseekho.domain.model.WordProgress
import com.mithuseekho.domain.repository.LessonRepository
import com.mithuseekho.domain.repository.ProgressRepository
import com.mithuseekho.domain.usecase.RecordWordAttemptUseCase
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
 * Drives the Practice phase: Mithu asks "Laal kahan hai?" and the child
 * taps the correct colored circle. After each answer the ViewModel
 * coordinates feedback mood, records the attempt via
 * [RecordWordAttemptUseCase], and advances to the next round.
 *
 * Difficulty (number of choices) auto-adjusts: 3 consecutive correct
 * promotes (2 → 4 → 6 choices), 2 consecutive incorrect demotes.
 */
@HiltViewModel
class PracticePhaseViewModel @Inject constructor(
    private val lessonRepository: LessonRepository,
    private val progressRepository: ProgressRepository,
    private val recordWordAttempt: RecordWordAttemptUseCase,
    private val audioCueManager: AudioCueManager,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    enum class PracticePhase {
        LOADING, QUESTION, FEEDBACK_CORRECT, FEEDBACK_INCORRECT, COMPLETE, ERROR
    }

    data class PracticeUiState(
        val phase: PracticePhase = PracticePhase.LOADING,
        val lesson: Lesson? = null,
        val roundIndex: Int = 0,
        val totalRounds: Int = 0,
        val targetWord: LessonWord? = null,
        val choices: List<LessonWord> = emptyList(),
        val difficulty: DifficultyTier = DifficultyTier.EASY,
        val mithuMood: MithuMood = MithuMood.THINKING,
        val selectedWordId: String? = null,
        val isComplete: Boolean = false
    )

    private val _uiState = MutableStateFlow(PracticeUiState())
    val uiState: StateFlow<PracticeUiState> = _uiState.asStateFlow()

    private val lessonId: String = savedStateHandle.get<String>(ARG_LESSON_ID)
        ?: error("Practice phase requires a lessonId nav argument")

    init {
        viewModelScope.launch { startSession() }
    }

    private suspend fun startSession() {
        val lesson = lessonRepository.getLesson(lessonId)
        if (lesson == null) {
            _uiState.update { it.copy(phase = PracticePhase.ERROR) }
            return
        }

        _uiState.update {
            it.copy(
                lesson = lesson,
                totalRounds = lesson.wordCount,
                difficulty = progressRepository.getLessonProgress(lessonId).currentDifficulty
            )
        }

        presentRound(roundIndex = 0)
    }

    private suspend fun presentRound(roundIndex: Int) {
        val lesson = _uiState.value.lesson ?: return
        val difficulty = progressRepository.getLessonProgress(lessonId).currentDifficulty
        val wordProgress = progressRepository.getWordProgressForLesson(lessonId)

        val target = pickTargetWord(lesson.allWords, wordProgress, roundIndex)
        val choices = buildChoices(target, lesson.allWords, difficulty, roundIndex)

        _uiState.update {
            it.copy(
                phase = PracticePhase.QUESTION,
                roundIndex = roundIndex,
                targetWord = target,
                choices = choices,
                difficulty = difficulty,
                mithuMood = MithuMood.THINKING,
                selectedWordId = null
            )
        }

        playQuestionAudio(target)
    }

    /**
     * Picks the word to ask about next.
     *
     * Priority: NEW mastery first, then LEARNING, then KNOWN. Within a
     * mastery bucket, picks deterministically by `roundIndex % size` so
     * tests can reason about which word appears. Words never seen before
     * (absent from [wordProgress]) are treated as NEW.
     */
    private fun pickTargetWord(
        allWords: List<LessonWord>,
        wordProgress: List<WordProgress>,
        roundIndex: Int
    ): LessonWord {
        val masteryById = wordProgress.associate { it.wordId to it.mastery }
        fun masteryOf(word: LessonWord) = masteryById[word.id] ?: WordMastery.NEW

        val bucketOrder = listOf(WordMastery.NEW, WordMastery.LEARNING, WordMastery.KNOWN)
        val candidates = bucketOrder
            .firstNotNullOfOrNull { bucket ->
                allWords.filter { masteryOf(it) == bucket }.takeIf { it.isNotEmpty() }
            }
            ?: allWords

        return candidates[roundIndex % candidates.size]
    }

    /**
     * Builds [difficulty] choices: the correct word plus distractors
     * drawn from the rest of the lesson. Seeded by [roundIndex] so the
     * arrangement is deterministic across test runs while still looking
     * varied to the child.
     */
    private fun buildChoices(
        target: LessonWord,
        allWords: List<LessonWord>,
        difficulty: DifficultyTier,
        roundIndex: Int
    ): List<LessonWord> {
        val distractorsWanted = (difficulty.choiceCount - 1).coerceAtLeast(0)
        val pool = allWords.filter { it.id != target.id }
        val random = Random(roundIndex.toLong() + DISTRACTOR_SEED_OFFSET)
        val distractors = pool.shuffled(random).take(distractorsWanted)
        return (distractors + target).shuffled(random)
    }

    private fun playQuestionAudio(word: LessonWord) {
        viewModelScope.launch {
            audioCueManager.playSequence(
                AudioCueSequence(
                    cues = listOf(
                        AudioCue.Play(AudioResources.getQuestionAudio(word.id), "question")
                    ),
                    label = "practice-question-${word.id}"
                )
            )
        }
    }

    /**
     * Called when the child taps one of the answer choices.
     * Records the attempt, shows feedback, and schedules the next round.
     */
    fun onChoiceSelected(chosen: LessonWord) {
        val state = _uiState.value
        if (state.phase != PracticePhase.QUESTION) return
        val target = state.targetWord ?: return

        val wasCorrect = chosen.id == target.id
        viewModelScope.launch {
            recordWordAttempt(lessonId, target.id, wasCorrect)
            showFeedback(chosen, wasCorrect)
            delay(if (wasCorrect) FEEDBACK_CORRECT_HOLD_MS else FEEDBACK_INCORRECT_HOLD_MS)
            advanceRound()
        }
    }

    private fun showFeedback(chosen: LessonWord, wasCorrect: Boolean) {
        _uiState.update {
            it.copy(
                phase = if (wasCorrect) PracticePhase.FEEDBACK_CORRECT
                else PracticePhase.FEEDBACK_INCORRECT,
                mithuMood = if (wasCorrect) MithuMood.CELEBRATING else MithuMood.ENCOURAGING,
                selectedWordId = chosen.id
            )
        }
    }

    private suspend fun advanceRound() {
        val state = _uiState.value
        val nextRound = state.roundIndex + 1
        if (nextRound >= state.totalRounds) {
            completeSession()
        } else {
            presentRound(nextRound)
        }
    }

    private suspend fun completeSession() {
        val lessonProgress = progressRepository.getLessonProgress(lessonId)
        progressRepository.saveLessonProgress(
            lessonProgress.copy(currentPhase = LessonPhase.PLAY)
        )
        _uiState.update {
            it.copy(
                phase = PracticePhase.COMPLETE,
                mithuMood = MithuMood.CELEBRATING,
                isComplete = true
            )
        }
    }

    /** Replays the current round's question audio. */
    fun onReplayQuestion() {
        val word = _uiState.value.targetWord ?: return
        playQuestionAudio(word)
    }

    override fun onCleared() {
        super.onCleared()
        audioCueManager.stop()
    }

    companion object {
        internal const val ARG_LESSON_ID = "lessonId"

        /** Hold duration (ms) after a correct answer before the next round. */
        internal const val FEEDBACK_CORRECT_HOLD_MS = 2000L

        /** Hold duration (ms) after an incorrect answer — a bit longer so
         *  the child sees which circle was correct. */
        internal const val FEEDBACK_INCORRECT_HOLD_MS = 2500L

        /** Seed offset so the seeded distractor shuffle doesn't collapse to
         *  a boring pattern when roundIndex is small. */
        private const val DISTRACTOR_SEED_OFFSET = 7919L
    }
}
