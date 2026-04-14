package com.mithuseekho.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity representing a collectible sticker earned by completing a lesson.
 *
 * @param id Unique sticker identifier
 * @param lessonId The lesson that awarded this sticker
 * @param imageResName Android resource name for the sticker image
 * @param nameHindi Display name in Hindi
 * @param isNew Whether the child has not yet seen this sticker (for "new!" badge)
 */
@Entity(tableName = "stickers")
data class StickerEntity(
    @PrimaryKey val id: String,
    val lessonId: String,
    val imageResName: String,
    val nameHindi: String,
    val isNew: Boolean
)
