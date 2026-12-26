package com.king_grey.yozora.ui.player

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.MorphIcon
import com.king_grey.yozora.ui.theme.YozoraText
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Everything drawn over the picture is this, whatever the theme. */
internal val OnVideo = Color(0xFFF4F4F1)
internal val OnVideoDim = OnVideo.copy(alpha = 0.65f)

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
        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = OnVideo, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = OnVideoDim, maxLines = 1)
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
internal fun PlayerAction(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, colors = ButtonDefaults.textButtonColors(contentColor = OnVideo)) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
internal fun Times(left: String, right: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(left, style = YozoraText.Mono, color = OnVideo)
        Text(right, style = YozoraText.Mono, color = OnVideoDim)
    }
}

/** Shown after a tap on a locked screen. Keeping a finger on it fills the bar and unlocks. */
@Composable
internal fun HoldToUnlock(onUnlock: () -> Unit, modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    val unlock by rememberUpdatedState(onUnlock)
    Column(
        modifier
            .semantics { onClick { unlock(); true } }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        coroutineScope {
                            val filling = launch {
                                progress.animateTo(1f, tween(800, easing = LinearEasing))
                                unlock()
                            }
                            tryAwaitRelease()
                            filling.cancel()
                            progress.snapTo(0f)
                        }
                    },
                )
            }
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(painterResource(R.drawable.ic_unlock), contentDescription = null, tint = OnVideo, modifier = Modifier.size(30.dp))
        Text(stringResource(R.string.player_hold_unlock), style = MaterialTheme.typography.labelLarge, color = OnVideo)
        LinearProgressIndicator(
            progress = { progress.value },
            modifier = Modifier.width(120.dp).height(4.dp),
            color = OnVideo,
            trackColor = OnVideo.copy(alpha = 0.24f),
        )
    }
}

/** "20 seconds" on the half that was double tapped. */
@Composable
internal fun SeekFlash(seconds: Int, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painterResource(if (seconds > 0) R.drawable.ic_forward10 else R.drawable.ic_replay10),
                contentDescription = null,
                tint = OnVideo,
                modifier = Modifier.size(36.dp),
            )
            Text(stringResource(R.string.player_seconds, kotlin.math.abs(seconds)), style = YozoraText.Mono, color = OnVideo)
        }
    }
}
