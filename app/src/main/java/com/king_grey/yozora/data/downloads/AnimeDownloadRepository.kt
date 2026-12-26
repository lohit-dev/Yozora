package com.king_grey.yozora.data.downloads

import android.content.Context
import android.net.Uri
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
import com.king_grey.yozora.data.repositories.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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
)

data class AnimeDownloadRecord(
    val id: String,
    val metadata: AnimeDownloadMetadata,
    val state: Int,
    val percent: Float,
    val bytesDownloaded: Long,
    val contentLength: Long,
    val error: String?,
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
    private val settingsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        manager.addListener(object : DownloadManager.Listener {
            override fun onDownloadChanged(manager: DownloadManager, download: Download, finalException: Exception?) {
                refresh()
            }

            override fun onDownloadRemoved(manager: DownloadManager, download: Download) {
                refresh()
            }
        })
        settingsScope.launch {
            settingsRepository.settings.collect { settings ->
                setWifiOnly(settings.isOn(com.king_grey.yozora.data.models.Toggle.WifiOnly))
                manager.resumeDownloads()
            }
        }
        refresh()
    }

    suspend fun enqueue(
        showTitle: String,
        episodeTitle: String,
        sourceName: String,
        video: AnimeVideo,
        sourcePackage: String? = null,
        sourceKey: Long? = null,
        sourceEpisodeUrl: String? = null,
    ): String {
        val settings = settingsRepository.settings.first()
        manager.setRequirements(
            if (settings.isOn(com.king_grey.yozora.data.models.Toggle.WifiOnly)) {
                Requirements(Requirements.NETWORK_UNMETERED)
            } else {
                Requirements(Requirements.NETWORK)
            },
        )
        val metadata = AnimeDownloadMetadata(
            showTitle,
            episodeTitle,
            sourceName,
            video,
            sourcePackage,
            sourceKey,
            sourceEpisodeUrl,
        )
        val id = "anime-${java.util.UUID.randomUUID()}"
        val request = DownloadRequest.Builder(id, Uri.parse(video.url))
            .setMimeType(video.videoType)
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
        val cursor: DownloadCursor = runCatching { manager.downloadIndex.getDownloads() }.getOrNull() ?: return
        val values = mutableListOf<AnimeDownloadRecord>()
        cursor.use {
            while (it.moveToNext()) {
                val download = it.download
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
                    percent = download.percentDownloaded,
                    bytesDownloaded = download.bytesDownloaded,
                    contentLength = download.contentLength,
                    error = download.failureReason.takeIf { download.state == Download.STATE_FAILED }?.let { "Download failed ($it)" },
                )
            }
        }
        mutableDownloads.value = values.sortedByDescending { it.completed }
    }

    fun cacheDataSourceFactory(headers: Map<String, String> = emptyMap()): CacheDataSource.Factory {
        val http = DefaultHttpDataSource.Factory().setDefaultRequestProperties(headers)
        return CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(DefaultDataSource.Factory(context, http))
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

}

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
