package com.king_grey.yozora.ui.home.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.ContinueEntry
import com.king_grey.yozora.ui.components.PillButton
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.SurfaceIconButton
import com.king_grey.yozora.ui.components.fadeBottom
import com.king_grey.yozora.ui.components.rememberPosterBitmap
import com.king_grey.yozora.ui.theme.Yozora

/** Light text for anything sitting on the artwork: it is dark under the scrim in every theme. */
internal val OnArt = Color(0xFFF4F4F1)
internal val OnArtQuiet = Color(0xFFC9C9C4)

/**
 * The top of Home: the show you were watching, edge to edge behind the status bar, fading into the page.
 * Height follows the screen (570 dp on the design's 844 dp phone) so short phones do not lose the shelves below it.
 */
@Composable
fun HomeHero(
    entry: ContinueEntry,
    avatar: Int,
    onResume: () -> Unit,
    onDetails: () -> Unit,
    onProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    val height = (LocalConfiguration.current.screenHeightDp * 0.675f).coerceIn(440f, 640f).dp
    val art = rememberPosterBitmap(entry.cover).value

    Box(modifier.fillMaxWidth().height(height).background(c.bg)) {
        if (art != null) {
            Image(
                bitmap = art,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize().fadeBottom(),
            )
        }
        // Keeps the status bar and the header legible over bright artwork.
        Box(
            Modifier.fillMaxWidth().height(120.dp).background(
                Brush.verticalGradient(listOf(Color(0x730B0B0A), Color(0x000B0B0A))),
            ),
        )
        // Page colour rising from the bottom: the same stops as the design's .hero .shade, measured from the top.
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0.08f to c.bg.copy(alpha = 0f),
                    0.32f to c.bg.copy(alpha = 0.26f),
                    0.54f to c.bg.copy(alpha = 0.62f),
                    0.74f to c.bg.copy(alpha = 0.9f),
                    0.95f to c.bg,
                    1f to c.bg,
                ),
            ),
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.home_for_you), style = MaterialTheme.typography.headlineMedium, color = OnArt)
            Poster(
                cover = avatar,
                radius = 20.dp,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClickLabel = stringResource(R.string.home_profile), onClick = onProfile),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 45.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(c.ok))
                Text(
                    text = if (entry.season != null) {
                        stringResource(R.string.home_continue_label, entry.season, entry.episode)
                    } else {
                        stringResource(R.string.home_continue_label_open, entry.episode)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = c.text2,
                )
            }
            Text(
                text = entry.title,
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 38.sp, lineHeight = 41.sp),
                color = OnArt,
                maxLines = 2,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                text = if (entry.genres.isEmpty()) {
                    stringResource(R.string.home_hero_meta_only, entry.minutesLeft)
                } else {
                    stringResource(R.string.home_hero_meta, entry.genres.joinToString(" · "), entry.minutesLeft)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = c.text2,
                modifier = Modifier.padding(top = 6.dp),
            )
            Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                PillButton(
                    label = stringResource(R.string.home_resume),
                    onClick = onResume,
                    filled = true,
                    leadingIcon = R.drawable.ic_play,
                    height = 48.dp,
                    modifier = Modifier.weight(1f),
                )
                SurfaceIconButton(
                    icon = R.drawable.ic_more,
                    contentDescription = stringResource(R.string.home_details),
                    onClick = onDetails,
                    size = 48.dp,
                    iconSize = 22.dp,
                )
            }
        }
    }
}
