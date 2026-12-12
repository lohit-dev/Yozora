package com.king_grey.yozora.ui.home.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.fadeBottom
import com.king_grey.yozora.ui.components.pressable
import com.king_grey.yozora.ui.components.rememberPosterBitmap
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ClockFormat = DateTimeFormatter.ofPattern("HH:mm")

/** The first episodes of today: a check once aired, a bell while still to come. */
@Composable
fun AiringTodayRows(
    episodes: List<AiringEpisode>,
    now: Instant,
    zone: ZoneId,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        episodes.forEach { episode ->
            val aired = !episode.airsAt.isAfter(now)
            Surface(
                onClick = { onOpen(episode.id) },
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Poster(cover = episode.cover, radius = 12.dp, modifier = Modifier.size(width = 56.dp, height = 80.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = episode.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, lineHeight = 19.5.sp),
                            color = c.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (aired) {
                                stringResource(R.string.home_airing_aired, episode.episode, ClockFormat.format(episode.airsAt.atZone(zone)))
                            } else {
                                stringResource(R.string.home_airing_in, episode.episode, untilLabel(Duration.between(now, episode.airsAt)))
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 17.5.sp),
                            color = c.text2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        painterResource(if (aired) R.drawable.ic_check else R.drawable.ic_bell),
                        contentDescription = null,
                        tint = c.text2,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/** "02:45": hours and minutes, which is all a once-a-minute clock can promise. */
private fun untilLabel(remaining: Duration): String {
    val minutes = remaining.toMinutes().coerceAtLeast(0)
    return String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60)
}

/** The "new season" banner: artwork darkened from the left, with the season name and a button look. */
@Composable
fun SeasonBanner(
    season: SeasonSpotlight,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    Box(
        modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .height(170.dp)
            .pressable(onClick)
            .clip(RoundedCornerShape(20.dp)),
    ) {
        Poster(cover = season.cover, radius = 20.dp, modifier = Modifier.fillMaxSize())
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
            Text(season.name, style = MaterialTheme.typography.headlineMedium, color = OnArt, modifier = Modifier.padding(top = 8.dp))
            Text(
                text = stringResource(R.string.home_series_airing, season.seriesCount),
                style = MaterialTheme.typography.bodyMedium,
                color = OnArtQuiet,
                modifier = Modifier.padding(top = 4.dp),
            )
            // Always light on dark, whatever the theme: it sits on the artwork, not on the page.
            Box(
                Modifier
                    .padding(top = 14.dp)
                    .height(36.dp)
                    .clip(CircleShape)
                    .background(OnArt)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.home_browse_season), style = MaterialTheme.typography.labelMedium, color = Color(0xFF0B0B0A))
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
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        genres.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { genre ->
                    Poster(
                        cover = genre.cover,
                        radius = 14.dp,
                        modifier = Modifier.weight(1f).aspectRatio(2f).pressable({ onOpen(genre) }),
                    ) {
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))
                        Text(
                            text = genre.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                            color = OnArt,
                            modifier = Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 12.dp),
                        )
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
        Column(Modifier.align(Alignment.CenterStart).padding(start = 20.dp).width(230.dp)) {
            Text(stringResource(R.string.home_caught_up_title), style = YozoraText.Serif, color = c.text)
            Text(
                text = stringResource(R.string.home_caught_up_body),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                color = c.text2,
                modifier = Modifier.padding(top = 8.dp).width(206.dp),
            )
            Box(
                Modifier
                    .padding(top = 14.dp)
                    .height(34.dp)
                    .clip(CircleShape)
                    .background(c.btn)
                    .pressable(onBrowse)
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.home_browse_this_season), style = MaterialTheme.typography.labelMedium, color = c.onBtn)
            }
        }
    }
}
