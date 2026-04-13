package com.mithuseekho.domain.model

import org.junit.Assert.*
import org.junit.Test

class LessonBatchTest {

    private fun makeWord(id: String = "test_word") = LessonWord(
        id = id,
        hindiWord = "टेस्ट",
        hindiTransliteration = "test",
        englishWord = "Test",
        audioResName = "audio_test",
        imageResName = "img_test"
    )

    @Test
    fun `batch requires at least one word`() {
        try {
            LessonBatch(batchIndex = 0, words = emptyList())
            fail("Should throw IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("at least one word"))
        }
    }

    @Test
    fun `batch rejects more than 5 words`() {
        val words = (1..6).map { makeWord("word_$it") }
        try {
            LessonBatch(batchIndex = 0, words = words)
            fail("Should throw IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("5 words"))
        }
    }

    @Test
    fun `batch accepts 1 to 5 words`() {
        for (count in 1..5) {
            val words = (1..count).map { makeWord("word_$it") }
            val batch = LessonBatch(batchIndex = 0, words = words)
            assertEquals(count, batch.words.size)
        }
    }
}
