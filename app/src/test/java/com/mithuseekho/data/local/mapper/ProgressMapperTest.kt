package com.mithuseekho.data.local.mapper

import com.mithuseekho.data.local.entity.LessonProgressEntity
import com.mithuseekho.data.local.entity.WordProgressEntity
import com.mithuseekho.domain.model.DifficultyTier
import com.mithuseekho.domain.model.GameType
import com.mithuseekho.domain.model.LessonPhase
import com.mithuseekho.domain.model.LessonProgress
import com.mithuseekho.domain.model.WordMastery
import com.mithuseekho.domain.model.WordProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressMapperTest {

    // ── LessonProgress round-trip ───────────────────────────────────────

    @Test
    fun `LessonProgress round-trip preserves all fields`() {
        val domain = LessonProgress(
            lessonId = "lesson_1",
            currentPhase = LessonPhase.PRACTICE,
            isCompleted = false,
            currentBatchIndex = 2,
            practiceRoundsCompleted = 3,
            gamesCompleted = listOf(GameType.I_SPY, GameType.MEMORY_MATCH),
            currentDifficulty = DifficultyTier.MEDIUM,
            consecutiveCorrect = 1,
            consecutiveIncorrect = 0
        )

        val roundTripped = domain.toEntity().toDomain()

        assertEquals(domain, roundTripped)
    }

    @Test
    fun `LessonProgress round-trip with default values`() {
        val domain = LessonProgress(lessonId = "lesson_defaults")

        val roundTripped = domain.toEntity().toDomain()

        assertEquals(domain, roundTripped)
    }

    @Test
    fun `LessonProgress round-trip with empty gamesCompleted`() {
        val domain = LessonProgress(
            lessonId = "lesson_no_games",
            gamesCompleted = emptyList()
        )

        val roundTripped = domain.toEntity().toDomain()

        assertEquals(emptyList<GameType>(), roundTripped.gamesCompleted)
        assertEquals(domain, roundTripped)
    }

    @Test
    fun `LessonProgress round-trip with all games completed`() {
        val allGames = GameType.entries.toList()
        val domain = LessonProgress(
            lessonId = "lesson_all_games",
            gamesCompleted = allGames
        )

        val roundTripped = domain.toEntity().toDomain()

        assertEquals(allGames, roundTripped.gamesCompleted)
    }

    @Test
    fun `LessonProgress entity stores enums as String names`() {
        val domain = LessonProgress(
            lessonId = "lesson_enum_check",
            currentPhase = LessonPhase.PLAY,
            currentDifficulty = DifficultyTier.HARD
        )

        val entity = domain.toEntity()

        assertEquals("PLAY", entity.currentPhase)
        assertEquals("HARD", entity.currentDifficulty)
    }

    @Test
    fun `LessonProgress entity stores gamesCompleted as CSV`() {
        val domain = LessonProgress(
            lessonId = "lesson_csv",
            gamesCompleted = listOf(GameType.COLOR_SORT, GameType.DRAG_AND_DROP)
        )

        val entity = domain.toEntity()

        assertEquals("COLOR_SORT,DRAG_AND_DROP", entity.gamesCompleted)
    }

    @Test
    fun `LessonProgressEntity with all phases maps correctly`() {
        for (phase in LessonPhase.entries) {
            val entity = LessonProgressEntity(
                lessonId = "lesson_phase_$phase",
                currentPhase = phase.name,
                isCompleted = false,
                currentBatchIndex = 0,
                practiceRoundsCompleted = 0,
                gamesCompleted = "",
                currentDifficulty = DifficultyTier.EASY.name,
                consecutiveCorrect = 0,
                consecutiveIncorrect = 0
            )
            assertEquals(phase, entity.toDomain().currentPhase)
        }
    }

    @Test
    fun `LessonProgressEntity with all difficulty tiers maps correctly`() {
        for (tier in DifficultyTier.entries) {
            val entity = LessonProgressEntity(
                lessonId = "lesson_tier_$tier",
                currentPhase = LessonPhase.LEARN.name,
                isCompleted = false,
                currentBatchIndex = 0,
                practiceRoundsCompleted = 0,
                gamesCompleted = "",
                currentDifficulty = tier.name,
                consecutiveCorrect = 0,
                consecutiveIncorrect = 0
            )
            assertEquals(tier, entity.toDomain().currentDifficulty)
        }
    }

    @Test
    fun `LessonProgress completed state round-trips`() {
        val domain = LessonProgress(
            lessonId = "lesson_done",
            currentPhase = LessonPhase.PLAY,
            isCompleted = true,
            currentBatchIndex = 5,
            practiceRoundsCompleted = 10,
            gamesCompleted = listOf(GameType.I_SPY, GameType.COLOR_SORT, GameType.MEMORY_MATCH, GameType.DRAG_AND_DROP),
            currentDifficulty = DifficultyTier.HARD,
            consecutiveCorrect = 2,
            consecutiveIncorrect = 0
        )

        val roundTripped = domain.toEntity().toDomain()

        assertEquals(domain, roundTripped)
        assertTrue(roundTripped.isCompleted)
    }

    // ── WordProgress round-trip ─────────────────────────────────────────

    @Test
    fun `WordProgress round-trip preserves all fields`() {
        val domain = WordProgress(
            wordId = "word_apple",
            lessonId = "lesson_1",
            mastery = WordMastery.LEARNING,
            consecutiveCorrect = 2,
            totalAttempts = 5,
            totalCorrect = 3
        )

        val roundTripped = domain.toEntity().toDomain()

        assertEquals(domain, roundTripped)
    }

    @Test
    fun `WordProgress round-trip with default values`() {
        val domain = WordProgress(
            wordId = "word_new",
            lessonId = "lesson_1"
        )

        val roundTripped = domain.toEntity().toDomain()

        assertEquals(domain, roundTripped)
    }

    @Test
    fun `WordProgress entity stores mastery as String name`() {
        val domain = WordProgress(
            wordId = "word_known",
            lessonId = "lesson_1",
            mastery = WordMastery.KNOWN
        )

        val entity = domain.toEntity()

        assertEquals("KNOWN", entity.mastery)
    }

    @Test
    fun `WordProgressEntity with all mastery levels maps correctly`() {
        for (mastery in WordMastery.entries) {
            val entity = WordProgressEntity(
                wordId = "word_mastery_$mastery",
                lessonId = "lesson_1",
                mastery = mastery.name,
                consecutiveCorrect = 0,
                totalAttempts = 0,
                totalCorrect = 0
            )
            assertEquals(mastery, entity.toDomain().mastery)
        }
    }

    @Test
    fun `WordProgress with high attempt counts round-trips`() {
        val domain = WordProgress(
            wordId = "word_practiced",
            lessonId = "lesson_1",
            mastery = WordMastery.KNOWN,
            consecutiveCorrect = 3,
            totalAttempts = 100,
            totalCorrect = 85
        )

        val roundTripped = domain.toEntity().toDomain()

        assertEquals(domain, roundTripped)
    }
}
