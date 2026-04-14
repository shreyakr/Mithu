package com.mithuseekho.audio

/**
 * Represents a single audio event in a sequence.
 *
 * The audio system processes cues sequentially to create interactive teaching moments.
 * Each cue type maps to a distinct behavior:
 * - [Play]: plays an audio resource file to completion
 * - [Pause]: inserts a silent gap between audio events
 * - [WaitForUser]: suspends the sequence until the child interacts
 *
 * This sealed class ensures exhaustive handling — every cue type must be addressed
 * by the playback engine, making it impossible to silently skip a new cue type.
 */
sealed class AudioCue {

    /**
     * Play an audio resource file to completion.
     *
     * @param resId Android raw resource ID (R.raw.audio_xxx)
     * @param description Human-readable label for debugging and logging,
     *                    e.g. "word: laal" or "encouragement: shabash"
     */
    data class Play(val resId: Int, val description: String = "") : AudioCue()

    /**
     * Pause for a fixed duration before the next cue.
     *
     * Used to insert natural breathing room between audio clips,
     * giving the child time to process what they heard.
     *
     * @param durationMs Pause duration in milliseconds. Must be non-negative.
     */
    data class Pause(val durationMs: Long) : AudioCue() {
        init {
            require(durationMs >= 0) { "Pause duration must be non-negative, was $durationMs" }
        }
    }

    /**
     * Wait for the child to interact before continuing the sequence.
     *
     * This is the core of the "wait and respond" teaching technique:
     * Mithu says "Bolo..." (say it), then the sequence pauses here
     * until the child taps or speaks, creating an active learning moment.
     *
     * @param promptDescription Describes what interaction is expected,
     *                          e.g. "say laal" or "tap the red color"
     */
    data class WaitForUser(val promptDescription: String = "") : AudioCue()
}
