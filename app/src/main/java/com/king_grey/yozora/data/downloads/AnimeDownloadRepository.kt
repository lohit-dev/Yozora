package com.king_grey.yozora.data.downloads

import android.content.Context
import android.net.Uri
import android.os.SystemClock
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
import com.king_grey.yozora.data.models.DownloadQuality
import com.king_grey.yozora.data.models.Toggle
import com.king_grey.yozora.data.repositories.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.net.URL
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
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
    val episodeNumber: Int? = null,
    /** AniList's id, when the episode was saved from a show opened from its title page. */
    val titleId: Long? = null,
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
    val bytesPerSecond: Long = 0,
    /** Asked for, and its links are still being fetched. */
    val preparing: Boolean = false,
    val release: ReleaseInfo? = null,
) {
    val completed: Boolean get() = state == Download.STATE_COMPLETED

    /** The episode's number, read from its title for downloads saved without one. */
    val number: Int?
        get() = metadata.episodeNumber ?: FirstNumber.find(metadata.episodeTitle)?.value?.toIntOrNull()

    /** Whether this is the given episode, whichever source it was saved from. */
    fun isEpisode(show: String, episode: Int?, url: String?): Boolean =
        (url != null && url == metadata.sourceEpisodeUrl) ||
            (episode != null && episode == number && sameShow(show, metadata.showTitle))
}

private val FirstNumber = Regex("\\d+")
private val Spaces = Regex("\\s+")

private fun sameShow(a: String, b: String) = a.trim().replace(Spaces, " ").equals(b.trim().replace(Spaces, " "), ignoreCase = true)

@Singleton
class AnimeDownloadRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val releases: ReleaseStore,
) {
    private val cache get() = AnimeDownloadRuntime.cache(context)
    private val manager get() = AnimeDownloadRuntime.manager(context)

    private val mutableDownloads = MutableStateFlow<List<AnimeDownloadRecord>>(emptyList())
    val downloads: StateFlow<List<AnimeDownloadRecord>> = mutableDownloads.asStateFlow()
    // DownloadManager is only safe to call from the thread that made it.
    private val settingsScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var progress: Job? = null
    private var lookingUp: Job? = null
    // Downloads asked for but not yet known to the download manager. Main thread only.
    private val pending = linkedMapOf<String, AnimeDownloadRecord>()
    // Bytes and time at the last look, for the speed.
    private val samples = mutableMapOf<String, Pair<Long, Long>>()
    private val speeds = mutableMapOf<String, Long>()
    // Swiped or deleted, and still able to come back. Main thread only.
    private val removing = mutableMapOf<String, Job>()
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

    /**
     * Shows the download at once, before its links are known. Returns the id to pass to [enqueue], or null and
     * the record already there when this episode is saved or on its way.
     */
    fun reserve(
        showTitle: String,
        episodeTitle: String,
        episodeNumber: Int?,
        sourceName: String,
        sourceEpisodeUrl: String?,
        thumbnailUrl: String?,
        titleId: Long? = null,
    ): Pair<String?, AnimeDownloadRecord?> {
        val old = mutableDownloads.value.firstOrNull { it.isEpisode(showTitle, episodeNumber, sourceEpisodeUrl) }
        if (old != null && old.state != Download.STATE_FAILED) return null to old
        // A failed one is replaced by the new attempt.
        if (old != null) remove(old.id)
        val id = "anime-${java.util.UUID.randomUUID()}"
        pending[id] = AnimeDownloadRecord(
            id = id,
            metadata = AnimeDownloadMetadata(
                showTitle = showTitle,
                episodeTitle = episodeTitle,
                sourceName = sourceName,
                video = AnimeVideo(url = "", quality = ""),
                sourceEpisodeUrl = sourceEpisodeUrl,
                thumbnail = thumbnailUrl?.takeIf(String::isNotBlank),
                episodeNumber = episodeNumber,
                titleId = titleId,
            ),
            state = Download.STATE_QUEUED,
            percent = 0f,
            bytesDownloaded = 0,
            contentLength = 0,
            error = null,
            preparing = true,
        )
        mutableDownloads.value = mutableDownloads.value.filterNot { it.id == old?.id } + pending.getValue(id)
        return id to null
    }

    /** Gives up on a reserved download. */
    fun release(id: String) {
        pending.remove(id)
        mutableDownloads.value = mutableDownloads.value.filterNot { it.id == id && it.preparing }
    }

    suspend fun enqueue(
        id: String,
        video: AnimeVideo,
        quality: DownloadQuality,
        sourcePackage: String? = null,
        sourceKey: Long? = null,
        /** The resolution of the stream the user picked, when it names one. */
        height: Int? = null,
    ) = withContext(Dispatchers.Main.immediate) {
        // Removed while its links were being fetched.
        val reserved = pending[id]?.metadata ?: return@withContext
        val settings = settingsRepository.settings.first()
        setWifiOnly(settings.isOn(Toggle.WifiOnly))
        val chosen = variantOf(video, quality, height)
        val stored = keepSubtitles(id, chosen)
        val thumbnail = keepThumbnail(id, reserved.thumbnail)
        if (id !in pending) {
            subtitleFolder(id).deleteRecursively()
            return@withContext
        }
        val metadata = reserved.copy(
            video = stored,
            sourcePackage = sourcePackage,
            sourceKey = sourceKey,
            thumbnail = thumbnail,
        )
        val request = DownloadRequest.Builder(id, Uri.parse(chosen.url))
            .setMimeType(chosen.videoType ?: MimeTypes.APPLICATION_M3U8.takeIf { chosen.url.substringBefore('?').endsWith(".m3u8", ignoreCase = true) })
            .setData(Json.encodeToString(AnimeDownloadMetadata.serializer(), metadata).toByteArray())
            .build()
        DownloadService.sendAddDownload(context, YozoraDownloadService::class.java, request, true)
    }

    /**
     * A playlist that lists several resolutions is narrowed to the one asked for, so only that is fetched.
     * One whose sound is a separate playlist is left whole, or the download would be silent.
     */
    private suspend fun variantOf(video: AnimeVideo, quality: DownloadQuality, height: Int?): AnimeVideo = withContext(Dispatchers.IO) {
        if (!video.url.substringBefore('?').endsWith(".m3u8", ignoreCase = true)) return@withContext video
        runCatching {
            val connection = URL(video.url).openConnection()
            connection.connectTimeout = SubtitleTimeoutMillis
            connection.readTimeout = SubtitleTimeoutMillis
            video.headers.forEach { (key, value) -> connection.setRequestProperty(key, value) }
            val lines = connection.getInputStream().bufferedReader().use { it.readLines() }
            if (lines.any { it.startsWith("#EXT-X-MEDIA:") && "TYPE=AUDIO" in it && "URI=" in it }) return@runCatching video
            val variants = lines.mapIndexedNotNull { index, line ->
                if (!line.startsWith("#EXT-X-STREAM-INF:")) return@mapIndexedNotNull null
                val height = VariantHeight.find(line)?.groupValues?.get(1)?.toIntOrNull() ?: return@mapIndexedNotNull null
                val path = lines.drop(index + 1).firstOrNull { it.isNotBlank() && !it.startsWith("#") } ?: return@mapIndexedNotNull null
                height to URL(connection.url, path.trim()).toString()
            }
            val wanted = height ?: quality.height.takeIf { quality != DownloadQuality.Best }
            val pick = if (wanted == null) variants.maxByOrNull { it.first } else variants.minByOrNull { abs(it.first - wanted) }
            if (pick == null) video else video.copy(url = pick.second, quality = "${pick.first}p")
        }.getOrDefault(video)
    }

    /** Hides a download at once and deletes it after [UndoMillis], unless [undoRemove] is called first. */
    fun removeLater(id: String) {
        removing.remove(id)?.cancel()
        removing[id] = settingsScope.launch {
            delay(UndoMillis)
            removing.remove(id)
            remove(id)
        }
        mutableDownloads.value = mutableDownloads.value.filterNot { it.id == id }
    }

    fun undoRemove(id: String) {
        removing.remove(id)?.cancel()
        refresh()
    }

    fun remove(id: String) {
        if (pending.containsKey(id)) {
            release(id)
            return
        }
        DownloadService.sendRemoveDownload(context, YozoraDownloadService::class.java, id, true)
    }

    fun removeAll() {
        pending.clear()
        mutableDownloads.value = mutableDownloads.value.filterNot { it.preparing }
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
                pending.remove(download.request.id)
                values += AnimeDownloadRecord(
                    id = download.request.id,
                    metadata = metadata,
                    state = download.state,
                    percent = download.percentDownloaded.coerceAtLeast(0f),
                    bytesDownloaded = download.bytesDownloaded,
                    contentLength = download.contentLength,
                    error = download.failureReason.takeIf { download.state == Download.STATE_FAILED }?.let { "Download failed ($it)" },
                    waitingForNetwork = waitingForNetwork && download.state == Download.STATE_QUEUED,
                    bytesPerSecond = speedOf(download),
                    release = releases.of(metadata),
                )
            }
        }
        mutableDownloads.value = (values.sortedByDescending { it.completed } + pending.values).filterNot { it.id in removing }
        val unknown = releases.missing(values.map { it.metadata })
        if (unknown.isNotEmpty() && lookingUp?.isActive != true) {
            lookingUp = settingsScope.launch { if (releases.fetch(unknown)) refresh() }
        }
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

    private fun speedOf(download: Download): Long {
        val id = download.request.id
        if (download.state != Download.STATE_DOWNLOADING) {
            samples.remove(id)
            speeds.remove(id)
            return 0
        }
        val now = SystemClock.elapsedRealtime()
        val last = samples[id]
        // Changes of state ask in between the ticks; too short a gap would give a wild number.
        if (last == null || now - last.second >= 900) {
            if (last != null) speeds[id] = (download.bytesDownloaded - last.first).coerceAtLeast(0) * 1000 / (now - last.second)
            samples[id] = download.bytesDownloaded to now
        }
        return speeds[id] ?: 0
    }

    fun cacheDataSourceFactory(headers: Map<String, String> = emptyMap()): CacheDataSource.Factory {
        val http = DefaultHttpDataSource.Factory().setDefaultRequestProperties(headers)
        return CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(DefaultDataSource.Factory(context, http))
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

}

private const val UndoMillis = 5_000L
private const val KeepWatchedMillis = 24 * 60 * 60 * 1000L
private const val SubtitleTimeoutMillis = 8_000
internal const val PausedByUser = 1
private val VariantHeight = Regex("RESOLUTION=\\d+x(\\d+)")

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
            addListener(object : DownloadManager.Listener {
                override fun onDownloadChanged(manager: DownloadManager, download: Download, finalException: Exception?) {
                    DownloadNotifications.update(appContext, download)
                }

                override fun onDownloadRemoved(manager: DownloadManager, download: Download) {
                    DownloadNotifications.remove(appContext, download.request.id)
                }
            })
            maxParallelDownloads = 2
            setRequirements(Requirements(Requirements.NETWORK_UNMETERED))
        }.also { manager = it }
    }
}
