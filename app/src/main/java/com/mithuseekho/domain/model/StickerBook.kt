package com.mithuseekho.domain.model

/**
 * The child's collection of earned stickers.
 *
 * @param stickers List of earned stickers
 * @param totalSlots Total number of sticker slots (includes unearned)
 */
data class StickerBook(
    val stickers: List<Sticker> = emptyList(),
    val totalSlots: Int = 6
) {
    val earnedCount: Int get() = stickers.size
    val isEmpty: Boolean get() = stickers.isEmpty()
}
