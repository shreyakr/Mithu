package com.mithuseekho.data.repository

import com.mithuseekho.data.local.dao.StickerDao
import com.mithuseekho.data.local.mapper.toDomain
import com.mithuseekho.data.local.mapper.toEntity
import com.mithuseekho.domain.model.Sticker
import com.mithuseekho.domain.model.StickerBook
import com.mithuseekho.domain.repository.StickerRepository

/**
 * Implementation of [StickerRepository] backed by Room via [StickerDao].
 *
 * The sticker book uses a fixed slot count of [TOTAL_STICKER_SLOTS] to represent
 * the total number of stickers a child can earn across all lessons.
 */
class StickerRepositoryImpl(
    private val stickerDao: StickerDao
) : StickerRepository {

    override suspend fun getAllStickers(): List<Sticker> {
        return stickerDao.getAllStickers().map { it.toDomain() }
    }

    override suspend fun getStickersForLesson(lessonId: String): List<Sticker> {
        return stickerDao.getStickersForLesson(lessonId).map { it.toDomain() }
    }

    override suspend fun awardSticker(sticker: Sticker) {
        stickerDao.insertSticker(sticker.toEntity())
    }

    override suspend fun markStickerSeen(stickerId: String) {
        stickerDao.markStickerSeen(stickerId)
    }

    override suspend fun getStickerBook(): StickerBook {
        val stickers = stickerDao.getAllStickers().map { it.toDomain() }
        return StickerBook(
            stickers = stickers,
            totalSlots = TOTAL_STICKER_SLOTS
        )
    }

    companion object {
        /** Total number of sticker slots available in the sticker book. */
        const val TOTAL_STICKER_SLOTS = 6
    }
}
