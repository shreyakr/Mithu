package com.mithuseekho.di

import android.content.Context
import androidx.room.Room
import com.mithuseekho.audio.AudioCueManager
import com.mithuseekho.audio.AudioPlayerWrapper
import com.mithuseekho.audio.WaitAndRespondManager
import com.mithuseekho.data.bundled.BundledLessonDataSource
import com.mithuseekho.data.local.MithuDatabase
import com.mithuseekho.data.local.dao.ProgressDao
import com.mithuseekho.data.local.dao.StickerDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module providing application-scoped singletons.
 *
 * Provides the Room database, DAOs, audio system components, and bundled data source.
 * All instances are scoped to the application lifecycle via [SingletonComponent].
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideMithuDatabase(
        @ApplicationContext context: Context
    ): MithuDatabase {
        return Room.databaseBuilder(
            context,
            MithuDatabase::class.java,
            "mithu_seekho_db"
        ).build()
    }

    @Provides
    @Singleton
    fun provideProgressDao(database: MithuDatabase): ProgressDao {
        return database.progressDao()
    }

    @Provides
    @Singleton
    fun provideStickerDao(database: MithuDatabase): StickerDao {
        return database.stickerDao()
    }

    @Provides
    @Singleton
    fun provideBundledLessonDataSource(
        @ApplicationContext context: Context
    ): BundledLessonDataSource {
        return BundledLessonDataSource(context)
    }

    @Provides
    @Singleton
    fun provideAudioPlayerWrapper(
        @ApplicationContext context: Context
    ): AudioPlayerWrapper {
        return AudioPlayerWrapper(context)
    }

    @Provides
    @Singleton
    fun provideAudioCueManager(
        playerWrapper: AudioPlayerWrapper
    ): AudioCueManager {
        return AudioCueManager(playerWrapper)
    }

    @Provides
    @Singleton
    fun provideWaitAndRespondManager(
        audioCueManager: AudioCueManager
    ): WaitAndRespondManager {
        return WaitAndRespondManager(audioCueManager)
    }
}
