package com.mithuseekho.domain.model

import org.junit.Assert.*
import org.junit.Test

class DifficultyTierTest {

    @Test
    fun `EASY tier provides 2 choices`() {
        assertEquals(2, DifficultyTier.EASY.choiceCount)
    }

    @Test
    fun `MEDIUM tier provides 4 choices`() {
        assertEquals(4, DifficultyTier.MEDIUM.choiceCount)
    }

    @Test
    fun `HARD tier provides 6 choices`() {
        assertEquals(6, DifficultyTier.HARD.choiceCount)
    }

    @Test
    fun `promote EASY goes to MEDIUM`() {
        assertEquals(DifficultyTier.MEDIUM, DifficultyTier.EASY.promote())
    }

    @Test
    fun `promote MEDIUM goes to HARD`() {
        assertEquals(DifficultyTier.HARD, DifficultyTier.MEDIUM.promote())
    }

    @Test
    fun `promote HARD stays at HARD`() {
        assertEquals(DifficultyTier.HARD, DifficultyTier.HARD.promote())
    }

    @Test
    fun `demote HARD goes to MEDIUM`() {
        assertEquals(DifficultyTier.MEDIUM, DifficultyTier.HARD.demote())
    }

    @Test
    fun `demote MEDIUM goes to EASY`() {
        assertEquals(DifficultyTier.EASY, DifficultyTier.MEDIUM.demote())
    }

    @Test
    fun `demote EASY stays at EASY`() {
        assertEquals(DifficultyTier.EASY, DifficultyTier.EASY.demote())
    }
}
