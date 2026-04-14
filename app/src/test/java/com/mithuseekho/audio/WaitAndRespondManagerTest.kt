package com.mithuseekho.audio

import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Tests for [WaitAndRespondManager] — verifies that the teaching sequences
 * are built with the correct cue types in the correct order.
 *
 * These tests validate the pedagogical structure of the "wait and respond" technique:
 * the sequence must follow the pattern of introduce -> prompt -> wait -> reinforce.
 */
class WaitAndRespondManagerTest {

    private lateinit var audioCueManager: AudioCueManager
    private lateinit var manager: WaitAndRespondManager

    // Test resource IDs (arbitrary integers since we're testing structure, not playback)
    private val wordResId = 100
    private val introResId = 200
    private val boloResId = 300
    private val encouragementResId = 400
    private val questionResId = 500

    @Before
    fun setUp() {
        // We only need a mock here since we're testing sequence building, not playback
        audioCueManager = AudioCueManager(mockk(relaxed = true))
        manager = WaitAndRespondManager(audioCueManager)
    }

    // ── buildTeachWordSequence ──────────────────────────────────────────

    @Test
    fun `buildTeachWordSequence with intro produces correct cue order`() {
        val sequence = manager.buildTeachWordSequence(
            wordAudioResId = wordResId,
            introAudioResId = introResId,
            boloAudioResId = boloResId,
            encouragementAudioResId = encouragementResId
        )

        // Expected order: intro -> word -> pause -> bolo -> wait -> word -> pause -> encouragement
        assertEquals(8, sequence.size)
        assertEquals("teach-word", sequence.label)

        val cues = sequence.cues

        // Step 1: Intro
        assertTrue("Cue 0 should be Play (intro)", cues[0] is AudioCue.Play)
        assertEquals(introResId, (cues[0] as AudioCue.Play).resId)

        // Step 2: Word
        assertTrue("Cue 1 should be Play (word)", cues[1] is AudioCue.Play)
        assertEquals(wordResId, (cues[1] as AudioCue.Play).resId)

        // Step 3: Pause
        assertTrue("Cue 2 should be Pause", cues[2] is AudioCue.Pause)

        // Step 4: Bolo prompt
        assertTrue("Cue 3 should be Play (bolo)", cues[3] is AudioCue.Play)
        assertEquals(boloResId, (cues[3] as AudioCue.Play).resId)

        // Step 5: Wait for child
        assertTrue("Cue 4 should be WaitForUser", cues[4] is AudioCue.WaitForUser)

        // Step 6: Word repeated
        assertTrue("Cue 5 should be Play (word repeat)", cues[5] is AudioCue.Play)
        assertEquals(wordResId, (cues[5] as AudioCue.Play).resId)

        // Step 7: Pause before encouragement
        assertTrue("Cue 6 should be Pause", cues[6] is AudioCue.Pause)

        // Step 8: Encouragement
        assertTrue("Cue 7 should be Play (encouragement)", cues[7] is AudioCue.Play)
        assertEquals(encouragementResId, (cues[7] as AudioCue.Play).resId)
    }

    @Test
    fun `buildTeachWordSequence without intro skips intro cue`() {
        val sequence = manager.buildTeachWordSequence(
            wordAudioResId = wordResId,
            introAudioResId = null,  // no intro
            boloAudioResId = boloResId,
            encouragementAudioResId = encouragementResId
        )

        // Without intro: word -> pause -> bolo -> wait -> word -> pause -> encouragement
        assertEquals(7, sequence.size)

        // First cue should be the word, not an intro
        assertTrue("First cue should be Play (word)", sequence.cues[0] is AudioCue.Play)
        assertEquals(wordResId, (sequence.cues[0] as AudioCue.Play).resId)
    }

    @Test
    fun `buildTeachWordSequence contains exactly one WaitForUser`() {
        val sequence = manager.buildTeachWordSequence(
            wordAudioResId = wordResId,
            introAudioResId = introResId,
            boloAudioResId = boloResId,
            encouragementAudioResId = encouragementResId
        )

        val waitCues = sequence.cues.filterIsInstance<AudioCue.WaitForUser>()
        assertEquals(
            "Teach sequence should have exactly one wait point",
            1,
            waitCues.size
        )
    }

    @Test
    fun `buildTeachWordSequence word plays twice`() {
        val sequence = manager.buildTeachWordSequence(
            wordAudioResId = wordResId,
            introAudioResId = introResId,
            boloAudioResId = boloResId,
            encouragementAudioResId = encouragementResId
        )

        val wordPlays = sequence.cues
            .filterIsInstance<AudioCue.Play>()
            .filter { it.resId == wordResId }

        assertEquals(
            "Word should be played twice (initial + reinforcement)",
            2,
            wordPlays.size
        )
    }

    @Test
    fun `buildTeachWordSequence encouragement comes after wait`() {
        val sequence = manager.buildTeachWordSequence(
            wordAudioResId = wordResId,
            introAudioResId = introResId,
            boloAudioResId = boloResId,
            encouragementAudioResId = encouragementResId
        )

        val waitIndex = sequence.cues.indexOfFirst { it is AudioCue.WaitForUser }
        val encouragementIndex = sequence.cues.indexOfLast {
            it is AudioCue.Play && it.resId == encouragementResId
        }

        assertTrue(
            "Encouragement must come after the wait-for-user cue",
            encouragementIndex > waitIndex
        )
    }

    // ── buildPracticeQuestionSequence ────────────────────────────────────

    @Test
    fun `buildPracticeQuestionSequence produces correct cue order`() {
        val sequence = manager.buildPracticeQuestionSequence(
            questionAudioResId = questionResId
        )

        assertEquals(2, sequence.size)
        assertEquals("practice-question", sequence.label)

        // Step 1: Question audio
        assertTrue("Cue 0 should be Play (question)", sequence.cues[0] is AudioCue.Play)
        assertEquals(questionResId, (sequence.cues[0] as AudioCue.Play).resId)

        // Step 2: Wait for answer
        assertTrue("Cue 1 should be WaitForUser", sequence.cues[1] is AudioCue.WaitForUser)
    }

    @Test
    fun `buildPracticeQuestionSequence contains exactly one WaitForUser`() {
        val sequence = manager.buildPracticeQuestionSequence(
            questionAudioResId = questionResId
        )

        val waitCues = sequence.cues.filterIsInstance<AudioCue.WaitForUser>()
        assertEquals(1, waitCues.size)
    }

    @Test
    fun `buildPracticeQuestionSequence is not empty`() {
        val sequence = manager.buildPracticeQuestionSequence(
            questionAudioResId = questionResId
        )

        assertTrue(sequence.isNotEmpty())
    }

    // ── AudioCueSequence data class behavior ────────────────────────────

    @Test
    fun `AudioCueSequence plus operator appends cue`() {
        val sequence = AudioCueSequence(
            cues = listOf(AudioCue.Play(resId = 1)),
            label = "test"
        )

        val extended = sequence + AudioCue.Pause(durationMs = 200)

        assertEquals(2, extended.size)
        assertTrue(extended.cues[1] is AudioCue.Pause)
    }

    @Test
    fun `AudioCueSequence isEmpty and isNotEmpty work correctly`() {
        val empty = AudioCueSequence(cues = emptyList())
        val nonEmpty = AudioCueSequence(cues = listOf(AudioCue.Play(resId = 1)))

        assertTrue(empty.isEmpty())
        assertTrue(!empty.isNotEmpty())
        assertTrue(nonEmpty.isNotEmpty())
        assertTrue(!nonEmpty.isEmpty())
    }

    // ── AudioCue.Pause validation ───────────────────────────────────────

    @Test(expected = IllegalArgumentException::class)
    fun `AudioCue Pause rejects negative duration`() {
        AudioCue.Pause(durationMs = -1)
    }

    @Test
    fun `AudioCue Pause allows zero duration`() {
        val pause = AudioCue.Pause(durationMs = 0)
        assertEquals(0L, pause.durationMs)
    }
}
