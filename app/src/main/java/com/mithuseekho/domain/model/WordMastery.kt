package com.mithuseekho.domain.model

/**
 * Three-bucket spaced repetition system for word mastery.
 *
 * NEW: Word has not been practiced yet
 * LEARNING: Word has been attempted but not yet mastered (fewer than 3 consecutive correct)
 * KNOWN: Word has been answered correctly 3 times consecutively
 */
enum class WordMastery {
    NEW,
    LEARNING,
    KNOWN
}
