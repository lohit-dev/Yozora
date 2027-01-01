package com.king_grey.yozora.ui.player

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.core.content.ContextCompat
import com.king_grey.yozora.R

private const val PipBroadcast = "com.king_grey.yozora.PLAYER_CONTROL"
private const val PipControl = "control"
private const val Rewind = 1
private const val PlayPause = 2
private const val Forward = 3

private fun action(context: Context, code: Int, @DrawableRes icon: Int, @StringRes label: Int): RemoteAction {
    val intent = Intent(PipBroadcast).setPackage(context.packageName).putExtra(PipControl, code)
    val pending = PendingIntent.getBroadcast(context, code, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    val title = context.getString(label)
    return RemoteAction(Icon.createWithResource(context, icon), title, title, pending)
}

/** Back ten, play or pause, forward ten, as the buttons on the small window. */
private fun params(context: Context, playing: Boolean, autoEnter: Boolean): PictureInPictureParams {
    val builder = PictureInPictureParams.Builder()
        .setAspectRatio(Rational(16, 9))
        .setActions(
            listOf(
                action(context, Rewind, R.drawable.ic_replay10, R.string.player_back_10),
                if (playing) {
                    action(context, PlayPause, R.drawable.ic_pause, R.string.player_pause)
                } else {
                    action(context, PlayPause, R.drawable.ic_play, R.string.player_play)
                },
                action(context, Forward, R.drawable.ic_forward10, R.string.player_forward_10),
            ),
        )
    if (Build.VERSION.SDK_INT >= 31) builder.setAutoEnterEnabled(autoEnter)
    return builder.build()
}

fun ComponentActivity.enterPlayerPip(playing: Boolean) {
    runCatching { enterPictureInPictureMode(params(this, playing, autoEnter = false)) }
}

/**
 * Keeps the small window's buttons in step with the player, and moves into it by itself when the user goes
 * home while something is playing. Everything is undone when the player closes.
 */
@Composable
internal fun PictureInPictureControls(
    activity: ComponentActivity?,
    playing: Boolean,
    /** False once the player is on its way out. */
    active: Boolean,
    onRewind: () -> Unit,
    onPlayPause: () -> Unit,
    onForward: () -> Unit,
    /** Whether going home moves into the small window by itself. */
    autoEnter: Boolean = true,
) {
    if (activity == null) return
    val rewind = rememberLatest(onRewind)
    val playPause = rememberLatest(onPlayPause)
    val forward = rememberLatest(onForward)
    val isPlaying by rememberUpdatedState(playing)
    val isActive by rememberUpdatedState(active)
    val auto by rememberUpdatedState(autoEnter)

    DisposableEffect(activity) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.getIntExtra(PipControl, 0)) {
                    Rewind -> rewind.value()
                    PlayPause -> playPause.value()
                    Forward -> forward.value()
                }
            }
        }
        ContextCompat.registerReceiver(activity, receiver, IntentFilter(PipBroadcast), ContextCompat.RECEIVER_NOT_EXPORTED)
        // Before Android 12 there is no automatic entry, so leaving is caught here.
        val leaving = Runnable {
            if (Build.VERSION.SDK_INT < 31 && auto && isActive && isPlaying) activity.enterPlayerPip(true)
        }
        activity.addOnUserLeaveHintListener(leaving)
        onDispose {
            activity.removeOnUserLeaveHintListener(leaving)
            activity.unregisterReceiver(receiver)
            if (Build.VERSION.SDK_INT >= 31) {
                runCatching { activity.setPictureInPictureParams(PictureInPictureParams.Builder().setAutoEnterEnabled(false).build()) }
            }
        }
    }
    LaunchedEffect(activity, playing, active, autoEnter) {
        runCatching { activity.setPictureInPictureParams(params(activity, playing, autoEnter = autoEnter && active && playing)) }
    }
}
