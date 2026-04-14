package com.mithuseekho.audio

/**
 * An ordered list of [AudioCue]s that form a complete instructional sequence.
 *
 * A sequence represents one teaching moment — for example, introducing a new word:
 * ```
 * [Play("yeh hai"), Play("laal"), Pause(500), WaitForUser("say laal"), Play("bahut accha!")]
 * ```
 *
 * Sequences are immutable data objects. Build them using [WaitAndRespondManager] for
 * common lesson patterns, or construct them directly for custom flows.
 *
 * @param cues The ordered list of audio cues to process
 * @param label A human-readable label for debugging and logging, e.g. "teach: laal"
 */
data class AudioCueSequence(
    val cues: List<AudioCue>,
    val label: String = ""
) {
    /** Number of cues in this sequence. */
    val size: Int get() = cues.size

    /** Returns true if this sequence contains no cues. */
    fun isEmpty(): Boolean = cues.isEmpty()

    /** Returns true if this sequence contains at least one cue. */
    fun isNotEmpty(): Boolean = cues.isNotEmpty()

    /**
     * Returns a new sequence with the given [cue] appended.
     * Useful for building sequences incrementally.
     */
    operator fun plus(cue: AudioCue): AudioCueSequence =
        copy(cues = cues + cue)
}
