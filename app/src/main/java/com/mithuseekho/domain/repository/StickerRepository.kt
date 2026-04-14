package com.mithuseekho.domain.repository

import com.mithuseekho.domain.model.Sticker
import com.mithuseekho.domain.model.StickerBook

/**
 * Manages the child's sticker collection.
 *
 * Stickers are awarded when a lesson is completed. Each sticker starts
 * with [Sticker.isNew] = true and can be marked as seen after the child
 * views it in the sticker book.
 */
interface StickerRepository {

    /** Get all earned stickers. */
    suspend fun getAllStickers(): List<Sticker>

    /** Get stickers earned for a specific lesson. */
    suspend fun getStickersForLesson(lessonId: String): List<Sticker>

    /** Award a new sticker to the child. */
    suspend fun awardSticker(sticker: Sticker)

    /** Mark a sticker as seen so it no longer shows the "new!" badge. */
    suspend fun markStickerSeen(stickerId: String)

    /** Get the sticker book containing all earned stickers and total slot count. */
    suspend fun getStickerBook(): StickerBook
}
