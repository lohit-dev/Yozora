package com.king_grey.yozora.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.R
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.king_grey.yozora.data.models.Featured
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.SurfaceIconButton
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Space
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
    entry: Featured,
    avatar: String?,
    onResume: () -> Unit,
    onDetails: () -> Unit,
    onProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    val height = (LocalConfiguration.current.screenHeightDp * 0.675f).coerceIn(440f, 640f).dp
    val context = LocalContext.current
    val art = remember(entry.cover) { ImageRequest.Builder(context).data(entry.cover.ifEmpty { null }).crossfade(Motion.Medium).build() }
    val profileLabel = stringResource(R.string.home_profile)

    Box(modifier.fillMaxWidth().height(height).background(c.bg)) {
        AsyncImage(
            model = art,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            // No extra fade on the picture: the page-colour shade below already fades it, and both together ate most of it.
            modifier = Modifier.fillMaxSize(),
        )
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
                .padding(start = Space.Page, end = Space.Page, top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.home_for_you), style = MaterialTheme.typography.headlineMedium, color = OnArt)
            // A native surface button around the picture, so it gets the app's standard press feedback.
            Surface(
                onClick = onProfile,
                modifier = Modifier.size(40.dp).semantics { contentDescription = profileLabel },
                shape = CircleShape,
                color = c.surface2,
            ) {
                if (avatar != null) {
                    Poster(url = avatar, radius = 20.dp, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(painterResource(R.drawable.ic_profile), contentDescription = null, tint = c.text2, modifier = Modifier.padding(10.dp))
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = Space.Page, end = Space.Page, bottom = 16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(c.ok))
                Text(
                    text = if (entry.nextEpisode != null) {
                        stringResource(R.string.home_continue_label, entry.nextEpisode)
                    } else {
                        stringResource(R.string.home_trending)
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
                // A 38 sp letter carries side bearing that small text does not; 2 dp back puts the ink on the margin.
                modifier = Modifier.padding(top = 8.dp).offset(x = (-2).dp),
            )
            Text(
                text = (entry.genres.take(3) + listOfNotNull(entry.episodeMinutes?.let { stringResource(R.string.home_minutes, it) })).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = c.text2,
                modifier = Modifier.padding(top = 6.dp),
            )
            Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                // Material's Button in the white pill look: 48 dp tall, icon then label.
                Button(
                    onClick = onResume,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = c.btn, contentColor = c.onBtn),
                    // The play icon has air inside its box, so it takes 4 dp less padding than the label side.
                    contentPadding = PaddingValues(start = 18.dp, end = 22.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_play), contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (entry.nextEpisode != null) R.string.home_resume else R.string.home_view), style = MaterialTheme.typography.labelLarge)
                }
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
