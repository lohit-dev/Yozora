package com.king_grey.yozora.di

import com.king_grey.yozora.data.repositories.AniListScheduleRepository
import com.king_grey.yozora.data.repositories.HomeRepository
import com.king_grey.yozora.data.repositories.LibraryRepository
import com.king_grey.yozora.data.repositories.SampleHomeRepository
import com.king_grey.yozora.data.repositories.SampleLibraryRepository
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

    // Library and Home are still sample data; Schedule is live from AniList.
    @Binds
    abstract fun libraryRepository(impl: SampleLibraryRepository): LibraryRepository

    @Binds
    abstract fun scheduleRepository(impl: AniListScheduleRepository): ScheduleRepository

    @Binds
    abstract fun homeRepository(impl: SampleHomeRepository): HomeRepository

    companion object {
        /** One clock for everything that needs "now", so tests can fix the time. */
        @Provides
        @Singleton
        fun clock(): Clock = Clock.systemDefaultZone()
    }
}
