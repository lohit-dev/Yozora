package com.king_grey.yozora.data.downloads

import com.king_grey.yozora.data.models.CurrentSettings
import com.king_grey.yozora.data.models.Toggle
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.SystemClock
import android.text.format.Formatter
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadService
import com.king_grey.yozora.R
import kotlinx.serialization.json.Json

/**
 * The download notifications: one that follows what is being fetched, with Pause and Cancel, and one per
 * episode that stays when it is done, paused or has failed.
 */
@UnstableApi
internal object DownloadNotifications {
    const val ChannelId = "anime_downloads"

    private val samples = mutableMapOf<String, Pair<Long, Long>>()
    private val speeds = mutableMapOf<String, Long>()

    /** Low importance: progress is there to look at, not to interrupt with. */
    fun createChannel(context: Context) {
        val channel = NotificationChannel(ChannelId, context.getString(R.string.download_notification_channel), NotificationManager.IMPORTANCE_LOW)
        channel.description = context.getString(R.string.download_notification_description)
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun progress(context: Context, downloads: List<Download>, notMetRequirements: Int): Notification {
        createChannel(context)
        val running = downloads.filter { it.state == Download.STATE_DOWNLOADING }
        val queued = downloads.count { it.state == Download.STATE_QUEUED || it.state == Download.STATE_RESTARTING }
        val current = running.firstOrNull() ?: downloads.firstOrNull { it.state == Download.STATE_QUEUED }
        val builder = base(context).setOngoing(true).setOnlyAlertOnce(true).setCategory(Notification.CATEGORY_PROGRESS)
        val metadata = current?.let(::metadataOf)
        if (current == null || metadata == null) {
            return builder.setContentTitle(context.getString(R.string.download_notification_title)).setProgress(100, 0, true).build()
        }
        val percent = current.percentDownloaded.coerceIn(0f, 100f).toInt()
        val speed = speedOf(current)
        val text = buildList {
            if (notMetRequirements != 0) {
                add(context.getString(R.string.downloads_paused))
            } else {
                add("$percent%")
                if (speed > 0) add(context.getString(R.string.downloads_speed, Formatter.formatShortFileSize(context, speed)))
            }
            // The other running one and those waiting behind it.
            val others = running.size + queued - 1
            if (others > 0) add(context.getString(R.string.downloads_more, others))
        }.joinToString(" · ")
        val id = current.request.id
        builder
            .setContentTitle(metadata.showTitle)
            .setContentText(text)
            .setSubText(metadata.episodeTitle)
            .setProgress(100, percent, current.percentDownloaded <= 0f)
            .addAction(action(context, R.drawable.ic_pause, R.string.download_pause, pause(context, id, PausedByUser)))
            .addAction(action(context, R.drawable.ic_close, R.string.download_cancel, cancel(context, id)))
        picture(metadata)?.let(builder::setLargeIcon)
        return builder.build()
    }

    /** Says how one download ended, or that it was paused; anything else takes that note away. */
    fun update(context: Context, download: Download) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val id = download.request.id
        val metadata = metadataOf(download)
        val state = download.state
        val ended = state == Download.STATE_COMPLETED || state == Download.STATE_FAILED || state == Download.STATE_STOPPED
        val unwanted = state == Download.STATE_COMPLETED && !CurrentSettings.value.isOn(Toggle.NotifyDownloads)
        if (metadata == null || !ended || unwanted) {
            manager.cancel(id.hashCode())
            return
        }
        createChannel(context)
        val builder = base(context)
            .setContentTitle(metadata.showTitle)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
        val status = when (state) {
            Download.STATE_COMPLETED -> context.getString(R.string.downloads_complete)
            Download.STATE_FAILED -> context.getString(R.string.downloads_failed)
            else -> context.getString(R.string.download_paused)
        }
        builder.setContentText(metadata.episodeTitle + " · " + status)
        if (state == Download.STATE_STOPPED) {
            builder
                .addAction(action(context, R.drawable.ic_play, R.string.download_resume, pause(context, id, Download.STOP_REASON_NONE)))
                .addAction(action(context, R.drawable.ic_close, R.string.download_cancel, cancel(context, id)))
        }
        picture(metadata)?.let(builder::setLargeIcon)
        manager.notify(id.hashCode(), builder.build())
    }

    fun remove(context: Context, id: String) {
        context.getSystemService(NotificationManager::class.java).cancel(id.hashCode())
    }

    private fun base(context: Context): Notification.Builder {
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val builder = Notification.Builder(context, ChannelId).setSmallIcon(R.drawable.ic_download)
        if (open != null) builder.setContentIntent(PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE))
        return builder
    }

    private fun action(context: Context, icon: Int, label: Int, intent: PendingIntent): Notification.Action =
        Notification.Action.Builder(Icon.createWithResource(context, icon), context.getString(label), intent).build()

    private fun pause(context: Context, id: String, reason: Int): PendingIntent = PendingIntent.getForegroundService(
        context,
        // Extras do not tell intents apart, so each download and button needs its own number.
        (id + "stop" + reason).hashCode(),
        DownloadService.buildSetStopReasonIntent(context, YozoraDownloadService::class.java, id, reason, true),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun cancel(context: Context, id: String): PendingIntent = PendingIntent.getForegroundService(
        context,
        (id + "cancel").hashCode(),
        DownloadService.buildRemoveDownloadIntent(context, YozoraDownloadService::class.java, id, true),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun metadataOf(download: Download): AnimeDownloadMetadata? = runCatching {
        Json.decodeFromString(AnimeDownloadMetadata.serializer(), download.request.data.toString(Charsets.UTF_8))
    }.getOrNull()

    private fun picture(metadata: AnimeDownloadMetadata): Icon? {
        val path = metadata.thumbnail?.let(Uri::parse)?.takeIf { it.scheme == "file" }?.path ?: return null
        return BitmapFactory.decodeFile(path)?.let(Icon::createWithBitmap)
    }

    private fun speedOf(download: Download): Long {
        val id = download.request.id
        val now = SystemClock.elapsedRealtime()
        val last = samples[id]
        if (last == null || now - last.second >= 900) {
            if (last != null) speeds[id] = (download.bytesDownloaded - last.first).coerceAtLeast(0) * 1000 / (now - last.second)
            samples[id] = download.bytesDownloaded to now
        }
        return speeds[id] ?: 0
    }
}
