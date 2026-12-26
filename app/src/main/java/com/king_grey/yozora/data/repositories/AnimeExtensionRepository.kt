package com.king_grey.yozora.data.repositories

import com.king_grey.yozora.data.models.AnimeEpisode
import com.king_grey.yozora.data.models.AnimeExtension
import com.king_grey.yozora.data.models.AnimeExtensionSource
import com.king_grey.yozora.data.models.AnimeExtensionRepoState
import com.king_grey.yozora.data.models.AnimeVideo
import com.king_grey.yozora.data.models.AnimeSourceTitle
import com.king_grey.yozora.data.models.InstalledAnimeExtension
import kotlinx.coroutines.flow.Flow

/** Manages anime extension repositories and downloaded extension packages. */
interface AnimeExtensionRepository {
    val repositories: Flow<List<AnimeExtensionRepoState>>

    suspend fun saveRepository(indexUrl: String)
    suspend fun addRepository(indexUrl: String): AnimeExtensionRepoState
    suspend fun removeRepository(indexUrl: String)
    suspend fun refreshRepository(indexUrl: String): AnimeExtensionRepoState
    suspend fun extensions(): List<AnimeExtension>

    /** Downloads an extension APK into Yozora's private storage for the extension runtime. */
    suspend fun install(extension: AnimeExtension): InstalledAnimeExtension
    suspend fun uninstall(packageName: String)
    suspend fun installed(): List<InstalledAnimeExtension>

    suspend fun search(
        extension: InstalledAnimeExtension,
        source: AnimeExtensionSource,
        query: String,
        page: Int = 1,
    ): List<AnimeSourceTitle>

    suspend fun episodes(
        extension: InstalledAnimeExtension,
        source: AnimeExtensionSource,
        animeUrl: String,
    ): List<AnimeEpisode>
    suspend fun videos(
        extension: InstalledAnimeExtension,
        source: AnimeExtensionSource,
        episodeUrl: String,
    ): List<AnimeVideo>
}
