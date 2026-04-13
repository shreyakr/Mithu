package com.mithuseekho.domain.model

/**
 * A batch of words introduced together in the Learn phase.
 * Each lesson is split into batches (typically 3-4 words each)
 * with a silly Mithu moment between batches.
 *
 * @param batchIndex Zero-based index of this batch within the lesson
 * @param words The words in this batch
 */
data class LessonBatch(
    val batchIndex: Int,
    val words: List<LessonWord>
) {
    init {
        require(words.isNotEmpty()) { "Batch must contain at least one word" }
        require(words.size <= 5) { "Batch should not exceed 5 words to avoid cognitive overload" }
    }
}
