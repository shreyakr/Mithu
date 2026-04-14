package com.mithuseekho.ui.learn

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mithuseekho.animation.SillyMithuMoments
import com.mithuseekho.audio.AudioCue
import com.mithuseekho.audio.AudioCueManager
import com.mithuseekho.audio.AudioCueSequence
import com.mithuseekho.audio.AudioResources
import com.mithuseekho.audio.WaitAndRespondManager
import com.mithuseekho.domain.model.Lesson
import com.mithuseekho.domain.model.LessonPhase
import com.mithuseekho.domain.model.LessonWord
import com.mithuseekho.domain.model.MithuMood
import com.mithuseekho.domain.repository.LessonRepository
import com.mithuseekho.domain.repository.ProgressRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Drives the Learn phase: Mithu introduces each lesson word, invites the
 * child to repeat it, and encourages them — following the Ms. Rachel
 * "wait and respond" teaching pattern.
 *
 * The phase iterates through all batches of a lesson. After the final card
 * of a non-final batch, a silly Mithu moment plays as a brief reset.
 * Once every batch is done, the Learn phase is marked complete and the
 * child's progress is persisted before the UI navigates onward to Practice.
 */
@HiltViewModel
class LearnPhaseViewModel @Inject constructor(
    private val lessonRepository: LessonRepository,
    private val progressRepository: ProgressRepository,
    private val audioCueManager: AudioCueManager,
    private val waitAndRespondManager: WaitAndRespondManager,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    /** Top-level phase the screen is currently displaying. */
    enum class LearnPhase {
        /** Lesson is being fetched from the repository. */
        LOADING,
        /** A word card is on screen and its teach sequence is playing. */
        CARD,
        /** A between-batches silly Mithu moment is playing. */
        SILLY_INTERLUDE,
        /** All batches done — the UI should navigate away. */
        COMPLETE,
        /** Lesson could not be loaded (invalid id, data error). */
        ERROR
    }

    /**
     * Observable UI state.
     *
     * Intentionally flat — the UI renders differently based on [phase] and
     * reads whichever auxiliary fields are relevant for that phase.
     */
    data class LearnUiState(
        val phase: LearnPhase = LearnPhase.LOADING,
        val lesson: Lesson? = null,
        val batchIndex: Int = 0,
        val cardIndexInBatch: Int = 0,
        val currentWord: LessonWord? = null,
        val mithuMood: MithuMood = MithuMood.IDLE,
        val sillyMoment: SillyMithuMoments.SillyMoment? = null,
        val isComplete: Boolean = false
    )

    private val sillyMoments = SillyMithuMoments()

    private val _uiState = MutableStateFlow(LearnUiState())
    val uiState: StateFlow<LearnUiState> = _uiState.asStateFlow()

    private val lessonId: String = savedStateHandle.get<String>(ARG_LESSON_ID)
        ?: error("Learn phase requires a lessonId nav argument")

    init {
        viewModelScope.launch { runLesson() }
    }

    /**
     * Fetches the lesson then walks through every batch, playing the
     * teach sequence for each word and inserting a silly interlude
     * between batches. Marks the lesson's Learn phase complete at the end.
     */
    private suspend fun runLesson() {
        val lesson = lessonRepository.getLesson(lessonId)
        if (lesson == null) {
            _uiState.update { it.copy(phase = LearnPhase.ERROR) }
            return
        }

        _uiState.update {
            it.copy(
                phase = LearnPhase.CARD,
                lesson = lesson,
                batchIndex = 0,
                cardIndexInBatch = 0,
                currentWord = lesson.batches[0].words[0],
                mithuMood = MithuMood.HAPPY
            )
        }

        lesson.batches.forEachIndexed { batchIdx, batch ->
            batch.words.forEachIndexed { cardIdx, word ->
                showCard(batchIdx, cardIdx, word)
                playTeachSequenceFor(word)
            }

            val isLastBatch = batchIdx == lesson.batches.lastIndex
            if (!isLastBatch) {
                playSillyInterlude()
            }
        }

        markComplete()
    }

    private fun showCard(batchIdx: Int, cardIdx: Int, word: LessonWord) {
        _uiState.update {
            it.copy(
                phase = LearnPhase.CARD,
                batchIndex = batchIdx,
                cardIndexInBatch = cardIdx,
                currentWord = word,
                mithuMood = MithuMood.HAPPY,
                sillyMoment = null
            )
        }
    }

    /**
     * Plays the full teach-a-word audio sequence for the given word.
     *
     * Uses a custom sequence rather than [WaitAndRespondManager.buildTeachWordSequence]
     * because the Learn phase has no explicit "child tapped" signal — the wait is
     * a pedagogical pause rather than a blocking interaction. The child says the
     * word out loud; a fixed pause is enough to create the expected rhythm.
     */
    private suspend fun playTeachSequenceFor(word: LessonWord) {
        val wordAudio = AudioResources.getWordAudio(word.id)
        val sequence = AudioCueSequence(
            cues = listOf(
                AudioCue.Play(AudioResources.getIntroAudio(), description = "intro"),
                AudioCue.Play(wordAudio, description = "word"),
                AudioCue.Pause(PAUSE_AFTER_WORD_MS),
                AudioCue.Play(AudioResources.getBoloAudio(), description = "bolo"),
                AudioCue.Pause(WAIT_FOR_CHILD_MS),
                AudioCue.Play(wordAudio, description = "word repeat"),
                AudioCue.Pause(PAUSE_BEFORE_ENCOURAGEMENT_MS),
                AudioCue.Play(AudioResources.getEncouragementAudio(), description = "encouragement")
            ),
            label = "learn-${word.id}"
        )
        audioCueManager.playSequence(sequence)
    }

    private suspend fun playSillyInterlude() {
        val moment = sillyMoments.getNextMoment()
        _uiState.update {
            it.copy(
                phase = LearnPhase.SILLY_INTERLUDE,
                mithuMood = MithuMood.SILLY,
                sillyMoment = moment
            )
        }
        delay(SILLY_INTERLUDE_DURATION_MS)
    }

    private suspend fun markComplete() {
        val existing = progressRepository.getLessonProgress(lessonId)
        progressRepository.saveLessonProgress(
            existing.copy(currentPhase = LessonPhase.PRACTICE)
        )

        _uiState.update {
            it.copy(
                phase = LearnPhase.COMPLETE,
                mithuMood = MithuMood.CELEBRATING,
                isComplete = true
            )
        }
    }

    /**
     * Called when the child taps the card to hear the current word again.
     *
     * Plays just the word audio — not the whole teach sequence — so the
     * child gets immediate feedback without restarting the full pattern.
     */
    fun onCardTapped() {
        val word = _uiState.value.currentWord ?: return
        viewModelScope.launch {
            val resId = AudioResources.getWordAudio(word.id)
            audioCueManager.playSequence(
                AudioCueSequence(
                    cues = listOf(AudioCue.Play(resId, description = "replay word")),
                    label = "replay-${word.id}"
                )
            )
        }
    }

    /**
     * Called when the child taps during the pedagogical wait to signal
     * they are ready to proceed. Resolves any pending WaitForUser cue
     * so the sequence advances immediately.
     */
    fun onChildResponded() {
        audioCueManager.onUserInteracted()
    }

    override fun onCleared() {
        super.onCleared()
        audioCueManager.stop()
    }

    companion object {
        internal const val ARG_LESSON_ID = "lessonId"

        /** Pause (ms) after saying the word, letting the child hear it sink in. */
        internal const val PAUSE_AFTER_WORD_MS = 500L

        /** Pause (ms) after "Bolo..." — the child says the word aloud here. */
        internal const val WAIT_FOR_CHILD_MS = 2500L

        /** Small breathing pause (ms) before the encouragement phrase. */
        internal const val PAUSE_BEFORE_ENCOURAGEMENT_MS = 300L

        /**
         * Total time a single card occupies the screen while its teach
         * sequence plays. Only pauses contribute to virtual time in tests
         * (mocked player.playResource returns instantly).
         */
        internal const val CARD_SEQUENCE_DURATION_MS =
            PAUSE_AFTER_WORD_MS + WAIT_FOR_CHILD_MS + PAUSE_BEFORE_ENCOURAGEMENT_MS

        /** Duration (ms) the silly interlude is shown between batches. */
        internal const val SILLY_INTERLUDE_DURATION_MS = 2500L
    }
}
