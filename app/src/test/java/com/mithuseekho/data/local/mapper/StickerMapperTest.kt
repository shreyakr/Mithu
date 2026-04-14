package com.mithuseekho.data.local.mapper

import com.mithuseekho.data.local.entity.StickerEntity
import com.mithuseekho.domain.model.Sticker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StickerMapperTest {

    @Test
    fun `Sticker round-trip preserves all fields`() {
        val domain = Sticker(
            id = "sticker_1",
            lessonId = "lesson_1",
            imageResName = "ic_sticker_parrot",
            nameHindi = "तोता",
            isNew = true
        )

        val roundTripped = domain.toEntity().toDomain()

        assertEquals(domain, roundTripped)
    }

    @Test
    fun `Sticker round-trip with isNew false`() {
        val domain = Sticker(
            id = "sticker_seen",
            lessonId = "lesson_2",
            imageResName = "ic_sticker_mango",
            nameHindi = "आम",
            isNew = false
        )

        val roundTripped = domain.toEntity().toDomain()

        assertEquals(domain, roundTripped)
        assertFalse(roundTripped.isNew)
    }

    @Test
    fun `StickerEntity toDomain maps all fields correctly`() {
        val entity = StickerEntity(
            id = "sticker_entity",
            lessonId = "lesson_3",
            imageResName = "ic_sticker_elephant",
            nameHindi = "हाथी",
            isNew = true
        )

        val domain = entity.toDomain()

        assertEquals("sticker_entity", domain.id)
        assertEquals("lesson_3", domain.lessonId)
        assertEquals("ic_sticker_elephant", domain.imageResName)
        assertEquals("हाथी", domain.nameHindi)
        assertTrue(domain.isNew)
    }

    @Test
    fun `Sticker toEntity maps all fields correctly`() {
        val domain = Sticker(
            id = "sticker_domain",
            lessonId = "lesson_4",
            imageResName = "ic_sticker_peacock",
            nameHindi = "मोर",
            isNew = false
        )

        val entity = domain.toEntity()

        assertEquals("sticker_domain", entity.id)
        assertEquals("lesson_4", entity.lessonId)
        assertEquals("ic_sticker_peacock", entity.imageResName)
        assertEquals("मोर", entity.nameHindi)
        assertFalse(entity.isNew)
    }

    @Test
    fun `Sticker with Hindi characters round-trips correctly`() {
        val domain = Sticker(
            id = "sticker_hindi",
            lessonId = "lesson_5",
            imageResName = "ic_sticker_lotus",
            nameHindi = "कमल का फूल",
            isNew = true
        )

        val roundTripped = domain.toEntity().toDomain()

        assertEquals("कमल का फूल", roundTripped.nameHindi)
    }

    @Test
    fun `Sticker with default isNew round-trips`() {
        // Default isNew = true in domain model
        val domain = Sticker(
            id = "sticker_default",
            lessonId = "lesson_6",
            imageResName = "ic_sticker_star",
            nameHindi = "तारा"
        )

        val roundTripped = domain.toEntity().toDomain()

        assertEquals(domain, roundTripped)
        assertTrue(roundTripped.isNew)
    }
}
