package com.king_grey.yozora.data.downloads

import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import androidx.media3.common.MimeTypes
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.offline.DefaultDownloadIndex
import androidx.media3.exoplayer.offline.DefaultDownloaderFactory
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadCursor
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.offline.DownloaderFactory
import androidx.media3.exoplayer.scheduler.Requirements
import com.king_grey.yozora.data.models.AnimeVideo
import com.king_grey.yozora.data.models.Toggle
import com.king_grey.yozora.data.repositories.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.net.URL
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class AnimeDownloadMetadata(
    val showTitle: String,
    val episodeTitle: String,
    val sourceName: String,
    val video: AnimeVideo,
    val sourcePackage: String? = null,
    val sourceKey: Long? = null,
    val sourceEpisodeUrl: String? = null,
    /** A copy of the episode's picture saved with it. */
    val thumbnail: String? = null,
)

data class AnimeDownloadRecord(
    val id: String,
    val metadata: AnimeDownloadMetadata,
    val state: Int,
    val percent: Float,
    val bytesDownloaded: Long,
    val contentLength: Long,
    val error: String?,
    val waitingForNetwork: Boolean = false,
) {
    val completed: Boolean get() = state == Download.STATE_COMPLETED
}

@Singleton
class AnimeDownloadRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
) {
    private val cache get() = AnimeDownloadRuntime.cache(context)
    private val manager get() = AnimeDownloadRuntime.manager(context)

    private val mutableDownloads = MutableStateFlow<List<AnimeDownloadRecord>>(emptyList())
    val downloads: StateFlow<List<AnimeDownloadRecord>> = mutableDownloads.asStateFlow()
    // DownloadManager is only safe to call from the thread that made it.
    private val settingsScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var progress: Job? = null
    private val watched by lazy { context.getSharedPreferences("watched_downloads", Context.MODE_PRIVATE) }

    init {
        manager.addListener(object : DownloadManager.Listener {
            override fun onDownloadChanged(manager: DownloadManager, download: Download, finalException: Exception?) {
                refresh()
            }

            override fun onDownloadRemoved(manager: DownloadManager, download: Download) {
                subtitleFolder(download.request.id).deleteRecursively()
                watched.edit { remove(download.request.id) }
                refresh()
            }

            override fun onRequirementsStateChanged(manager: DownloadManager, requirements: Requirements, notMetRequirements: Int) {
                refresh()
            }
        })
        settingsScope.launch {
            settingsRepository.settings.collect { settings ->
                setWifiOnly(settings.isOn(Toggle.WifiOnly))
                manager.resumeDownloads()
                if (settings.isOn(Toggle.RemoveWatched)) removeExpired()
            }
        }
        refresh()
    }

    /** Watched downloads are kept for a day, in case the ending is wanted again. */
    fun markWatched(id: String) {
        if (!watched.contains(id)) watched.edit { putLong(id, System.currentTimeMillis()) }
    }

    private fun removeExpired() {
        val limit = System.currentTimeMillis() - KeepWatchedMillis
        watched.all.forEach { (id, at) -> if (at is Long && at < limit) remove(id) }
    }

    /** Adds a failed download again; what was already fetched is kept. */
    fun retry(record: AnimeDownloadRecord) {
        val download = runCatching { manager.downloadIndex.getDownload(record.id) }.getOrNull() ?: return
        DownloadService.sendAddDownload(context, YozoraDownloadService::class.java, download.request, true)
    }

    /** Holds what is saved beside one download. */
    private fun subtitleFolder(id: String) = File(context.filesDir, "downloads/subtitles/$id")

    fun setPaused(id: String, paused: Boolean) {
        val reason = if (paused) PausedByUser else Download.STOP_REASON_NONE
        DownloadService.sendSetStopReason(context, YozoraDownloadService::class.java, id, reason, false)
    }

    private suspend fun keepThumbnail(id: String, url: String?): String? = withContext(Dispatchers.IO) {
        if (url.isNullOrBlank()) return@withContext null
        runCatching {
            val connection = URL(url).openConnection()
            connection.connectTimeout = SubtitleTimeoutMillis
            connection.readTimeout = SubtitleTimeoutMillis
            val file = File(subtitleFolder(id).apply { mkdirs() }, "thumbnail")
            connection.getInputStream().use { input -> file.outputStream().use { output -> input.copyTo(output) } }
            Uri.fromFile(file).toString()
        }.getOrNull()
    }

    /** Saves the subtitle files beside the download, so it has them with no network. */
    private suspend fun keepSubtitles(id: String, video: AnimeVideo): AnimeVideo = withContext(Dispatchers.IO) {
        val folder = subtitleFolder(id).apply { mkdirs() }
        val kept = video.subtitles.mapIndexed { index, subtitle ->
            async {
                runCatching {
                    val connection = URL(subtitle.url).openConnection()
                    connection.connectTimeout = SubtitleTimeoutMillis
                    connection.readTimeout = SubtitleTimeoutMillis
                    video.headers.forEach { (key, value) -> connection.setRequestProperty(key, value) }
                    val extension = if (subtitle.url.substringBefore('?').endsWith(".vtt", ignoreCase = true)) "vtt" else "srt"
                    val file = File(folder, "$index.$extension")
                    connection.getInputStream().use { input -> file.outputStream().use { output -> input.copyTo(output) } }
                    subtitle.copy(url = Uri.fromFile(file).toString())
                }.getOrNull()
            }
        }.awaitAll().filterNotNull()
        video.copy(subtitles = kept)
    }

    suspend fun enqueue(
        showTitle: String,
        episodeTitle: String,
        sourceName: String,
        video: AnimeVideo,
        sourcePackage: String? = null,
        sourceKey: Long? = null,
        sourceEpisodeUrl: String? = null,
        thumbnailUrl: String? = null,
    ): String {
        val settings = settingsRepository.settings.first()
        withContext(Dispatchers.Main.immediate) { setWifiOnly(settings.isOn(Toggle.WifiOnly)) }
        val id = "anime-${java.util.UUID.randomUUID()}"
        val stored = keepSubtitles(id, video)
        val thumbnail = keepThumbnail(id, thumbnailUrl)
        val metadata = AnimeDownloadMetadata(
            showTitle,
            episodeTitle,
            sourceName,
            stored,
            sourcePackage,
            sourceKey,
            sourceEpisodeUrl,
            thumbnail,
        )
        val request = DownloadRequest.Builder(id, Uri.parse(video.url))
            .setMimeType(video.videoType ?: MimeTypes.APPLICATION_M3U8.takeIf { video.url.substringBefore('?').endsWith(".m3u8", ignoreCase = true) })
            .setData(Json.encodeToString(AnimeDownloadMetadata.serializer(), metadata).toByteArray())
            .build()
        DownloadService.sendAddDownload(context, YozoraDownloadService::class.java, request, true)
        return id
    }

    fun remove(id: String) {
        DownloadService.sendRemoveDownload(context, YozoraDownloadService::class.java, id, true)
    }

    fun removeAll() {
        DownloadService.sendRemoveAllDownloads(context, YozoraDownloadService::class.java, true)
    }

    fun setWifiOnly(enabled: Boolean) {
        manager.setRequirements(
            if (enabled) Requirements(Requirements.NETWORK_UNMETERED) else Requirements(Requirements.NETWORK),
        )
    }

    fun refresh() {
        val values = mutableListOf<AnimeDownloadRecord>()
        val cursor: DownloadCursor = runCatching { manager.downloadIndex.getDownloads() }.getOrNull() ?: return
        // The index only has progress as of the last change of state; the live ones carry it now.
        val live = manager.currentDownloads.associateBy { it.request.id }
        val waitingForNetwork = manager.notMetRequirements != 0
        cursor.use {
            while (it.moveToNext()) {
                val download = live[it.download.request.id] ?: it.download
                val metadata = runCatching {
                    Json.decodeFromString(
                        AnimeDownloadMetadata.serializer(),
                        download.request.data.toString(Charsets.UTF_8),
                    )
                }.getOrNull() ?: continue
                values += AnimeDownloadRecord(
                    id = download.request.id,
                    metadata = metadata,
                    state = download.state,
                    percent = download.percentDownloaded.coerceAtLeast(0f),
                    bytesDownloaded = download.bytesDownloaded,
                    contentLength = download.contentLength,
                    error = download.failureReason.takeIf { download.state == Download.STATE_FAILED }?.let { "Download failed ($it)" },
                    waitingForNetwork = waitingForNetwork && download.state == Download.STATE_QUEUED,
                )
            }
        }
        mutableDownloads.value = values.sortedByDescending { it.completed }
        // Nothing announces progress, so it is asked for while something is downloading.
        if (progress?.isActive != true && values.any { it.state == Download.STATE_DOWNLOADING }) {
            progress = settingsScope.launch {
                do {
                    delay(1000)
                    refresh()
                } while (mutableDownloads.value.any { it.state == Download.STATE_DOWNLOADING })
            }
        }
    }

    fun cacheDataSourceFactory(headers: Map<String, String> = emptyMap()): CacheDataSource.Factory {
        val http = DefaultHttpDataSource.Factory().setDefaultRequestProperties(headers)
        return CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(DefaultDataSource.Factory(context, http))
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

}

private const val KeepWatchedMillis = 24 * 60 * 60 * 1000L
private const val SubtitleTimeoutMillis = 8_000
private const val PausedByUser = 1

internal object AnimeDownloadRuntime {
    private var database: StandaloneDatabaseProvider? = null
    private var cache: SimpleCache? = null
    private var manager: DownloadManager? = null
    private val executor: ExecutorService = Executors.newFixedThreadPool(3)

    @Synchronized
    fun cache(context: Context): SimpleCache = cache ?: run {
        val appContext = context.applicationContext
        val provider = database ?: StandaloneDatabaseProvider(appContext).also { database = it }
        val directory = File(appContext.filesDir, "downloads/media").apply { mkdirs() }
        SimpleCache(directory, NoOpCacheEvictor(), provider).also { cache = it }
    }

    @Synchronized
    fun manager(context: Context): DownloadManager = manager ?: run {
        val appContext = context.applicationContext
        val provider = database ?: StandaloneDatabaseProvider(appContext).also { database = it }
        val downloadCache = cache(appContext)
        val downloaderFactory = DownloaderFactory { request ->
            val metadata = runCatching {
                Json.decodeFromString(AnimeDownloadMetadata.serializer(), request.data.toString(Charsets.UTF_8))
            }.getOrNull()
            val http = DefaultHttpDataSource.Factory().setDefaultRequestProperties(metadata?.video?.headers.orEmpty())
            val upstream = DefaultDataSource.Factory(appContext, http)
            val cacheFactory = CacheDataSource.Factory()
                .setCache(downloadCache)
                .setUpstreamDataSourceFactory(upstream)
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
            DefaultDownloaderFactory(cacheFactory, executor).createDownloader(request)
        }
        DownloadManager(
            appContext,
            DefaultDownloadIndex(provider),
            downloaderFactory,
        ).apply {
            maxParallelDownloads = 2
            setRequirements(Requirements(Requirements.NETWORK_UNMETERED))
        }.also { manager = it }
    }
}
