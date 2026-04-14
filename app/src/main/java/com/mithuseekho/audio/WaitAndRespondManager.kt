package com.mithuseekho.audio

/**
 * Higher-level manager that builds [AudioCueSequence]s for common lesson patterns.
 *
 * Implements the "wait and respond" teaching technique inspired by Ms. Rachel:
 * 1. Mithu says the word (with optional intro like "Yeh hai...")
 * 2. Mithu says "Bolo..." (say it)
 * 3. Sequence waits for the child to respond (tap, speak, etc.)
 * 4. Mithu gives encouragement ("Bahut accha!" or "Shabash!")
 *
 * This creates an active learning loop where the child is a participant,
 * not a passive listener. The wait step is what makes this effective —
 * it gives the child space to process and attempt the word.
 *
 * Usage:
 * ```kotlin
 * val sequence = waitAndRespondManager.buildTeachWordSequence(
 *     wordAudioResId = R.raw.audio_laal,
 *     introAudioResId = R.raw.audio_yeh_hai,
 *     boloAudioResId = R.raw.audio_bolo,
 *     encouragementAudioResId = R.raw.audio_shabash
 * )
 * waitAndRespondManager.playSequence(sequence)
 * ```
 *
 * @param audioCueManager The cue manager that handles actual playback orchestration
 */
class WaitAndRespondManager(private val audioCueManager: AudioCueManager) {

    companion object {
        /** Default pause duration (ms) between the intro and the "Bolo..." prompt. */
        private const val DEFAULT_PAUSE_AFTER_WORD_MS = 500L

        /** Short pause (ms) before encouragement, letting the moment breathe. */
        private const val DEFAULT_PAUSE_BEFORE_ENCOURAGEMENT_MS = 300L
    }

    /**
     * Builds a "teach word" sequence following the wait-and-respond pattern.
     *
     * Produced sequence:
     * 1. [introAudioResId] — "Yeh hai..." (optional, skipped if null)
     * 2. [wordAudioResId] — the Hindi word (e.g. "laal")
     * 3. Pause — breathing room for the child
     * 4. [boloAudioResId] — "Bolo..." (say it)
     * 5. WaitForUser — sequence pauses until child interacts
     * 6. [wordAudioResId] — repeat the word so child hears it again
     * 7. Short pause
     * 8. [encouragementAudioResId] — "Bahut accha!" or "Shabash!"
     *
     * @param wordAudioResId Audio for the target Hindi word
     * @param introAudioResId Optional intro phrase (e.g. "Yeh hai..."), null to skip
     * @param boloAudioResId Audio for "Bolo..." prompt
     * @param encouragementAudioResId Audio for positive reinforcement
     * @return An [AudioCueSequence] ready to be played
     */
    fun buildTeachWordSequence(
        wordAudioResId: Int,
        introAudioResId: Int? = null,
        boloAudioResId: Int,
        encouragementAudioResId: Int
    ): AudioCueSequence {
        val cues = buildList {
            // Step 1: Optional intro ("Yeh hai...")
            if (introAudioResId != null) {
                add(AudioCue.Play(introAudioResId, description = "intro"))
            }

            // Step 2: The word itself
            add(AudioCue.Play(wordAudioResId, description = "word"))

            // Step 3: Pause to let the child process
            add(AudioCue.Pause(DEFAULT_PAUSE_AFTER_WORD_MS))

            // Step 4: "Bolo..." prompt
            add(AudioCue.Play(boloAudioResId, description = "bolo prompt"))

            // Step 5: Wait for the child to respond
            add(AudioCue.WaitForUser(promptDescription = "say the word"))

            // Step 6: Repeat the word so the child hears it again
            add(AudioCue.Play(wordAudioResId, description = "word repeat"))

            // Step 7: Brief pause before encouragement
            add(AudioCue.Pause(DEFAULT_PAUSE_BEFORE_ENCOURAGEMENT_MS))

            // Step 8: Encouragement
            add(AudioCue.Play(encouragementAudioResId, description = "encouragement"))
        }

        return AudioCueSequence(cues = cues, label = "teach-word")
    }

    /**
     * Builds a "practice question" sequence for recall exercises.
     *
     * Produced sequence:
     * 1. [questionAudioResId] — "Laal kahan hai?" (Where is red?)
     * 2. WaitForUser — child taps on the correct answer
     *
     * The result audio (correct/incorrect) is NOT part of this sequence because
     * it depends on which answer the child selects. The calling code should play
     * the result audio separately after evaluating the child's response.
     *
     * @param questionAudioResId Audio for the question prompt
     * @return An [AudioCueSequence] ready to be played
     */
    fun buildPracticeQuestionSequence(
        questionAudioResId: Int
    ): AudioCueSequence {
        val cues = listOf(
            AudioCue.Play(questionAudioResId, description = "question"),
            AudioCue.WaitForUser(promptDescription = "tap the correct answer")
        )

        return AudioCueSequence(cues = cues, label = "practice-question")
    }

    /**
     * Delegates to [AudioCueManager.playSequence] for convenience.
     * Plays the given sequence from start to finish.
     */
    suspend fun playSequence(sequence: AudioCueSequence) =
        audioCueManager.playSequence(sequence)

    /**
     * Delegates to [AudioCueManager.onUserInteracted].
     * Call this when the child interacts during a WaitForUser cue.
     */
    fun onUserInteracted() = audioCueManager.onUserInteracted()
}
