package com.mithuseekho.domain.model

/**
 * A collectible sticker earned by completing a lesson.
 *
 * @param id Unique sticker identifier
 * @param lessonId The lesson that awards this sticker
 * @param imageResName Resource name for the sticker image
 * @param nameHindi Hindi name of the sticker
 * @param isNew Whether this sticker was just earned (for "new!" badge)
 */
data class Sticker(
    val id: String,
    val lessonId: String,
    val imageResName: String,
    val nameHindi: String,
    val isNew: Boolean = true
)
