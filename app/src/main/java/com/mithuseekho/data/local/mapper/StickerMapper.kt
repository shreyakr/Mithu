package com.mithuseekho.data.local.mapper

import com.mithuseekho.data.local.entity.StickerEntity
import com.mithuseekho.domain.model.Sticker

// ── Sticker ↔ StickerEntity ─────────────────────────────────────────────

/**
 * Converts a [StickerEntity] (database row) to a [Sticker] domain model.
 */
fun StickerEntity.toDomain(): Sticker = Sticker(
    id = id,
    lessonId = lessonId,
    imageResName = imageResName,
    nameHindi = nameHindi,
    isNew = isNew
)

/**
 * Converts a [Sticker] domain model to a [StickerEntity] for storage.
 */
fun Sticker.toEntity(): StickerEntity = StickerEntity(
    id = id,
    lessonId = lessonId,
    imageResName = imageResName,
    nameHindi = nameHindi,
    isNew = isNew
)
