package com.king_grey.yozora.di

import com.king_grey.yozora.data.repositories.AniListCatalogRepository
import com.king_grey.yozora.data.repositories.AniListDetailsRepository
import com.king_grey.yozora.data.repositories.AniListHomeRepository
import com.king_grey.yozora.data.repositories.AniListLibraryRepository
import com.king_grey.yozora.data.repositories.AniListScheduleRepository
import com.king_grey.yozora.data.repositories.AniSkipRepository
import com.king_grey.yozora.data.repositories.LogoRepository
import com.king_grey.yozora.data.repositories.SkipRepository
import com.king_grey.yozora.data.repositories.TmdbLogoRepository
import com.king_grey.yozora.data.repositories.AnimeExtensionRepository
import com.king_grey.yozora.data.repositories.AnimeExtensionRepositoryImpl
import com.king_grey.yozora.data.repositories.AnimeExtensionRuntime
import com.king_grey.yozora.data.repositories.AnimeExtensionRuntimeImpl
import com.king_grey.yozora.data.repositories.CatalogRepository
import com.king_grey.yozora.data.repositories.DetailsRepository
import com.king_grey.yozora.data.repositories.HomeRepository
import com.king_grey.yozora.data.repositories.LibraryRepository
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

    @Binds
    abstract fun libraryRepository(impl: AniListLibraryRepository): LibraryRepository

    @Binds
    abstract fun scheduleRepository(impl: AniListScheduleRepository): ScheduleRepository

    @Binds
    abstract fun homeRepository(impl: AniListHomeRepository): HomeRepository

    @Binds
    abstract fun detailsRepository(impl: AniListDetailsRepository): DetailsRepository

    @Binds
    abstract fun catalogRepository(impl: AniListCatalogRepository): CatalogRepository

    @Binds
    abstract fun logoRepository(impl: TmdbLogoRepository): LogoRepository

    @Binds
    abstract fun skipRepository(impl: AniSkipRepository): SkipRepository

    @Binds
    abstract fun animeExtensionRepository(impl: AnimeExtensionRepositoryImpl): AnimeExtensionRepository

    @Binds
    abstract fun animeExtensionRuntime(impl: AnimeExtensionRuntimeImpl): AnimeExtensionRuntime

    companion object {
        /** One clock for everything that needs "now", so tests can fix the time. */
        @Provides
        @Singleton
        fun clock(): Clock = Clock.systemDefaultZone()
    }
}
