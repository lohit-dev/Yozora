package com.king_grey.yozora.di

import com.king_grey.yozora.BuildConfig
import com.king_grey.yozora.data.repositories.TmdbConfig
import eu.kanade.tachiyomi.network.NetworkHelper
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun json(): Json = Json {
        // AniList returns far more fields than the app asks for, and nulls for the ones it lacks.
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    @Provides
    @Singleton
    fun okHttp(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            chain.proceed(chain.request().newBuilder().header("User-Agent", "Yozora/1.0 (Android)").build())
        }
        .build()

    @Provides
    @Singleton
    fun tmdbConfig(): TmdbConfig = TmdbConfig(BuildConfig.TMDB_TOKEN)

    @Provides
    @Singleton
    fun extensionNetworkHelper(client: OkHttpClient): NetworkHelper = NetworkHelper(client)
}
