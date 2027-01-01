package com.king_grey.yozora.ui.player

import com.king_grey.yozora.ui.components.IconMoves
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.height
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.MotionIcon
import com.king_grey.yozora.ui.components.MotionIconButton
import com.king_grey.yozora.ui.theme.YozoraText
import androidx.compose.foundation.layout.PaddingValues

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
    MotionIconButton(onClick = onClick, modifier = modifier.size(box)) {
        MotionIcon(icon, label, modifier = Modifier.size(size), tint = OnVideo)
    }
}

@Composable
internal fun PlayerTopBar(title: String, subtitle: String?, onBack: () -> Unit, actions: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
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
        MotionIconButton(onClick = onToggle, modifier = Modifier.size(96.dp)) {
            MotionIcon(
                if (playing) R.drawable.ic_pause else R.drawable.ic_play,
                stringResource(if (playing) R.string.player_pause else R.string.player_play),
                size = 60.dp,
                tint = OnVideo,
            )
        }
        BareIcon(R.drawable.ic_forward10, stringResource(R.string.player_forward_10), onForward10, size = 40.dp, box = 64.dp)
    }
}

/** The speed as words, not an icon: each tap moves to the next one and the number rolls over. */
@Composable
internal fun SpeedButton(label: String, description: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        // One width for every speed, so the button beside it does not move as the label changes.
        modifier = Modifier.width(64.dp).height(48.dp).semantics { contentDescription = description },
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = OnVideo),
    ) {
        AnimatedContent(
            targetState = label,
            transitionSpec = {
                (slideInVertically(spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn()) togetherWith
                    (slideOutVertically { -it } + fadeOut())
            },
            contentAlignment = Alignment.Center,
            label = "speed",
        ) { shown ->
            Text(shown, style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"), maxLines = 1)
        }
    }
}

/** Jumps over an opening or ending. */
@Composable
internal fun SkipButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconMoves { tap ->
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.then(tap),
            border = BorderStroke(1.dp, OnVideo.copy(alpha = 0.4f)),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.Black.copy(alpha = 0.35f), contentColor = OnVideo),
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"), maxLines = 1)
            Spacer(Modifier.width(6.dp))
            MotionIcon(R.drawable.ic_skip, null, size = 16.dp)
        }
    }
}

/** Under the slider: where the video is at its left end, how long it runs at its right. */
@Composable
internal fun Times(position: String, duration: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(position, style = YozoraText.Mono, color = OnVideo)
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
            MotionIcon(if (seconds > 0) R.drawable.ic_seek_forward else R.drawable.ic_seek_back, null, size = 36.dp, tint = OnVideo)
            Text(stringResource(R.string.player_seconds, kotlin.math.abs(seconds)), style = YozoraText.Mono, color = OnVideo)
        }
    }
}
