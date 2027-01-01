package com.king_grey.yozora.notifications

import com.king_grey.yozora.data.models.CurrentSettings
import com.king_grey.yozora.data.models.Toggle
import java.time.LocalTime
import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.king_grey.yozora.MainActivity
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.AppNotification
import com.king_grey.yozora.data.models.NotificationKind
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Shows an [AppNotification] in the system tray; tapping it opens the show. */
class Notifier @Inject constructor(@ApplicationContext private val context: Context) {

    suspend fun post(item: AppNotification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val manager = NotificationManagerCompat.from(context)
        val (channel, name) = when (item.kind) {
            NotificationKind.Episode -> "episodes" to R.string.notifications_episodes
            NotificationKind.Season -> "seasons" to R.string.notifications_seasons
            NotificationKind.Reminder -> "reminders" to R.string.notifications_reminders
        }
        val notificationId = 31 * item.id.hashCode() + item.kind.ordinal
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(channel, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(name))
                .build(),
        )

        val open = Intent(Intent.ACTION_VIEW, "yozora://title/${item.titleId}".toUri(), context, MainActivity::class.java)
            // A fresh task, so the link is opened once instead of the app restarting to handle it.
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val tap = PendingIntent.getActivity(
            context, notificationId, open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val cover = picture(item.cover)
        val settings = CurrentSettings.value
        val quiet = settings.isOn(Toggle.QuietHours) && LocalTime.now().hour in settings.quietRange
        val text = context.getString(R.string.notification_aired, item.episode)
        manager.notify(
            notificationId,
            NotificationCompat.Builder(context, channel)
                .setSmallIcon(R.drawable.ic_bell)
                .setContentTitle(item.title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setLargeIcon(cover)
                .setWhen(item.at.toEpochMilli())
                .setShowWhen(true)
                .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
                .setContentIntent(tap)
                .setAutoCancel(true)
                .setSilent(quiet)
                .build(),
        )
    }

    /** The show's poster; a notification without it is better than none, so a failure is just no picture. */
    private suspend fun picture(url: String): Bitmap? {
        if (url.isBlank()) return null
        val request = ImageRequest.Builder(context).data(url).size(256).allowHardware(false).build()
        return (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image?.toBitmap()
    }
}
