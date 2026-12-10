package com.king_grey.yozora.ui.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.fadeBottom
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Yozora

private val PosterRes = listOf(
    R.drawable.onboarding_poster_1,
    R.drawable.onboarding_poster_2,
    R.drawable.onboarding_poster_3,
    R.drawable.onboarding_poster_4,
    R.drawable.onboarding_poster_5,
    R.drawable.onboarding_poster_6,
    R.drawable.onboarding_poster_7,
    R.drawable.onboarding_poster_8,
    R.drawable.onboarding_poster_9,
)

/**
 * Three columns that drift forever, the middle one the other way.
 * Each column starts on a different poster so the wall never looks tiled.
 */
@Composable
fun PosterWall(modifier: Modifier = Modifier) {
    val posters = PosterRes.map { ImageBitmap.imageResource(it) }

    // Whole wall fades in once, then keeps moving.
    val fade = remember { Animatable(0f) }
    LaunchedEffect(Unit) { fade.animateTo(1f, tween(Motion.Long + 300, easing = Motion.Standard)) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(560.dp)
            .padding(horizontal = 20.dp)
            .graphicsLayer { alpha = fade.value },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PosterColumn(posters, shift = 0, speedDpPerSec = 14f, reverse = false, modifier = Modifier.weight(1f))
        PosterColumn(posters, shift = 4, speedDpPerSec = 10f, reverse = true, modifier = Modifier.weight(1f))
        PosterColumn(posters, shift = 7, speedDpPerSec = 17f, reverse = false, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun PosterColumn(
    posters: List<ImageBitmap>,
    shift: Int,
    speedDpPerSec: Float,
    reverse: Boolean,
    modifier: Modifier = Modifier,
) {
    val state = rememberLazyListState()
    val pxPerNanos = with(LocalDensity.current) { speedDpPerSec.dp.toPx() } / 1_000_000_000f

    // Scroll a little every frame, using the real frame time so the speed is steady on any refresh rate.
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            state.scrollBy((now - last) * pxPerNanos)
            last = now
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxHeight(),
        state = state,
        userScrollEnabled = false,
        reverseLayout = reverse,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(count = Int.MAX_VALUE) { index ->
            // Rounded tile on the surface colour; the image fades into it toward the bottom, like the design.
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Yozora.colors.surface2),
            ) {
                Image(
                    bitmap = posters[Math.floorMod(index + shift, posters.size)],
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().fadeBottom(),
                )
            }
        }
    }
}
