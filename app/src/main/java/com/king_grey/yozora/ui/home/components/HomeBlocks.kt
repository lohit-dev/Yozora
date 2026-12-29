package com.king_grey.yozora.ui.home.components

import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.AiringEpisode
import com.king_grey.yozora.data.models.GenreTile
import com.king_grey.yozora.data.models.SeasonSpotlight
import com.king_grey.yozora.ui.home.label
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.fadeBottom
import com.king_grey.yozora.ui.components.pressable
import com.king_grey.yozora.ui.components.rememberPressScale
import com.king_grey.yozora.ui.components.rememberPosterBitmap
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Corners
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ClockFormat = DateTimeFormatter.ofPattern("HH:mm")

/** Rows in each page of the Airing today shelf. */
private const val RowsPerPage = 3

/** Share of the width one page takes, so the start of the next page peeks in and says "swipe". */
private const val PageWidth = 0.88f

/**
 * Today's episodes as native list items, three to a page, with the pages scrolling sideways and snapping.
 * A check once aired, a bell while still to come.
 */
@Composable
fun AiringTodayRows(
    episodes: List<AiringEpisode>,
    now: Instant,
    zone: ZoneId,
    reminders: Set<Long>,
    onToggleReminder: (AiringEpisode) -> Unit,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pages = remember(episodes) { episodes.chunked(RowsPerPage) }
    // Von Restorff: the one episode about to air is the only green row in the list.
    val nextUpId = remember(episodes, now) { episodes.firstOrNull { it.airsAt.isAfter(now) }?.id }
    val listState = rememberLazyListState()
    // ListItem insets its content by 16 dp, so this is what is left to reach the page margin.
    LazyRow(
        modifier = modifier,
        state = listState,
        contentPadding = PaddingValues(horizontal = Space.Page - 16.dp),
        flingBehavior = rememberSnapFlingBehavior(listState),
    ) {
        items(pages, key = { it.first().id }, contentType = { "airingPage" }) { page ->
            Column(Modifier.fillParentMaxWidth(if (pages.size > 1) PageWidth else 1f)) {
                page.forEach { episode ->
                    AiringRow(episode, now, zone, episode.id == nextUpId, episode.id in reminders, { onToggleReminder(episode) }, onOpen)
                }
            }
        }
    }
}

@Composable
private fun AiringRow(
    episode: AiringEpisode,
    now: Instant,
    zone: ZoneId,
    nextUp: Boolean,
    reminded: Boolean,
    onBell: () -> Unit,
    onOpen: (Long) -> Unit,
) {
    val c = Yozora.colors
    val aired = !episode.airsAt.isAfter(now)
    ListItem(
        modifier = Modifier
            // Poster corner 12 plus the 8 dp ListItem padding around it keeps the shape concentric.
            // A whole row is a big target, so it presses in like a card and has no ripple.
            .clip(RoundedCornerShape(Corners.Card))
            .pressable({ onOpen(episode.titleId) }),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = {
            Poster(url = episode.cover, radius = Corners.Poster, modifier = Modifier.size(width = 64.dp, height = 92.dp))
        },
        supportingContent = {
            Text(
                text = if (aired) {
                    stringResource(R.string.home_airing_aired, episode.episode, ClockFormat.format(episode.airsAt.atZone(zone)))
                } else {
                    stringResource(R.string.home_airing_in, episode.episode, untilLabel(Duration.between(now, episode.airsAt)))
                },
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = if (nextUp) c.ok else c.text2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            val tint = if (nextUp) c.ok else c.text2
            if (aired) {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                }
            } else {
                // Filled once a reminder is set, so it reads as on.
                IconButton(
                    onClick = onBell,
                    modifier = Modifier.size(48.dp),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (reminded) c.btn else Color.Transparent,
                        contentColor = if (reminded) c.onBtn else tint,
                    ),
                ) {
                    Icon(
                        painterResource(R.drawable.ic_bell),
                        stringResource(if (reminded) R.string.airing_reminder_off else R.string.airing_reminder_on),
                        Modifier.size(22.dp),
                    )
                }
            }
        },
    ) {
        Text(
            text = episode.title,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, lineHeight = 21.sp),
            color = c.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** "02:45": hours and minutes, which is all a once-a-minute clock can promise. */
private fun untilLabel(remaining: Duration): String {
    val minutes = remaining.toMinutes().coerceAtLeast(0)
    return String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60)
}

/** The "new season" banner: a native card with artwork darkened from the left and a Material button on it. */
@Composable
fun SeasonBanner(
    season: SeasonSpotlight,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    val press = rememberPressScale()
    Card(
        onClick = onClick,
        modifier = modifier
            .padding(horizontal = Space.Page)
            .fillMaxWidth()
            .height(170.dp)
            .then(press.modifier),
        shape = RoundedCornerShape(Corners.Card),
        colors = CardDefaults.cardColors(containerColor = c.surface),
        interactionSource = press.interactionSource,
    ) {
        Box(Modifier.fillMaxSize()) {
            Poster(url = season.cover, radius = 20.dp, modifier = Modifier.fillMaxSize())
            Box(
                Modifier.fillMaxSize().background(
                    Brush.horizontalGradient(0f to Color(0xEB0B0B0A), 0.25f to Color(0xEB0B0B0A), 1f to Color(0x330B0B0A)),
                ),
            )
            Column(Modifier.padding(start = 20.dp, top = 22.dp, end = 130.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(c.ok))
                    Text(stringResource(R.string.home_new_season), style = MaterialTheme.typography.bodySmall, color = OnArtQuiet)
                }
                Text(stringResource(R.string.home_season_name, stringResource(season.season.label()), season.year), style = MaterialTheme.typography.headlineMedium, color = OnArt, modifier = Modifier.padding(top = 8.dp))
                Text(
                    text = stringResource(R.string.home_series_airing, season.seriesCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnArtQuiet,
                    modifier = Modifier.padding(top = 4.dp),
                )
                // Always light on dark, whatever the theme: it sits on the artwork, not on the page.
                Button(
                    onClick = onClick,
                    modifier = Modifier.padding(top = 14.dp).height(36.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = OnArt, contentColor = Color(0xFF0B0B0A)),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                ) {
                    Text(stringResource(R.string.home_browse_season), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

/** Two columns of wide, darkened genre tiles. */
@Composable
fun GenreGrid(
    genres: List<GenreTile>,
    onOpen: (GenreTile) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().padding(horizontal = Space.Page), verticalArrangement = Arrangement.spacedBy(Space.Gap)) {
        genres.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(Space.Gap)) {
                pair.forEach { genre ->
                    val press = rememberPressScale()
                    Card(
                        onClick = { onOpen(genre) },
                        modifier = Modifier.weight(1f).aspectRatio(2f).then(press.modifier),
                        shape = RoundedCornerShape(Corners.Poster),
                        colors = CardDefaults.cardColors(containerColor = Yozora.colors.surface),
                        interactionSource = press.interactionSource,
                    ) {
                        Poster(url = genre.cover, radius = 14.dp, modifier = Modifier.fillMaxSize()) {
                            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))
                            Text(
                                text = genre.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                                color = OnArt,
                                modifier = Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 12.dp),
                            )
                        }
                    }
                }
                // An odd last genre keeps its tile size instead of stretching across.
                if (pair.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}

/** End of Home: artwork fading out behind a calm "all caught up" note. */
@Composable
fun CaughtUpFooter(
    cover: Int,
    onBrowse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    val art = rememberPosterBitmap(cover).value
    Box(modifier.fillMaxWidth().height(156.dp)) {
        if (art != null) {
            Image(
                bitmap = art,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.7f,
                modifier = Modifier.fillMaxSize().fadeBottom(),
            )
        }
        Column(Modifier.align(Alignment.CenterStart).padding(start = Space.Page).width(230.dp)) {
            Text(stringResource(R.string.home_caught_up_title), style = YozoraText.Serif, color = c.text)
            Text(
                text = stringResource(R.string.home_caught_up_body),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                color = c.text2,
                modifier = Modifier.padding(top = 8.dp).width(206.dp),
            )
            Button(
                onClick = onBrowse,
                modifier = Modifier.padding(top = 14.dp).height(34.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = c.btn, contentColor = c.onBtn),
                contentPadding = PaddingValues(horizontal = 18.dp),
            ) {
                Text(stringResource(R.string.home_browse_this_season), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
