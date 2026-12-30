package com.king_grey.yozora.ui.player

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.MorphIcon
import com.king_grey.yozora.ui.theme.YozoraText

/** Everything drawn over the picture is this, whatever the theme. */
internal val OnVideo = Color(0xFFF4F4F1)
internal val OnVideoDim = OnVideo.copy(alpha = 0.65f)

/** The wider of the two display cutouts, used on both sides so what is centred stays centred on the picture. */
@Composable
internal fun cutoutSide(): Dp {
    val cutout = WindowInsets.displayCutout
    val direction = LocalLayoutDirection.current
    return with(LocalDensity.current) { maxOf(cutout.getLeft(this, direction), cutout.getRight(this, direction)).toDp() }
}

/** A bare icon: Material's IconButton has no container, only a ripple while pressed. */
@Composable
internal fun BareIcon(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    box: Dp = 48.dp,
) {
    IconButton(onClick = onClick, modifier = modifier.size(box)) {
        Icon(painterResource(icon), contentDescription = label, tint = OnVideo, modifier = Modifier.size(size))
    }
}

@Composable
internal fun PlayerTopBar(title: String, subtitle: String?, onBack: () -> Unit, actions: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        BareIcon(R.drawable.ic_back, stringResource(R.string.back), onBack)
        // A title stops at a comfortable line length however wide the screen is.
        Box(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            Column(Modifier.widthIn(max = 480.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = OnVideo, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = OnVideoDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        actions()
    }
}

/** Back ten, play or pause, forward ten. */
@Composable
internal fun Transport(playing: Boolean, onToggle: () -> Unit, onBack10: () -> Unit, onForward10: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(64.dp), verticalAlignment = Alignment.CenterVertically) {
        BareIcon(R.drawable.ic_replay10, stringResource(R.string.player_back_10), onBack10, size = 40.dp, box = 64.dp)
        IconButton(onClick = onToggle, modifier = Modifier.size(96.dp)) {
            MorphIcon(
                if (playing) R.drawable.ic_pause else R.drawable.ic_play,
                stringResource(if (playing) R.string.player_pause else R.string.player_play),
                size = 60.dp,
                tint = OnVideo,
            )
        }
        BareIcon(R.drawable.ic_forward10, stringResource(R.string.player_forward_10), onForward10, size = 40.dp, box = 64.dp)
    }
}

/** An icon with its name, as a Material text button. */
@Composable
internal fun PlayerAction(@DrawableRes icon: Int, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = modifier, colors = ButtonDefaults.textButtonColors(contentColor = OnVideo)) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), maxLines = 1)
    }
}

/** Jumps over an opening or ending. */
@Composable
internal fun SkipButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        border = BorderStroke(1.dp, OnVideo.copy(alpha = 0.4f)),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.Black.copy(alpha = 0.35f), contentColor = OnVideo),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"), maxLines = 1)
    }
}

/** Where the video is, and how long it runs, as one line. */
@Composable
internal fun Times(position: String, duration: String, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(position, style = YozoraText.Mono, color = OnVideo)
        Text("/", style = YozoraText.Mono, color = OnVideoDim)
        Text(duration, style = YozoraText.Mono, color = OnVideoDim)
    }
}

/** What a swipe or a hold is doing, at the top of the picture. */
@Composable
internal fun Readout(label: String, modifier: Modifier = Modifier) {
    Text(
        label,
        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
        color = OnVideo,
        modifier = modifier.background(Color.Black.copy(alpha = 0.6f), CircleShape).padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/** "20 seconds" on the half that was double tapped. */
@Composable
internal fun SeekFlash(seconds: Int, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                // Without a number of its own: the total under it says how far.
                painterResource(if (seconds > 0) R.drawable.ic_seek_forward else R.drawable.ic_seek_back),
                contentDescription = null,
                tint = OnVideo,
                modifier = Modifier.size(36.dp),
            )
            Text(stringResource(R.string.player_seconds, kotlin.math.abs(seconds)), style = YozoraText.Mono, color = OnVideo)
        }
    }
}

/** The speeds in a line above the slider, opened from the speed button. */
@Composable
internal fun SpeedChoices(speeds: List<Float>, selected: Float, label: (Float) -> String, onChoose: (Float) -> Unit) {
    Row(Modifier.background(Color.Black.copy(alpha = 0.75f), CircleShape).padding(4.dp)) {
        speeds.forEach { speed ->
            val chosen = speed == selected
            TextButton(
                onClick = { onChoose(speed) },
                colors = ButtonDefaults.textButtonColors(
                    containerColor = if (chosen) OnVideo else Color.Transparent,
                    contentColor = if (chosen) Color.Black else OnVideo,
                ),
            ) {
                Text(label(speed), style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), maxLines = 1)
            }
        }
    }
}

/** The one control left while the screen is locked. */
@Composable
internal fun UnlockButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.dp, OnVideo.copy(alpha = 0.5f)),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.Black.copy(alpha = 0.75f), contentColor = OnVideo),
    ) {
        Icon(painterResource(R.drawable.ic_unlock), contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.player_unlock), style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}
