package com.mithuseekho.di

import com.mithuseekho.data.bundled.BundledLessonDataSource
import com.mithuseekho.data.local.dao.ProgressDao
import com.mithuseekho.data.local.dao.StickerDao
import com.mithuseekho.data.repository.LessonRepositoryImpl
import com.mithuseekho.data.repository.ProgressRepositoryImpl
import com.mithuseekho.data.repository.StickerRepositoryImpl
import com.mithuseekho.domain.repository.LessonRepository
import com.mithuseekho.domain.repository.ProgressRepository
import com.mithuseekho.domain.repository.StickerRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module binding repository interfaces to their implementations.
 *
 * Separating this from [AppModule] keeps the dependency graph clear:
 * [AppModule] provides infrastructure (DB, audio), this module provides
 * the domain-facing repositories that depend on that infrastructure.
 */
@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideLessonRepository(
        bundledDataSource: BundledLessonDataSource
    ): LessonRepository {
        return LessonRepositoryImpl(bundledDataSource)
    }

    @Provides
    @Singleton
    fun provideProgressRepository(
        progressDao: ProgressDao,
        stickerDao: StickerDao
    ): ProgressRepository {
        return ProgressRepositoryImpl(progressDao, stickerDao)
    }

    @Provides
    @Singleton
    fun provideStickerRepository(
        stickerDao: StickerDao
    ): StickerRepository {
        return StickerRepositoryImpl(stickerDao)
    }
}
