package com.mithuseekho.audio

import app.cash.turbine.turbineScope
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * Tests for [AudioCueManager] — the orchestrator that processes audio cue sequences.
 *
 * Uses a fake [AudioPlayerWrapper] that records which resources were played
 * and completes immediately, allowing us to test the sequencing logic
 * without real audio playback.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AudioCueManagerTest {

    /**
     * Fake player that tracks played resource IDs and completes instantly.
     * Allows tests to verify the correct resources were played in order.
     */
    private val playedResources = mutableListOf<Int>()
    private lateinit var playerWrapper: AudioPlayerWrapper
    private lateinit var manager: AudioCueManager

    @Before
    fun setUp() {
        playerWrapper = mockk(relaxed = true)
        coEvery { playerWrapper.playResource(any()) } coAnswers {
            playedResources.add(firstArg())
        }
        manager = AudioCueManager(playerWrapper)
    }

    // ── Sequence playback ordering ──────────────────────────────────────

    @Test
    fun `playSequence processes cues in order`() = runTest {
        val sequence = AudioCueSequence(
            cues = listOf(
                AudioCue.Play(resId = 1, description = "first"),
                AudioCue.Play(resId = 2, description = "second"),
                AudioCue.Play(resId = 3, description = "third")
            )
        )

        manager.playSequence(sequence)

        assertEquals(listOf(1, 2, 3), playedResources)
    }

    @Test
    fun `playSequence handles mixed cue types in correct order`() = runTest {
        val sequence = AudioCueSequence(
            cues = listOf(
                AudioCue.Play(resId = 10, description = "intro"),
                AudioCue.Pause(durationMs = 100),
                AudioCue.Play(resId = 20, description = "word")
            )
        )

        manager.playSequence(sequence)

        assertEquals(listOf(10, 20), playedResources)
    }

    // ── Empty sequence ──────────────────────────────────────────────────

    @Test
    fun `empty sequence immediately completes`() = runTest {
        val sequence = AudioCueSequence(cues = emptyList())

        manager.playSequence(sequence)

        assertEquals(AudioCueManager.PlaybackState.Completed, manager.playbackState.value)
        assertEquals(emptyList<Int>(), playedResources)
    }

    // ── WaitForUser pauses until interaction ────────────────────────────

    @Test
    fun `WaitForUser pauses execution until onUserInteracted is called`() = runTest {
        val sequence = AudioCueSequence(
            cues = listOf(
                AudioCue.Play(resId = 1, description = "before wait"),
                AudioCue.WaitForUser(promptDescription = "say it"),
                AudioCue.Play(resId = 2, description = "after wait")
            )
        )

        // Launch the sequence in a separate coroutine so we can interact mid-sequence
        val job = launch { manager.playSequence(sequence) }
        advanceUntilIdle()

        // At this point, cue 1 played but cue 2 should NOT have played yet
        assertEquals(listOf(1), playedResources)
        assertEquals(
            AudioCueManager.PlaybackState.WaitingForUser("say it"),
            manager.playbackState.value
        )

        // Now simulate user interaction
        manager.onUserInteracted()
        advanceUntilIdle()

        // After interaction, cue 2 should have played and sequence should be complete
        assertEquals(listOf(1, 2), playedResources)
        assertEquals(AudioCueManager.PlaybackState.Completed, manager.playbackState.value)

        job.join()
    }

    // ── State transitions ───────────────────────────────────────────────

    @Test
    fun `playbackState transitions correctly through full sequence`() = runTest {
        turbineScope {
            val states = manager.playbackState.testIn(backgroundScope)

            // Initial state
            assertEquals(AudioCueManager.PlaybackState.Idle, states.awaitItem())

            val sequence = AudioCueSequence(
                cues = listOf(
                    AudioCue.Play(resId = 1, description = "word"),
                    AudioCue.WaitForUser(promptDescription = "respond"),
                    AudioCue.Play(resId = 2, description = "encouragement")
                )
            )

            val job = launch { manager.playSequence(sequence) }
            advanceUntilIdle()

            // Should transition to Playing for cue 0
            assertEquals(
                AudioCueManager.PlaybackState.Playing(cueIndex = 0, totalCues = 3),
                states.awaitItem()
            )

            // Then WaitingForUser
            assertEquals(
                AudioCueManager.PlaybackState.WaitingForUser("respond"),
                states.awaitItem()
            )

            // Resume
            manager.onUserInteracted()
            advanceUntilIdle()

            // Playing cue 2
            assertEquals(
                AudioCueManager.PlaybackState.Playing(cueIndex = 2, totalCues = 3),
                states.awaitItem()
            )

            // Completed
            assertEquals(AudioCueManager.PlaybackState.Completed, states.awaitItem())

            job.join()
            states.cancel()
        }
    }

    // ── Stop cancels and resets ─────────────────────────────────────────

    @Test
    fun `stop cancels playback and resets to Idle`() = runTest {
        val sequence = AudioCueSequence(
            cues = listOf(
                AudioCue.Play(resId = 1, description = "first"),
                AudioCue.WaitForUser(promptDescription = "wait"),
                AudioCue.Play(resId = 2, description = "should not play")
            )
        )

        val job = launch { manager.playSequence(sequence) }
        advanceUntilIdle()

        // Sequence should be waiting for user
        assertEquals(
            AudioCueManager.PlaybackState.WaitingForUser("wait"),
            manager.playbackState.value
        )

        // Stop the sequence
        manager.stop()
        advanceUntilIdle()

        assertEquals(AudioCueManager.PlaybackState.Idle, manager.playbackState.value)
        // Only the first cue should have played
        assertEquals(listOf(1), playedResources)

        job.cancel()
    }

    @Test
    fun `stop calls playerWrapper stop`() = runTest {
        val sequence = AudioCueSequence(
            cues = listOf(
                AudioCue.Play(resId = 1, description = "playing"),
                AudioCue.WaitForUser(promptDescription = "wait")
            )
        )

        val job = launch { manager.playSequence(sequence) }
        advanceUntilIdle()

        manager.stop()

        verify { playerWrapper.stop() }

        job.cancel()
    }

    // ── skipCurrentCue ──────────────────────────────────────────────────

    @Test
    fun `skipCurrentCue advances past WaitForUser cue`() = runTest {
        val sequence = AudioCueSequence(
            cues = listOf(
                AudioCue.Play(resId = 1, description = "before"),
                AudioCue.WaitForUser(promptDescription = "skip me"),
                AudioCue.Play(resId = 2, description = "after")
            )
        )

        val job = launch { manager.playSequence(sequence) }
        advanceUntilIdle()

        // Verify we're waiting
        assertEquals(
            AudioCueManager.PlaybackState.WaitingForUser("skip me"),
            manager.playbackState.value
        )

        // Skip instead of interacting
        manager.skipCurrentCue()
        advanceUntilIdle()

        // Second cue should have played
        assertEquals(listOf(1, 2), playedResources)
        assertEquals(AudioCueManager.PlaybackState.Completed, manager.playbackState.value)

        job.join()
    }

    // ── onUserInteracted is no-op when not waiting ──────────────────────

    @Test
    fun `onUserInteracted is no-op when not in WaitForUser state`() = runTest {
        // Should not throw or change state
        manager.onUserInteracted()
        assertEquals(AudioCueManager.PlaybackState.Idle, manager.playbackState.value)
    }

    // ── Release delegates to player ─────────────────────────────────────

    @Test
    fun `release stops playback and releases player`() = runTest {
        manager.release()

        verify { playerWrapper.stop() }
        verify { playerWrapper.release() }
        assertEquals(AudioCueManager.PlaybackState.Idle, manager.playbackState.value)
    }

    // ── Multiple WaitForUser cues in one sequence ───────────────────────

    @Test
    fun `multiple WaitForUser cues each pause independently`() = runTest {
        val sequence = AudioCueSequence(
            cues = listOf(
                AudioCue.Play(resId = 1, description = "first word"),
                AudioCue.WaitForUser(promptDescription = "first wait"),
                AudioCue.Play(resId = 2, description = "second word"),
                AudioCue.WaitForUser(promptDescription = "second wait"),
                AudioCue.Play(resId = 3, description = "done")
            )
        )

        val job = launch { manager.playSequence(sequence) }
        advanceUntilIdle()

        // First wait
        assertEquals(
            AudioCueManager.PlaybackState.WaitingForUser("first wait"),
            manager.playbackState.value
        )
        assertEquals(listOf(1), playedResources)

        manager.onUserInteracted()
        advanceUntilIdle()

        // Second wait
        assertEquals(
            AudioCueManager.PlaybackState.WaitingForUser("second wait"),
            manager.playbackState.value
        )
        assertEquals(listOf(1, 2), playedResources)

        manager.onUserInteracted()
        advanceUntilIdle()

        // Complete
        assertEquals(listOf(1, 2, 3), playedResources)
        assertEquals(AudioCueManager.PlaybackState.Completed, manager.playbackState.value)

        job.join()
    }

    // ── Single cue sequences ────────────────────────────────────────────

    @Test
    fun `single Play cue completes normally`() = runTest {
        val sequence = AudioCueSequence(
            cues = listOf(AudioCue.Play(resId = 42, description = "only cue"))
        )

        manager.playSequence(sequence)

        assertEquals(listOf(42), playedResources)
        assertEquals(AudioCueManager.PlaybackState.Completed, manager.playbackState.value)
    }

    @Test
    fun `single Pause cue completes normally`() = runTest {
        val sequence = AudioCueSequence(
            cues = listOf(AudioCue.Pause(durationMs = 50))
        )

        manager.playSequence(sequence)

        assertEquals(emptyList<Int>(), playedResources)
        assertEquals(AudioCueManager.PlaybackState.Completed, manager.playbackState.value)
    }
}
