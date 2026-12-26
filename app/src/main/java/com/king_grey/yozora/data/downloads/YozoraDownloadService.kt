package com.king_grey.yozora.data.downloads

import android.app.Notification
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadNotificationHelper
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.Scheduler
import com.king_grey.yozora.data.repositories.AnimeExtensionRepository
import com.king_grey.yozora.data.repositories.AnimeExtensionRuntime
import com.king_grey.yozora.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json

@AndroidEntryPoint
@UnstableApi
class YozoraDownloadService : DownloadService(
    FOREGROUND_ID,
    DEFAULT_FOREGROUND_NOTIFICATION_UPDATE_INTERVAL,
    CHANNEL_ID,
    R.string.download_notification_channel,
    R.string.download_notification_description,
) {
    @Inject lateinit var extensionRepository: AnimeExtensionRepository
    @Inject lateinit var extensionRuntime: AnimeExtensionRuntime
    private val notifications by lazy { DownloadNotificationHelper(this, CHANNEL_ID) }

    override fun getDownloadManager(): DownloadManager {
        val manager = AnimeDownloadRuntime.manager(this)
        runBlocking(Dispatchers.IO) {
            val neededPackages = buildSet {
                manager.downloadIndex.getDownloads().use { cursor ->
                    while (cursor.moveToNext()) {
                        val download = cursor.download
                        if (download.state == Download.STATE_COMPLETED || download.state == Download.STATE_REMOVING) continue
                        runCatching {
                            Json.decodeFromString(
                                AnimeDownloadMetadata.serializer(),
                                download.request.data.toString(Charsets.UTF_8),
                            )
                        }.getOrNull()?.sourcePackage?.let(::add)
                    }
                }
            }
            if (neededPackages.isNotEmpty()) {
                extensionRepository.installed()
                    .filter { it.packageName in neededPackages }
                    .forEach { extensionRuntime.prepare(it) }
            }
        }
        return manager
    }

    override fun getScheduler(): Scheduler? = null

    override fun getForegroundNotification(
        downloads: MutableList<Download>,
        notMetRequirements: Int,
    ): Notification = notifications.buildProgressNotification(
        this,
        R.drawable.ic_download,
        null,
        getString(R.string.download_notification_title),
        downloads,
        notMetRequirements,
    )

    private companion object {
        const val FOREGROUND_ID = 2901
        const val CHANNEL_ID = "anime_downloads"
    }
}
