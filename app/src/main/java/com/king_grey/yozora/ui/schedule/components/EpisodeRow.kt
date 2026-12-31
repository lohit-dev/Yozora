package com.king_grey.yozora.ui.schedule.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.AiringEpisode
import com.king_grey.yozora.ui.components.IconMoves
import com.king_grey.yozora.ui.components.MotionIcon
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.pressable
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Corners
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText
import com.king_grey.yozora.utils.formatCountdown
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember

private val TimeFormat = DateTimeFormatter.ofPattern("HH:mm")

/**
 * Thumbnail, title, episode, air time with countdown, and the reminder bell.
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
    reminderPending: Boolean = false,
    onToggleReminder: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    val haptics = LocalHapticFeedback.current
    // Only what has not aired yet can be reminded about. Derived, so the row does not redraw every second.
    val upcoming by remember(episode.airsAt) { derivedStateOf { now.value.isBefore(episode.airsAt) } }
    Box(
        modifier = modifier
            .fillMaxWidth()
            // The poster's 12 dp corner plus the 10 dp around it, so the shape stays concentric with the poster.
            // A whole row is a big target: it presses in like a card and has no ripple.
            .clip(RoundedCornerShape(Corners.Card)),
    ) {
        Row(
            // Only the row is the tap target of the episode; the bell beside it is not inside it.
            modifier = Modifier.fillMaxWidth().pressable(onClick).padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Poster(url = episode.cover, radius = 14.dp, modifier = Modifier.size(width = 74.dp, height = 108.dp))
            Column(Modifier.weight(1f).padding(top = 2.dp)) {
                Text(
                    text = episode.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, lineHeight = 22.sp),
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.schedule_episode, episode.episode),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp, lineHeight = 20.sp),
                    color = c.text2,
                )
                Row(
                    modifier = Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // The air time leads the line, then how long until it: "09:30 · in 03:54:06".
                    Text(
                        text = TimeFormat.format(episode.airsAt.atZone(zone)),
                        style = YozoraText.Mono.copy(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
                        color = c.text,
                    )
                    Text("·", style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp, lineHeight = 20.sp), color = c.text2)
                    Countdown(episode, now, nextUp)
                }
            }
            // Room for the bell, which sits over the row rather than in it (see below).
            Spacer(Modifier.width(48.dp))
        }
        // A sibling of the row, drawn after it, so the row's own tap can never take the bell's touch. Material 3 toggle button: the bell turns into a check with a small pop when the reminder is set.
        IconMoves { tap ->
            FilledIconToggleButton(
                checked = reminded,
                enabled = !reminderPending && (upcoming || reminded),
                onCheckedChange = { on ->
                    haptics.performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                    onToggleReminder()
                },
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 10.dp).size(48.dp).then(tap),
                colors = IconButtonDefaults.filledIconToggleButtonColors(
                    containerColor = c.surface2,
                    contentColor = c.text,
                    checkedContainerColor = c.btn,
                    checkedContentColor = c.onBtn,
                    disabledContainerColor = c.surface2.copy(alpha = 0.5f),
                    disabledContentColor = c.text2.copy(alpha = 0.5f),
                ),
            ) {
                AnimatedContent(
                    targetState = reminded,
                    transitionSpec = {
                        (fadeIn(tween(Motion.Short)) + scaleIn(tween(Motion.Medium, easing = Motion.Decelerate), initialScale = 0.6f)) togetherWith
                            fadeOut(tween(Motion.Short))
                    },
                    label = "bell",
                ) { on ->
                    MotionIcon(if (on) R.drawable.ic_check else R.drawable.ic_bell, stringResource(if (on) R.string.schedule_reminder_on else R.string.schedule_remind_me), size = 22.dp)
                }
            }
        }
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
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp, lineHeight = 20.sp, fontFeatureSettings = "tnum"),
        color = when {
            aired -> c.text
            nextUp.value == episode.id -> c.ok
            else -> c.text2
        },
        modifier = modifier,
    )
}
