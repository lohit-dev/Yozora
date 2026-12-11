package com.king_grey.yozora.ui.schedule.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.AiringEpisode
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.SurfaceIconButton
import com.king_grey.yozora.ui.components.rememberPressScale
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText
import com.king_grey.yozora.utils.formatCountdown
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val TimeFormat = DateTimeFormatter.ofPattern("HH:mm")

/**
 * Time, thumbnail, title with episode and countdown, and the reminder bell.
 * [now] and [nextUp] are read only inside [Countdown], so the clock ticking each second
 * recomposes that one line and not the list.
 */
@Composable
fun EpisodeRow(
    episode: AiringEpisode,
    zone: ZoneId,
    now: State<Instant>,
    nextUp: State<Long?>,
    reminded: Boolean,
    onToggleReminder: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    val press = rememberPressScale(pressedScale = 0.985f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(press.modifier)
            .clickable(interactionSource = press.interactionSource, indication = null, role = Role.Button, onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = TimeFormat.format(episode.airsAt.atZone(zone)),
            style = YozoraText.Mono.copy(fontSize = 15.sp, lineHeight = 21.75.sp, fontWeight = FontWeight.Medium),
            color = c.text,
            modifier = Modifier.width(46.dp).padding(top = 2.dp),
        )
        Poster(cover = episode.cover, radius = 12.dp, modifier = Modifier.size(width = 62.dp, height = 90.dp))
        Column(Modifier.weight(1f).padding(top = 2.dp)) {
            Text(
                text = episode.title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, lineHeight = 19.5.sp),
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.schedule_episode, episode.episode),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 17.5.sp),
                color = c.text2,
            )
            Countdown(episode, now, nextUp, Modifier.padding(top = 8.dp))
        }
        SurfaceIconButton(
            icon = if (reminded) R.drawable.ic_check else R.drawable.ic_bell,
            contentDescription = stringResource(if (reminded) R.string.schedule_reminder_on else R.string.schedule_remind_me),
            onClick = onToggleReminder,
            size = 40.dp,
        )
    }
}

/** "Aired", or the time left. The next episode to air is green, later ones quiet. */
@Composable
private fun Countdown(episode: AiringEpisode, now: State<Instant>, nextUp: State<Long?>, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    val remaining = Duration.between(now.value, episode.airsAt)
    val aired = remaining.isNegative || remaining.isZero
    Text(
        text = if (aired) stringResource(R.string.schedule_aired) else stringResource(R.string.schedule_in, formatCountdown(remaining)),
        // Not mono in the design: Geist with tabular figures, so the digits do not jitter as they tick.
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 17.5.sp, fontFeatureSettings = "tnum"),
        color = when {
            aired -> c.text
            nextUp.value == episode.id -> c.ok
            else -> c.text2
        },
        modifier = modifier,
    )
}
