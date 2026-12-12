package com.king_grey.yozora.di

import com.king_grey.yozora.data.repositories.HomeRepository
import com.king_grey.yozora.data.repositories.LibraryRepository
import com.king_grey.yozora.data.repositories.SampleHomeRepository
import com.king_grey.yozora.data.repositories.SampleLibraryRepository
import com.king_grey.yozora.data.repositories.SampleScheduleRepository
import com.king_grey.yozora.data.repositories.ScheduleRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    // Swap these two for the AniList implementations when the data layer lands.
    @Binds
    abstract fun libraryRepository(impl: SampleLibraryRepository): LibraryRepository

    @Binds
    abstract fun scheduleRepository(impl: SampleScheduleRepository): ScheduleRepository

    @Binds
    abstract fun homeRepository(impl: SampleHomeRepository): HomeRepository

    companion object {
        /** One clock for everything that needs "now", so tests can fix the time. */
        @Provides
        @Singleton
        fun clock(): Clock = Clock.systemDefaultZone()
    }
}
