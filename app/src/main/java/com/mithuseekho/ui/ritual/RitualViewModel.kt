package com.mithuseekho.ui.ritual

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mithuseekho.audio.AudioCue
import com.mithuseekho.audio.AudioCueManager
import com.mithuseekho.audio.AudioCueSequence
import com.mithuseekho.audio.AudioResources
import com.mithuseekho.domain.model.MithuMood
import com.mithuseekho.domain.model.Sticker
import com.mithuseekho.domain.repository.StickerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Manages the state and sequencing for opening and closing lesson rituals.
 *
 * The rituals provide a familiar, comforting structure for young children:
 * - Opening: Mithu flies in, greets the child, does a high-five, then starts the lesson
 * - Closing: Mithu celebrates, reveals a sticker reward, high-fives, and says goodbye
 *
 * Each ritual progresses through a sequence of [RitualPhase]s with timed transitions
 * and audio cues. The high-five phases wait for the child to tap before continuing.
 */
@HiltViewModel
class RitualViewModel @Inject constructor(
    private val audioCueManager: AudioCueManager,
    private val stickerRepository: StickerRepository
) : ViewModel() {

    /**
     * UI state for the ritual screen.
     *
     * @param mithuMood Drives Mithu's animation state during the ritual
     * @param phase Current step in the ritual sequence
     * @param showHighFivePrompt Whether the tap-to-high-five prompt should be visible
     * @param showSticker Whether the sticker card should be displayed
     * @param earnedSticker The sticker earned for completing the lesson, if any
     * @param showStarBurst Whether the celebration star burst animation should play
     * @param isComplete True when the ritual is finished and navigation should occur
     */
    data class RitualUiState(
        val mithuMood: MithuMood = MithuMood.IDLE,
        val phase: RitualPhase = RitualPhase.ENTERING,
        val showHighFivePrompt: Boolean = false,
        val showSticker: Boolean = false,
        val earnedSticker: Sticker? = null,
        val showStarBurst: Boolean = false,
        val isComplete: Boolean = false
    )

    /**
     * The distinct steps of a ritual sequence.
     *
     * Opening flow: ENTERING -> GREETING -> HIGH_FIVE -> READY
     * Closing flow: CELEBRATING -> STICKER_REVEAL -> HIGH_FIVE -> FAREWELL
     */
    enum class RitualPhase {
        /** Mithu flying in from the side of the screen */
        ENTERING,
        /** Mithu waves and says "Namaste dost! Mithu aaya!" */
        GREETING,
        /** Waiting for the child to tap Mithu's wing for a high-five */
        HIGH_FIVE,
        /** Brief celebration after the high-five, then auto-navigate to the lesson */
        READY,
        /** Post-lesson celebration with "Bahut accha!" */
        CELEBRATING,
        /** Sticker card flips in with star burst effect */
        STICKER_REVEAL,
        /** Mithu waves goodbye with "Bye bye!" text */
        FAREWELL
    }

    private val _uiState = MutableStateFlow(RitualUiState())
    val uiState: StateFlow<RitualUiState> = _uiState.asStateFlow()

    /**
     * Starts the opening ritual sequence.
     *
     * Flow:
     * 1. ENTERING — Mithu flies in from the right (1 second animation)
     * 2. GREETING — Mithu waves and says "Namaste dost! Mithu aaya!" (2 seconds)
     * 3. HIGH_FIVE — Mithu extends wing, waits for child to tap
     * 4. READY — Celebration burst, then marks ritual as complete after 1.5 seconds
     */
    fun startOpeningRitual() {
        viewModelScope.launch {
            // Phase 1: Mithu enters the screen
            _uiState.update {
                it.copy(
                    phase = RitualPhase.ENTERING,
                    mithuMood = MithuMood.HAPPY
                )
            }
            delay(ENTERING_DURATION_MS)

            // Phase 2: Greeting with audio
            _uiState.update {
                it.copy(
                    phase = RitualPhase.GREETING,
                    mithuMood = MithuMood.WAVING
                )
            }

            // Fire-and-forget audio — don't block the visual flow
            launchAudioSequence(
                AudioCueSequence(
                    cues = listOf(
                        AudioCue.Play(
                            resId = AudioResources.getNamasteAudio(),
                            description = "Namaste dost! Mithu aaya!"
                        )
                    ),
                    label = "opening_greeting"
                )
            )

            delay(GREETING_DURATION_MS)

            // Phase 3: High-five prompt — wait for child's tap
            _uiState.update {
                it.copy(
                    phase = RitualPhase.HIGH_FIVE,
                    mithuMood = MithuMood.EXCITED,
                    showHighFivePrompt = true
                )
            }
            // Stays here until onHighFiveTap() is called
        }
    }

    /**
     * Starts the closing ritual sequence.
     *
     * Flow:
     * 1. CELEBRATING — "Bahut accha!" with dancing Mithu (2.5 seconds)
     * 2. STICKER_REVEAL — Sticker card flips in with star burst (2.5 seconds)
     *    (Skipped if no sticker is available for this lesson)
     * 3. HIGH_FIVE — "Mithu ko ek taali do!" — wait for child to tap
     * 4. FAREWELL — Mithu dances, then waves goodbye with "Bye bye!" (2 seconds)
     *
     * @param lessonId The lesson that was just completed, used to look up the earned sticker
     */
    fun startClosingRitual(lessonId: String) {
        viewModelScope.launch {
            // Load sticker data early so it's ready for the reveal
            val stickers = stickerRepository.getStickersForLesson(lessonId)
            val earnedSticker = stickers.firstOrNull()

            // Phase 1: Celebration
            _uiState.update {
                it.copy(
                    phase = RitualPhase.CELEBRATING,
                    mithuMood = MithuMood.CELEBRATING,
                    showStarBurst = true
                )
            }

            launchAudioSequence(
                AudioCueSequence(
                    cues = listOf(
                        AudioCue.Play(
                            resId = AudioResources.getEncouragementAudio(),
                            description = "Bahut accha!"
                        )
                    ),
                    label = "closing_celebration"
                )
            )

            delay(CELEBRATING_DURATION_MS)

            _uiState.update { it.copy(showStarBurst = false) }

            // Phase 2: Sticker reveal (only if a sticker was earned)
            if (earnedSticker != null) {
                _uiState.update {
                    it.copy(
                        phase = RitualPhase.STICKER_REVEAL,
                        mithuMood = MithuMood.EXCITED,
                        showSticker = true,
                        earnedSticker = earnedSticker,
                        showStarBurst = true
                    )
                }

                delay(STICKER_REVEAL_DURATION_MS)

                _uiState.update { it.copy(showStarBurst = false) }
            }

            // Phase 3: High-five prompt
            _uiState.update {
                it.copy(
                    phase = RitualPhase.HIGH_FIVE,
                    mithuMood = MithuMood.EXCITED,
                    showHighFivePrompt = true
                )
            }
            // Stays here until onHighFiveTap() is called
        }
    }

    /**
     * Called when the child taps Mithu's wing for a high-five.
     *
     * Only responds during the HIGH_FIVE phase — this prevents accidental taps
     * during other phases from disrupting the sequence.
     *
     * For the opening ritual: transitions to READY, then marks as complete.
     * For the closing ritual: transitions to FAREWELL with goodbye audio.
     */
    fun onHighFiveTap() {
        val currentState = _uiState.value
        if (currentState.phase != RitualPhase.HIGH_FIVE) return

        viewModelScope.launch {
            // Determine if this is an opening or closing ritual based on whether
            // a sticker was loaded (closing rituals always attempt sticker loading)
            val isClosingRitual = currentState.showSticker || currentState.earnedSticker != null

            if (isClosingRitual) {
                handleClosingHighFive()
            } else {
                handleOpeningHighFive()
            }
        }
    }

    /**
     * Handles the high-five tap during the opening ritual.
     * Triggers a star burst celebration and marks the ritual as complete.
     */
    private suspend fun handleOpeningHighFive() {
        _uiState.update {
            it.copy(
                phase = RitualPhase.READY,
                mithuMood = MithuMood.CELEBRATING,
                showHighFivePrompt = false,
                showStarBurst = true
            )
        }

        delay(READY_CELEBRATION_DURATION_MS)

        _uiState.update {
            it.copy(
                showStarBurst = false,
                isComplete = true
            )
        }
    }

    /**
     * Handles the high-five tap during the closing ritual.
     * Mithu dances briefly, then waves goodbye with audio.
     */
    private suspend fun handleClosingHighFive() {
        // Brief dance celebration after the tap
        _uiState.update {
            it.copy(
                phase = RitualPhase.FAREWELL,
                mithuMood = MithuMood.DANCING,
                showHighFivePrompt = false,
                showStarBurst = true
            )
        }

        launchAudioSequence(
            AudioCueSequence(
                cues = listOf(
                    AudioCue.Play(
                        resId = AudioResources.getByeByeAudio(),
                        description = "Bye bye!"
                    )
                ),
                label = "closing_farewell"
            )
        )

        delay(FAREWELL_DANCE_DURATION_MS)

        // Transition to waving for the final goodbye
        _uiState.update {
            it.copy(
                mithuMood = MithuMood.WAVING,
                showStarBurst = false
            )
        }

        delay(FAREWELL_WAVE_DURATION_MS)

        _uiState.update { it.copy(isComplete = true) }
    }

    /**
     * Launches an audio sequence in a fire-and-forget manner.
     * Audio playback should enhance the experience but never block visual transitions.
     */
    private fun launchAudioSequence(sequence: AudioCueSequence) {
        viewModelScope.launch {
            audioCueManager.playSequence(sequence)
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioCueManager.stop()
    }

    companion object {
        /** Duration for Mithu's entrance animation (flying in from the side) */
        internal const val ENTERING_DURATION_MS = 1000L

        /** Duration for the greeting phase (waving + namaste audio) */
        internal const val GREETING_DURATION_MS = 2000L

        /** Duration for the post-high-five celebration in the opening ritual */
        internal const val READY_CELEBRATION_DURATION_MS = 1500L

        /** Duration for the post-lesson celebration phase */
        internal const val CELEBRATING_DURATION_MS = 2500L

        /** Duration for the sticker reveal animation */
        internal const val STICKER_REVEAL_DURATION_MS = 2500L

        /** Duration for Mithu's dance after the closing high-five */
        internal const val FAREWELL_DANCE_DURATION_MS = 1500L

        /** Duration for Mithu's final wave before marking complete */
        internal const val FAREWELL_WAVE_DURATION_MS = 1500L
    }
}
