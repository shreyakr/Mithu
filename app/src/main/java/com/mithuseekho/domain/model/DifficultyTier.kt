package com.mithuseekho.domain.model

/**
 * Auto-adjusting difficulty tiers for practice/play phases.
 *
 * Promotion: 3 consecutive correct answers -> move up one tier
 * Demotion: 2 consecutive incorrect answers -> move down one tier
 * EASY is the floor, HARD is the ceiling.
 */
enum class DifficultyTier {
    EASY,    // 2 choices
    MEDIUM,  // 3-4 choices
    HARD;    // 5-6 choices

    /** Number of answer choices to show at this difficulty */
    val choiceCount: Int
        get() = when (this) {
            EASY -> 2
            MEDIUM -> 4
            HARD -> 6
        }

    /** Promote to next tier, or stay at HARD */
    fun promote(): DifficultyTier = when (this) {
        EASY -> MEDIUM
        MEDIUM -> HARD
        HARD -> HARD
    }

    /** Demote to previous tier, or stay at EASY */
    fun demote(): DifficultyTier = when (this) {
        EASY -> EASY
        MEDIUM -> EASY
        HARD -> MEDIUM
    }
}
