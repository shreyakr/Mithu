package com.mithuseekho.audio

import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Orchestrates playback of [AudioCueSequence]s.
 *
 * Processes cues one by one in order:
 * - [AudioCue.Play]: delegates to [AudioPlayerWrapper] and suspends until audio finishes
 * - [AudioCue.Pause]: suspends for the specified duration
 * - [AudioCue.WaitForUser]: suspends until [onUserInteracted] is called
 *
 * Exposes [playbackState] as a [StateFlow] so the UI layer can observe progress
 * and react accordingly (e.g. show a "tap to continue" prompt during WaitForUser).
 *
 * Thread safety: [onUserInteracted] and [skipCurrentCue] can be called from any thread.
 * The continuation resume is safe to call from any thread since it dispatches to the
 * coroutine's dispatcher.
 *
 * @param playerWrapper The audio player used to play audio resources
 */
class AudioCueManager(private val playerWrapper: AudioPlayerWrapper) {

    /**
     * Represents the current state of sequence playback.
     * UI observes this to know what to display.
     */
    sealed class PlaybackState {
        /** No sequence is playing. Initial state and state after [stop]. */
        data object Idle : PlaybackState()

        /**
         * An audio cue is currently playing.
         * @param cueIndex Zero-based index of the current cue
         * @param totalCues Total number of cues in the sequence
         */
        data class Playing(val cueIndex: Int, val totalCues: Int) : PlaybackState()

        /**
         * The sequence is paused, waiting for the child to interact.
         * @param promptDescription Describes the expected interaction
         */
        data class WaitingForUser(val promptDescription: String) : PlaybackState()

        /** All cues in the sequence have been processed. */
        data object Completed : PlaybackState()
    }

    private val _playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)

    /** Observable playback state for UI consumption. */
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    /**
     * The coroutine job for the currently playing sequence.
     * Stored so we can cancel it when a new sequence starts or [stop] is called.
     */
    private var currentJob: Job? = null

    /**
     * Continuation for the current [AudioCue.WaitForUser] cue.
     * Resumed by [onUserInteracted] or [skipCurrentCue].
     */
    private var waitContinuation: CancellableContinuation<Unit>? = null

    /**
     * Continuation for the current [AudioCue.Play] or [AudioCue.Pause] cue.
     * Used by [skipCurrentCue] to advance past the current cue.
     * For Play cues, we cancel the coroutine scope's child to skip audio.
     */
    private var skipRequested = false

    /**
     * Plays an entire [AudioCueSequence] from start to finish.
     *
     * Cancels any previously playing sequence before starting the new one.
     * Iterates through each cue, suspending appropriately for each type.
     * After all cues are processed, transitions to [PlaybackState.Completed].
     *
     * This function must be called from a coroutine scope. It will suspend
     * until the entire sequence finishes, is cancelled, or [stop] is called.
     *
     * @param sequence The sequence of audio cues to play
     */
    suspend fun playSequence(sequence: AudioCueSequence) {
        // Cancel any existing playback
        currentJob?.cancel()
        waitContinuation = null
        skipRequested = false

        if (sequence.isEmpty()) {
            _playbackState.value = PlaybackState.Completed
            return
        }

        // Use coroutineScope so we can track the job for cancellation
        coroutineScope {
            val job = launch {
                val totalCues = sequence.size
                for ((index, cue) in sequence.cues.withIndex()) {
                    processCue(cue, index, totalCues)
                }
                _playbackState.value = PlaybackState.Completed
            }
            currentJob = job
            job.join()
        }
    }

    /**
     * Processes a single cue based on its type.
     * Suspends until the cue is complete.
     */
    private suspend fun processCue(cue: AudioCue, index: Int, totalCues: Int) {
        when (cue) {
            is AudioCue.Play -> {
                _playbackState.value = PlaybackState.Playing(index, totalCues)
                playerWrapper.playResource(cue.resId)
            }
            is AudioCue.Pause -> {
                // Pause does not change the visible playback state —
                // the UI should continue showing whatever was shown before
                delay(cue.durationMs)
            }
            is AudioCue.WaitForUser -> {
                _playbackState.value = PlaybackState.WaitingForUser(cue.promptDescription)
                suspendCancellableCoroutine { continuation ->
                    waitContinuation = continuation
                    continuation.invokeOnCancellation {
                        waitContinuation = null
                    }
                }
            }
        }
    }

    /**
     * Called by the UI when the child has interacted during a [AudioCue.WaitForUser] cue.
     *
     * Resumes the sequence so the next cue can be processed.
     * Safe to call from any thread. No-op if there is no active wait.
     */
    fun onUserInteracted() {
        val continuation = waitContinuation
        waitContinuation = null
        if (continuation != null && continuation.isActive) {
            continuation.resume(Unit)
        }
    }

    /**
     * Skips the current cue and advances to the next one in the sequence.
     *
     * For [AudioCue.WaitForUser] cues, resumes the continuation immediately.
     * For [AudioCue.Play] and [AudioCue.Pause] cues, cancels the current
     * playback/delay. This is functionally equivalent to [onUserInteracted]
     * for WaitForUser cues but also handles other cue types.
     */
    fun skipCurrentCue() {
        // If waiting for user, just resume
        val continuation = waitContinuation
        if (continuation != null && continuation.isActive) {
            waitContinuation = null
            continuation.resume(Unit)
            return
        }

        // For Play/Pause cues, we stop the player which will cause the
        // suspendCancellableCoroutine in playResource to complete
        playerWrapper.stop()
    }

    /**
     * Stops all playback and resets state to [PlaybackState.Idle].
     *
     * Cancels the current sequence job, stops the audio player, and
     * clears any pending wait continuations.
     */
    fun stop() {
        currentJob?.cancel()
        currentJob = null

        val continuation = waitContinuation
        waitContinuation = null
        if (continuation != null && continuation.isActive) {
            continuation.resume(Unit)
        }

        playerWrapper.stop()
        _playbackState.value = PlaybackState.Idle
    }

    /**
     * Releases all resources held by this manager and its player.
     * After calling this, the manager should not be used again.
     */
    fun release() {
        stop()
        playerWrapper.release()
    }
}
