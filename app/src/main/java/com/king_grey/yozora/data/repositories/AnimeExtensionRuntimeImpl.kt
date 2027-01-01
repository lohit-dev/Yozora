package com.king_grey.yozora.data.repositories

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.king_grey.yozora.data.models.AnimeEpisode
import com.king_grey.yozora.data.models.AnimeExtensionSource
import com.king_grey.yozora.data.models.AnimeVideo
import com.king_grey.yozora.data.models.AnimeSourceTitle
import com.king_grey.yozora.data.models.InstalledAnimeExtension
import dagger.hilt.android.qualifiers.ApplicationContext
import androidx.media3.common.MimeTypes
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.AnimeSourceFactory
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.animesource.model.SEpisode
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withContext
import okhttp3.Headers

/** Loads the published APK's source classes and adapts their API models to Yozora's models. */
@Singleton
class AnimeExtensionRuntimeImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : AnimeExtensionRuntime {
    private val loaded = ConcurrentHashMap<String, LoadedExtension>()
    @Volatile private var streamProxy: ExtensionStreamProxy? = null

    override suspend fun prepare(extension: InstalledAnimeExtension) {
        withContext(Dispatchers.IO) {
            loaded[extension.packageName] = load(extension)
            synchronized(this@AnimeExtensionRuntimeImpl) {
                val proxy = streamProxy ?: ExtensionStreamProxy(::sourceById).also { streamProxy = it }
                proxy.startIfNeeded()
            }
        }
    }

    override suspend fun unload(packageName: String) {
        loaded.remove(packageName)
    }

    override suspend fun search(
        extension: InstalledAnimeExtension,
        source: AnimeExtensionSource,
        query: String,
        page: Int,
    ): List<AnimeSourceTitle> = withContext(Dispatchers.IO) {
        guarded {
            require(query.isNotBlank()) { "Search query must not be blank" }
            require(page > 0) { "Search page must be positive" }
            source(extension, source).getSearchAnime(page, query, AnimeFilterList()).animes.map { anime ->
                AnimeSourceTitle(
                    url = anime.url,
                    title = anime.title,
                    thumbnailUrl = anime.thumbnail_url,
                    description = anime.description,
                    genres = anime.getGenres().orEmpty(),
                )
            }.distinctBy { it.url }
        }
    }

    override suspend fun episodes(
        extension: InstalledAnimeExtension,
        source: AnimeExtensionSource,
        animeUrl: String,
    ): List<AnimeEpisode> = withContext(Dispatchers.IO) {
        guarded {
            val animeSource = source(extension, source)
            val anime = SAnime.create().apply {
                url = animeUrl
                title = animeUrl
            }
            animeSource.getAnimeEpisodeUpdate(anime, emptyList(), fetchDetails = false, fetchEpisodes = true)
                .episodes.map { episode ->
                    AnimeEpisode(
                        url = episode.url,
                        name = episode.name,
                        episodeNumber = episode.episode_number.takeIf(Float::isFinite),
                        thumbnailUrl = episode.preview_url,
                        description = episode.summary,
                        dateUploadEpochMillis = episode.date_upload.takeIf { it > 0L },
                    )
                }.distinctBy { it.url }
        }
    }

    override suspend fun videos(
        extension: InstalledAnimeExtension,
        source: AnimeExtensionSource,
        episodeUrl: String,
    ): List<AnimeVideo> = withContext(Dispatchers.IO) {
        guarded {
            val animeSource = source(extension, source)
            val episode = SEpisode.create().apply {
                url = episodeUrl
                name = episodeUrl
            }
            @Suppress("DEPRECATION")
            val candidates: List<Pair<Video, String?>> = if (animeSource is AnimeHttpSource) {
                val hosters = try {
                    animeSource.getHosterList(episode)
                } catch (error: Throwable) {
                    // Some extensions leave hosters unimplemented, which is an Error rather than an Exception.
                    if (error is kotlinx.coroutines.CancellationException || error is OutOfMemoryError) throw error
                    emptyList()
                }
                if (hosters.isEmpty()) {
                    animeSource.getVideoList(episode).map { it to null }
                } else {
                    // Every host is asked at once, so the wait is the slowest one and not all of them added up.
                    parallel(hosters) { hoster ->
                        (hoster.videoList ?: run {
                            if (hoster.hosterName == "no_hoster_list") animeSource.getVideoList(episode)
                            else animeSource.getVideoList(hoster)
                        }).map { video ->
                            video to hoster.hosterName.takeUnless { it.isBlank() || it == "no_hoster_list" }
                        }
                    }.flatten()
                }
            } else {
                animeSource.getVideoList(episode).map { it to null }
            }

            parallel(candidates) { (candidate, hosterName) -> resolveVideo(animeSource, candidate) to hosterName }
                .mapNotNull { (resolved, hosterName) ->
                resolved.videoUrl.takeIf(String::isNotBlank)?.takeUnless { it == "null" }?.let { url ->
                    AnimeVideo(
                        url = playerStreamUrl(url),
                        quality = resolved.videoTitle.ifBlank { "Unknown quality" },
                        serverName = hosterName,
                        videoType = if (isExtensionProxyUrl(url)) MimeTypes.APPLICATION_M3U8 else null,
                        headers = videoRequestHeaders(animeSource, resolved, episodeUrl),
                        subtitles = resolved.subtitleTracks.map { track ->
                            com.king_grey.yozora.data.models.AnimeSubtitle(
                                language = track.lang,
                                url = playerStreamUrl(track.url),
                                mimeType = subtitleMimeType(track.url),
                            )
                        },
                        audioLanguages = resolved.audioTracks.map { it.lang }.filter(String::isNotBlank).distinct(),
                        audioTracks = resolved.audioTracks.map { track ->
                            com.king_grey.yozora.data.models.AnimeAudio(track.lang, playerStreamUrl(track.url))
                        },
                    )
                }
            }.distinctBy { it.url to it.headers }
        }
    }

    /** Runs [work] for every item together. Items that fail are dropped, unless they all do. */
    private suspend fun <T, R> parallel(items: List<T>, work: suspend (T) -> R): List<R> = coroutineScope {
        val results = items.map { item ->
            async {
                try {
                    Result.success(withTimeout(HostTimeoutMillis) { work(item) })
                } catch (error: Throwable) {
                    if (error is OutOfMemoryError) throw error
                    // A host that is too slow is one that failed; being cancelled from outside is not.
                    if (error is CancellationException && error !is TimeoutCancellationException) throw error
                    Result.failure(error)
                }
            }
        }.awaitAll()
        val found = results.filter { it.isSuccess }.map { it.getOrThrow() }
        if (found.isEmpty()) results.firstNotNullOfOrNull { it.exceptionOrNull() }?.let { error ->
            throw if (error is TimeoutCancellationException) IOException("The source took too long to answer") else error
        }
        found
    }

    /** Extensions are third party code: a missing class or an unfinished method must fail that request, not the app. */
    private inline fun <T> guarded(block: () -> T): T = try {
        block()
    } catch (error: OutOfMemoryError) {
        throw error
    } catch (error: Error) {
        throw IOException("The extension failed: ${error.javaClass.simpleName}", error)
    }

    private suspend fun resolveVideo(source: AnimeSource, video: Video): Video {
        if (source !is AnimeHttpSource) return video
        val resolved = source.resolveVideo(video) ?: video
        if (resolved.videoUrl.isNotBlank() && resolved.videoUrl != "null") return resolved

        // Extensions-lib 14/16 used videoUrlParse/getVideoUrl before the lazy resolver in 17.
        val directUrl = source.getVideoUrl(resolved)
        return resolved.copy(videoUrl = directUrl, initialized = true)
    }

    private fun source(
        extension: InstalledAnimeExtension,
        requested: AnimeExtensionSource,
    ): AnimeSource {
        val handle = loaded[extension.packageName]?.takeIf {
            it.apkPath == extension.apkPath && it.lastModified == File(extension.apkPath).lastModified()
        } ?: load(extension).also { loaded[extension.packageName] = it }

        return handle.sources.firstOrNull { it.id == requested.id }
            ?: handle.sources.firstOrNull { it.name == requested.name && it.lang == requested.language }
            ?: throw IOException("Extension source '${requested.name}' is not present in ${extension.name}")
    }

    private fun playerStreamUrl(url: String): String {
        val parsed = runCatching { android.net.Uri.parse(url) }.getOrNull() ?: return url
        if (parsed.host != "localhost" || parsed.port != 1 || parsed.pathSegments.firstOrNull() != "_kp") return url
        val proxy = streamProxy ?: synchronized(this) {
            streamProxy ?: ExtensionStreamProxy(::sourceById).also { streamProxy = it }
        }
        return proxy.replacePlaceholder(url)
    }

    private fun isExtensionProxyUrl(url: String): Boolean {
        val parsed = runCatching { android.net.Uri.parse(url) }.getOrNull() ?: return false
        return parsed.host == "localhost" && parsed.port == 1 && parsed.pathSegments.firstOrNull() == "_kp"
    }

    private fun subtitleMimeType(url: String): String? {
        val path = runCatching { android.net.Uri.parse(url).path.orEmpty() }.getOrDefault("").lowercase()
        return when {
            path.endsWith(".vtt") || isExtensionProxyUrl(url) -> MimeTypes.TEXT_VTT
            path.endsWith(".srt") -> MimeTypes.APPLICATION_SUBRIP
            else -> null
        }
    }

    private fun sourceById(id: Long): AnimeSource? = loaded.values
        .asSequence()
        .flatMap { it.sources.asSequence() }
        .firstOrNull { it.id == id }

    private fun load(extension: InstalledAnimeExtension): LoadedExtension {
        val apk = File(extension.apkPath)
        if (!apk.isFile) throw IOException("Installed extension APK is missing")
        val packageInfo = packageInfo(apk) ?: throw IOException("Installed extension APK is invalid")
        if (packageInfo.packageName != extension.packageName) {
            throw IOException("Installed APK package does not match extension metadata")
        }
        if (packageInfo.reqFeatures.orEmpty().none { it.name == MetadataExtensionFeature }) {
            throw IOException("APK is not marked as an anime source extension")
        }

        val appInfo = packageInfo.applicationInfo ?: throw IOException("Extension APK has no application metadata")
        val metadata = appInfo.metaData ?: throw IOException("APK is missing extension metadata")
        val extensionClassNames = metadata.getString(MetadataSourceClass)
            ?.split(';')?.map(String::trim)?.filter(String::isNotEmpty)
            .orEmpty()
        if (extensionClassNames.isEmpty()) throw IOException("APK does not declare any anime source classes")

        val libraryVersion = metadata.getInt(MetadataLibraryVersion).takeIf { it > 0 }?.toDouble()
            ?: packageInfo.versionName?.substringBeforeLast('.')?.toDoubleOrNull()
        if (libraryVersion !in SupportedLibraryVersions) {
            throw IOException("Unsupported extension API version: ${libraryVersion ?: "unknown"}")
        }

        // Extensions are private APK files, so point PackageManager at their actual archive path.
        // Android 14+ rejects loading writable DEX/APK files (and upstream hosts mark them read-only).
        if (!apk.setReadOnly() && apk.canWrite()) throw IOException("Could not mark extension APK read-only")
        appInfo.sourceDir = apk.absolutePath
        appInfo.publicSourceDir = apk.absolutePath
        val dexDir = File(context.codeCacheDir, "anime-extension-dex/${extension.packageName}").apply { mkdirs() }
        val classLoader = AnimeExtensionClassLoader(
            dexPath = apk.absolutePath,
            optimizedDirectory = dexDir.absolutePath,
            librarySearchPath = appInfo.nativeLibraryDir,
            parent = context.classLoader,
        )
        val sources = extensionClassNames.flatMap { declaredClassName ->
            val className = if (declaredClassName.startsWith('.')) {
                extension.packageName + declaredClassName
            } else {
                declaredClassName
            }
            val instance = Class.forName(className, true, classLoader).getDeclaredConstructor().newInstance()
            when (instance) {
                is AnimeSource -> listOf(instance)
                is AnimeSourceFactory -> instance.createSources()
                else -> throw IOException("Declared class is not an anime source: $className")
            }
        }
        if (sources.isEmpty()) throw IOException("Extension did not create any anime sources")

        return LoadedExtension(apk.absolutePath, apk.lastModified(), classLoader, sources)
    }

    private fun packageInfo(apk: File): PackageInfo? {
        val flags = PackageManager.GET_META_DATA or PackageManager.GET_CONFIGURATIONS
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageArchiveInfo(apk.absolutePath, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(apk.absolutePath, flags)
        }
    }

    private fun Headers?.toHeaderMap(): Map<String, String> = this?.toMultimap()
        ?.mapNotNull { (name, values) -> values.firstOrNull()?.let { name to it } }
        ?.toMap()
        .orEmpty()

    private fun videoRequestHeaders(source: AnimeSource, video: Video, referer: String): Map<String, String> {
        val headers = linkedMapOf<String, String>()
        fun merge(next: Map<String, String>) {
            next.forEach { (name, value) ->
                headers.keys.firstOrNull { it.equals(name, ignoreCase = true) }?.let(headers::remove)
                headers[name] = value
            }
        }
        if (source is AnimeHttpSource) merge(source.headers.toHeaderMap())
        merge(video.headers.toHeaderMap())
        if (headers.keys.none { it.equals("Referer", ignoreCase = true) }) {
            headers["Referer"] = referer
        }
        return headers
    }

    private data class LoadedExtension(
        val apkPath: String,
        val lastModified: Long,
        @Suppress("unused") val classLoader: ClassLoader,
        val sources: List<AnimeSource>,
    )

    private companion object {
        const val HostTimeoutMillis = 15_000L
        const val MetadataSourceClass = "tachiyomi.animeextension.class"
        const val MetadataLibraryVersion = "aniyomix.extensionLib"
        const val MetadataExtensionFeature = "tachiyomi.animeextension"
        val SupportedLibraryVersions = setOf(14.0, 16.0, 17.0)
    }
}
