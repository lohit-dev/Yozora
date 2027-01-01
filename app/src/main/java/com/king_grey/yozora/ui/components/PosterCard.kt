package com.king_grey.yozora.ui.components

import androidx.compose.foundation.combinedClickable
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Corners
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText

/**
 * A poster image on its surface colour. The image fades in once decoded and is shown instantly
 * when it is already cached, so scrolling back never flashes empty tiles.
 */
@Composable
fun Poster(
    @DrawableRes cover: Int,
    radius: Dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val bitmap = rememberPosterBitmap(cover).value
    val alpha = animateFloatAsState(
        targetValue = if (bitmap != null) 1f else 0f,
        animationSpec = tween(Motion.Medium, easing = Motion.Standard),
        label = "posterFade",
    )
    Box(
        modifier
            .clip(RoundedCornerShape(radius))
            .background(Yozora.colors.surface2),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha.value },
            )
        }
        content()
    }
}

/**
 * A poster loaded from [url] with Coil, on its surface colour while it loads or if it fails.
 * Same frame as the bundled-drawable overload above.
 */
@Composable
fun Poster(
    url: String,
    radius: Dp,
    modifier: Modifier = Modifier,
    imageModifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val context = LocalContext.current
    val request = remember(url) {
        ImageRequest.Builder(context).data(url.ifEmpty { null }).crossfade(Motion.Medium).build()
    }
    Box(
        modifier
            .clip(RoundedCornerShape(radius))
            .background(Yozora.colors.surface2),
    ) {
        AsyncImage(
            model = request,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().then(imageModifier),
        )
        content()
    }
}

/**
 * Small dark tag on a poster: "E7 / 170". Always light text, whatever the theme.
 * Its 6 dp corner is the poster's 14 dp corner minus the 8 dp it is inset, so the two corners are concentric.
 */
@Composable
fun PosterBadge(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .height(22.dp)
            .clip(RoundedCornerShape(Corners.Compact))
            .background(Color(0x9E0B0B0A))
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = YozoraText.Mono.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
            color = Color(0xFFF4F4F1),
        )
    }
}

private val PosterRadius = Corners.Poster

/**
 * Poster with an optional [badge] bottom left, then a title line and a quieter [meta] line.
 * The standard grid cell for Library, Search and the seasonal lists.
 */
@Composable
fun PosterCard(
    cover: String,
    title: String,
    meta: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
    aspectRatio: Float = 2f / 3f,
    /** Applied to the picture only, not its frame: for [parallaxX]. */
    imageModifier: Modifier = Modifier,
    /** The show this card opens, when it is one the details screen can take the picture over from. */
    sharedId: Long? = null,
    /** Right end of the meta line, for things like a rank change. */
    metaEnd: (@Composable () -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    /** Grids give titles two rows, always both, so long names are not cut off and rows stay level. */
    titleLines: Int = 1,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    val c = Yozora.colors
    val press = rememberPressScale()
    val transition = LocalPosterTransition.current
    val token = remember { Any() }
    val shared = if (sharedId != null) Modifier.sharedPoster(sharedId, token, PosterRadius) else Modifier
    Column(
        modifier
            .then(press.modifier)
            .combinedClickable(
                interactionSource = press.interactionSource,
                indication = null,
                role = Role.Button,
                onLongClick = onLongClick,
                onClick = {
                    if (sharedId != null) transition.tap(sharedId, token)
                    onClick()
                },
            ),
    ) {
        Poster(url = cover, radius = PosterRadius, modifier = Modifier.fillMaxWidth().aspectRatio(aspectRatio).then(shared), imageModifier = imageModifier) {
            overlay()
            if (badge != null) {
                PosterBadge(badge, Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = 8.dp))
            }
        }
        Column(Modifier.padding(top = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = c.text, minLines = titleLines, maxLines = titleLines, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(meta, style = MaterialTheme.typography.bodySmall, color = c.text2, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                metaEnd?.invoke()
            }
        }
    }
}
