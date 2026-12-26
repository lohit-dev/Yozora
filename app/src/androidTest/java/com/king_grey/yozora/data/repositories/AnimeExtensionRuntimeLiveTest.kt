package com.king_grey.yozora.data.repositories

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import android.util.Log
import com.king_grey.yozora.data.models.InstalledAnimeExtension
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

/** Live device smoke test: repository -> APK -> source search -> episodes -> playable links. */
@RunWith(AndroidJUnit4::class)
class AnimeExtensionRuntimeLiveTest {
    @Test
    fun checkingRepositoryOnlyPreviewsUntilExplicitlySaved() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repositoryUrl = "https://raw.githubusercontent.com/yuzono/anime-repo/repo/index.min.json"
        val repository = AnimeExtensionRepositoryImpl(
            context = context,
            http = OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(45, TimeUnit.SECONDS)
                .build(),
            json = Json { ignoreUnknownKeys = true; explicitNulls = false },
            runtime = sharedRuntime,
        )
        val initiallyInstalled = repository.installed().map { it.packageName }.toSet()

        try {
            val preview = repository.refreshRepository(repositoryUrl)
            assertNull("Repository check failed: ${preview.error}", preview.error)
            assertTrue(repository.repositories.first().none { it.indexUrl == repositoryUrl })
            assertEquals(initiallyInstalled, repository.installed().map { it.packageName }.toSet())

            repository.saveRepository(repositoryUrl)
            assertTrue(repository.repositories.first().any { it.indexUrl == repositoryUrl })
            assertEquals(initiallyInstalled, repository.installed().map { it.packageName }.toSet())
        } finally {
            repository.removeRepository(repositoryUrl)
        }
    }

    @Test
    fun installsSearchesLoadsEpisodesAndResolvesVideosFromLiveRepository() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val http = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .build()
        val runtime = AnimeExtensionRuntimeImpl(context)
        val repository = AnimeExtensionRepositoryImpl(
            context = context,
            http = http,
            json = Json { ignoreUnknownKeys = true; explicitNulls = false },
            runtime = sharedRuntime,
        )
        var installed: InstalledAnimeExtension? = null
        val repositoryUrl = "https://raw.githubusercontent.com/yuzono/anime-repo/repo/index.min.json"

        try {
            val state = repository.addRepository(repositoryUrl)
            assertNull("Repository failed: ${state.error}", state.error)
            val extension = repository.extensions().firstOrNull { item ->
                item.sources.any { it.name == "AnimeOnsen" }
            }
            assertNotNull("AnimeOnsen source is missing from the sample repository", extension)
            val selected = requireNotNull(extension)
            val selectedSource = selected.sources.first { it.name == "AnimeOnsen" }

            val activeExtension = repository.install(selected)
            installed = activeExtension
            val searchResults = repository.search(activeExtension, selectedSource, "One-Punch Man")
            assertFalse("The extension returned no anime search results", searchResults.isEmpty())

            val episodes = repository.episodes(activeExtension, selectedSource, searchResults.first().url)
            assertFalse("The extension returned no episodes", episodes.isEmpty())

            val videos = repository.videos(activeExtension, selectedSource, episodes.first().url)
            assertFalse("The first episode returned no video links", videos.isEmpty())
            assertTrue("The first video link is not an absolute HTTP URL", videos.first().url.startsWith("http"))
            Log.i(
                TestTag,
                "${selected.name}/${selectedSource.name}: ${searchResults.first().title}; " +
                    "${episodes.size} episodes, first '${episodes.first().name}', " +
                    "${videos.size} links, first '${videos.first().quality}'",
            )
            Unit
        } finally {
            installed?.let { repository.uninstall(it.packageName) }
            repository.removeRepository(repositoryUrl)
        }
    }

    @Test
    fun resolvesDetectiveConanEpisodeOneFromAnimeSogo() = runBlocking { resolveEpisodeOneFromAnimeSogo("Detective Conan") }

    @Test
    fun resolvesOnePieceEpisodeOneFromAnimeSogo() = runBlocking { resolveEpisodeOneFromAnimeSogo("One Piece") }

    @Test
    fun resolvesOnePieceEpisodeOneFromGotaku() = runBlocking { resolveEpisodeOneFromSource("Gotaku", "One Piece") }

    private suspend fun resolveEpisodeOneFromAnimeSogo(animeTitle: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repositoryUrl = "https://raw.githubusercontent.com/yuzono/anime-repo/repo/index.min.json"
        val repository = AnimeExtensionRepositoryImpl(
            context = context,
            http = OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(45, TimeUnit.SECONDS)
                .build(),
            json = Json { ignoreUnknownKeys = true; explicitNulls = false },
            runtime = sharedRuntime,
        )
        var installed: InstalledAnimeExtension? = null

        try {
            val state = repository.addRepository(repositoryUrl)
            assertNull("Repository failed: ${state.error}", state.error)
            val extension = repository.extensions().firstOrNull { item ->
                item.sources.any { it.name.contains("AnimeSogo", ignoreCase = true) }
            }
            val publishedSources = repository.extensions().flatMap { it.sources }.map { it.name }
            assertNotNull("AnimeSogo source is missing from the sample repository. Published sources: $publishedSources", extension)
            val selected = requireNotNull(extension)
            val source = selected.sources.first { it.name.contains("AnimeSogo", ignoreCase = true) }
            val activeExtension = repository.install(selected)
            installed = activeExtension

            val searchResults = repository.search(activeExtension, source, animeTitle)
            val anime = searchResults.firstOrNull { it.title.contains(animeTitle, ignoreCase = true) }
            assertNotNull("$animeTitle was not returned by AnimeSogo search", anime)
            val episodes = repository.episodes(activeExtension, source, requireNotNull(anime).url)
            val episodeOnePattern = Regex("(?i)\\b(?:episode|ep\\.?)\\s*0*1\\b")
            val episodeOne = episodes.firstOrNull {
                episodeOnePattern.containsMatchIn(it.name) ||
                    it.name.trim() == "1"
            }
            assertNotNull("AnimeSogo $animeTitle episode 1 was not listed. Available: ${episodes.take(10).map { it.name }}", episodeOne)
            val videos = repository.videos(activeExtension, source, requireNotNull(episodeOne).url)
            assertFalse("AnimeSogo $animeTitle returned no video links", videos.isEmpty())
            videos.forEach { video ->
                Log.i(TestTag, "AnimeSogo $animeTitle ${episodeOne.name}: ${video.quality} ${video.url}")
            }
        } finally {
            installed?.let { repository.uninstall(it.packageName) }
            repository.removeRepository(repositoryUrl)
        }
    }

    private suspend fun resolveEpisodeOneFromSource(sourceName: String, animeTitle: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repositoryUrl = "https://raw.githubusercontent.com/yuzono/anime-repo/repo/index.min.json"
        val repository = AnimeExtensionRepositoryImpl(
            context = context,
            http = OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(45, TimeUnit.SECONDS)
                .build(),
            json = Json { ignoreUnknownKeys = true; explicitNulls = false },
            runtime = sharedRuntime,
        )
        var installed: InstalledAnimeExtension? = null

        try {
            val state = repository.addRepository(repositoryUrl)
            assertNull("Repository failed: ${state.error}", state.error)
            val extension = repository.extensions().firstOrNull { item ->
                item.sources.any { it.name.equals(sourceName, ignoreCase = true) }
            }
            val publishedSources = repository.extensions().flatMap { it.sources }.map { it.name }
            assertNotNull("$sourceName source is missing from the sample repository. Published sources: $publishedSources", extension)
            val selected = requireNotNull(extension)
            val source = selected.sources.first { it.name.equals(sourceName, ignoreCase = true) }
            val activeExtension = repository.install(selected)
            installed = activeExtension

            val searchResults = repository.search(activeExtension, source, animeTitle)
            val anime = searchResults.firstOrNull { it.title.contains(animeTitle, ignoreCase = true) }
            assertNotNull("$animeTitle was not returned by $sourceName search", anime)
            val episodes = repository.episodes(activeExtension, source, requireNotNull(anime).url)
            val episodeOnePattern = Regex("(?i)\\b(?:episode|ep\\.?)\\s*0*1\\b")
            val episodeOne = episodes.firstOrNull {
                episodeOnePattern.containsMatchIn(it.name) || it.name.trim() == "1"
            }
            assertNotNull("$sourceName $animeTitle episode 1 was not listed. Available: ${episodes.take(10).map { it.name }}", episodeOne)
            val videos = repository.videos(activeExtension, source, requireNotNull(episodeOne).url)
            assertFalse("$sourceName $animeTitle returned no video links", videos.isEmpty())
            videos.forEach { video ->
                Log.i(TestTag, "$sourceName $animeTitle ${episodeOne.name}: ${video.quality} ${video.url}")
            }
        } finally {
            installed?.let { repository.uninstall(it.packageName) }
            repository.removeRepository(repositoryUrl)
        }
    }

    @Test
    fun loadsAnExtensionApi17ApkFromAProtobufRepository() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repositoryUrl = "https://github.com/Secozzi/aniyomi-extensions/raw/repo/index.pb"
        val http = OkHttpClient.Builder().build()
        val repository = AnimeExtensionRepositoryImpl(
            context = context,
            http = http,
            json = Json { ignoreUnknownKeys = true; explicitNulls = false },
            runtime = sharedRuntime,
        )
        var installed: InstalledAnimeExtension? = null

        try {
            val state = repository.addRepository(repositoryUrl)
            assertNull("Protobuf repository failed: ${state.error}", state.error)
            val extension = repository.extensions().firstOrNull { item ->
                item.sources.any { it.name.startsWith("Jellyfin") }
            }
            assertNotNull("Jellyfin API 17 extension is missing from the protobuf repo", extension)
            val activeExtension = repository.install(requireNotNull(extension))
            installed = activeExtension
            assertTrue(activeExtension.sources.any { it.name.startsWith("Jellyfin") })
            Log.i(TestTag, "Loaded ${activeExtension.packageName} ${activeExtension.version} from protobuf index")
            Unit
        } finally {
            installed?.let { repository.uninstall(it.packageName) }
            repository.removeRepository(repositoryUrl)
        }
    }

    private companion object {
        const val TestTag = "AnimeExtensionRuntimeLiveTest"
        val sharedRuntime by lazy {
            AnimeExtensionRuntimeImpl(InstrumentationRegistry.getInstrumentation().targetContext)
        }
    }
}
