package com.mithuseekho.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.mithuseekho.data.local.dao.ProgressDao
import com.mithuseekho.data.local.dao.StickerDao
import com.mithuseekho.data.local.entity.LessonProgressEntity
import com.mithuseekho.data.local.entity.StickerEntity
import com.mithuseekho.data.local.entity.WordProgressEntity

/**
 * Central Room database for the Mithu Seekho app.
 *
 * Stores lesson progress, word-level progress, and earned stickers.
 * Schema export is disabled because bundled content is read-only JSON;
 * only user-generated progress data lives here.
 */
@Database(
    entities = [
        LessonProgressEntity::class,
        WordProgressEntity::class,
        StickerEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MithuDatabase : RoomDatabase() {
    abstract fun progressDao(): ProgressDao
    abstract fun stickerDao(): StickerDao
}
