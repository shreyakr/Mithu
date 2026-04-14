package com.mithuseekho.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mithuseekho.data.local.entity.StickerEntity

/**
 * Data access object for sticker collection operations.
 *
 * Stickers are earned when a child completes a lesson. The [isNew] flag
 * allows the UI to show a "new!" badge until the child views the sticker.
 */
@Dao
interface StickerDao {

    @Query("SELECT * FROM stickers")
    suspend fun getAllStickers(): List<StickerEntity>

    @Query("SELECT * FROM stickers WHERE lessonId = :lessonId")
    suspend fun getStickersForLesson(lessonId: String): List<StickerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSticker(sticker: StickerEntity)

    @Query("UPDATE stickers SET isNew = 0 WHERE id = :stickerId")
    suspend fun markStickerSeen(stickerId: String)

    @Query("SELECT COUNT(*) FROM stickers")
    suspend fun getStickerCount(): Int

    @Query("DELETE FROM stickers")
    suspend fun deleteAllStickers()
}
