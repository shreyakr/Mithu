package com.mithuseekho.domain.model

/**
 * A complete lesson consisting of batches of words and game configurations.
 *
 * @param id Unique lesson identifier (e.g., "colors")
 * @param titleHindi Hindi title in Devanagari (e.g., "रंग")
 * @param titleEnglish English title (e.g., "Colors")
 * @param levelNumber Which level this lesson belongs to (1-based)
 * @param orderInLevel Position within the level (0-based)
 * @param batches Ordered list of word batches for the Learn phase
 * @param gameTypes Which games are available in the Play phase
 * @param stickerRewardId ID of the sticker awarded on completion
 * @param iconResName Resource name for the lesson icon on the tree
 */
data class Lesson(
    val id: String,
    val titleHindi: String,
    val titleEnglish: String,
    val levelNumber: Int,
    val orderInLevel: Int,
    val batches: List<LessonBatch>,
    val gameTypes: List<GameType>,
    val stickerRewardId: String,
    val iconResName: String
) {
    /** All words across all batches */
    val allWords: List<LessonWord>
        get() = batches.flatMap { it.words }

    /** Total number of words in this lesson */
    val wordCount: Int
        get() = allWords.size

    init {
        require(batches.isNotEmpty()) { "Lesson must have at least one batch" }
        require(gameTypes.isNotEmpty()) { "Lesson must have at least one game type" }
    }
}
