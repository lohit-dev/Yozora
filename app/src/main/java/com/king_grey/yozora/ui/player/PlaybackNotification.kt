package com.king_grey.yozora.ui.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.king_grey.yozora.R

private const val ChannelId = "playback"
private const val NotificationId = 2902
private const val Broadcast = "com.king_grey.yozora.MEDIA_CONTROL"
private const val Control = "control"
private const val Rewind = 1
private const val PlayPause = 2
private const val Forward = 3

/**
 * The media controls in the notification shade and on the lock screen while the player is open. Gone when
 * it closes.
 */
@Composable
internal fun PlaybackNotification(
    title: String,
    showTitle: String?,
    /** Pictures to try in order: the episode's, then the show's. */
    artwork: List<String>,
    playing: Boolean,
    position: () -> Long,
    duration: Long,
    onPlayPause: () -> Unit,
    onSeekBy: (Int) -> Unit,
    onSeekTo: (Long) -> Unit,
) {
    val context = LocalContext.current
    val playPause = rememberLatest(onPlayPause)
    val seekBy = rememberLatest(onSeekBy)
    val seekTo = rememberLatest(onSeekTo)
    val isPlaying by rememberUpdatedState(playing)
    val session = remember { MediaSession(context, "yozora") }
    var picture by remember(artwork) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(artwork) {
        for (url in artwork) {
            val request = ImageRequest.Builder(context).data(url).size(512).allowHardware(false).build()
            val loaded = (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image?.toBitmap()
            if (loaded != null) {
                picture = loaded
                break
            }
        }
    }

    DisposableEffect(session) {
        // Android 13 and later drives the buttons through the session; before that, through the broadcast.
        session.setCallback(object : MediaSession.Callback() {
            override fun onPlay() {
                if (!isPlaying) playPause.value()
            }

            override fun onPause() {
                if (isPlaying) playPause.value()
            }

            override fun onRewind() = seekBy.value(-10)

            override fun onFastForward() = seekBy.value(10)

            override fun onSeekTo(pos: Long) = seekTo.value(pos)

            override fun onCustomAction(action: String, extras: android.os.Bundle?) = seekBy.value(if (action == "back") -10 else 10)
        })
        session.isActive = true
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.getIntExtra(Control, 0)) {
                    Rewind -> seekBy.value(-10)
                    PlayPause -> playPause.value()
                    Forward -> seekBy.value(10)
                }
            }
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(Broadcast), ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {
            context.unregisterReceiver(receiver)
            context.getSystemService(NotificationManager::class.java).cancel(NotificationId)
            session.release()
        }
    }

    LaunchedEffect(session, title, showTitle, playing, duration, picture) {
        val actions = PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_REWIND or PlaybackState.ACTION_FAST_FORWARD or PlaybackState.ACTION_SEEK_TO
        session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(actions)
                .setState(if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED, position(), if (playing) 1f else 0f)
                .addCustomAction(PlaybackState.CustomAction.Builder("back", context.getString(R.string.player_back_10), R.drawable.ic_replay10).build())
                .addCustomAction(PlaybackState.CustomAction.Builder("forward", context.getString(R.string.player_forward_10), R.drawable.ic_forward10).build())
                .build(),
        )
        session.setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, showTitle.orEmpty())
                .putLong(MediaMetadata.METADATA_KEY_DURATION, duration)
                .apply { picture?.let { putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, it) } }
                .build(),
        )

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(ChannelId, context.getString(R.string.playback_notification_channel), NotificationManager.IMPORTANCE_LOW),
        )
        fun action(code: Int, icon: Int, label: Int): Notification.Action {
            val intent = Intent(Broadcast).setPackage(context.packageName).putExtra(Control, code)
            val pending = PendingIntent.getBroadcast(context, code, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            return Notification.Action.Builder(Icon.createWithResource(context, icon), context.getString(label), pending).build()
        }
        val builder = Notification.Builder(context, ChannelId)
            .setSmallIcon(R.drawable.ic_play)
            .setContentTitle(title)
            .setContentText(showTitle)
            .setOngoing(playing)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .addAction(action(Rewind, R.drawable.ic_replay10, R.string.player_back_10))
            .addAction(
                if (playing) {
                    action(PlayPause, R.drawable.ic_pause, R.string.player_pause)
                } else {
                    action(PlayPause, R.drawable.ic_play, R.string.player_play)
                },
            )
            .addAction(action(Forward, R.drawable.ic_forward10, R.string.player_forward_10))
            .setStyle(Notification.MediaStyle().setMediaSession(session.sessionToken).setShowActionsInCompactView(0, 1, 2))
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            builder.setContentIntent(PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE))
        }
        picture?.let { builder.setLargeIcon(it) }
        manager.notify(NotificationId, builder.build())
    }
}
