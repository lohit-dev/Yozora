package com.king_grey.yozora.ui.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.fadeBottom
import com.king_grey.yozora.ui.icons.YozoraIcons
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraTheme
import kotlinx.coroutines.delay

/**
 * First screen. A slowly moving poster wall, one line of copy, two buttons.
 * Both buttons lead to Home; "Continue with AniList" will start the sign-in later.
 *
 * The posters are bundled stand-ins (res/drawable-nodpi/onboarding_poster_*.webp).
 * Replace them with AniList covers once the data layer exists.
 */
@Composable
fun OnboardingScreen(
    onContinueWithAniList: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    Box(modifier.fillMaxSize().background(c.bg)) {
        PosterWall(Modifier.align(Alignment.TopCenter))

        // Fade the wall into the page so the copy sits on a clean background.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.Black.copy(alpha = 0.35f),
                        0.12f to Color.Transparent,
                        0.30f to Color.Transparent,
                        0.62f to c.bg,
                        1.00f to c.bg,
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 20.dp),
        ) {
            Text(
                text = "Every anime.\nOne calm place.",
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 36.sp, lineHeight = 39.sp),
                color = c.text,
                modifier = Modifier.enter(delayMs = 150),
            )
            Text(
                text = "Browse seasons, keep your list in sync and pick up exactly where you stopped, on any device.",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp, lineHeight = 21.sp),
                color = c.text2,
                modifier = Modifier.padding(top = 12.dp).enter(delayMs = 260),
            )
            OnboardingButton(
                label = "Continue with AniList",
                filled = true,
                onClick = onContinueWithAniList,
                modifier = Modifier.padding(top = 22.dp).enter(delayMs = 370),
            )
            OnboardingButton(
                label = "Skip for now",
                filled = false,
                onClick = onSkip,
                modifier = Modifier.padding(top = 10.dp).enter(delayMs = 450),
            )
            Text(
                text = "Syncs progress, scores and lists. Uses Kitsu if AniList is down.",
                style = MaterialTheme.typography.bodySmall,
                color = c.text2,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp).enter(delayMs = 530),
            )
        }
    }
}

/** Fade and rise into place after [delayMs]. Used to stagger the copy and buttons. */
@Composable
private fun Modifier.enter(delayMs: Int): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        progress.animateTo(1f, tween(Motion.Long, easing = Motion.Decelerate))
    }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 24.dp.toPx()
    }
}

@Composable
private fun OnboardingButton(
    label: String,
    filled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    val container = if (filled) c.btn else c.surface2
    val content = if (filled) c.onBtn else c.text

    // Small press-in so the button feels alive under the finger.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(Motion.Short, easing = Motion.Standard),
        label = "buttonScale",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(container)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (filled) {
            Icon(YozoraIcons.Profile, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(label, style = MaterialTheme.typography.labelLarge, color = content)
    }
}

private val posterRes = listOf(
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
private fun PosterWall(modifier: Modifier = Modifier) {
    val posters = posterRes.map { ImageBitmap.imageResource(it) }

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

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0A, widthDp = 390, heightDp = 844)
@Composable
private fun OnboardingPreview() {
    YozoraTheme {
        OnboardingScreen(onContinueWithAniList = {}, onSkip = {})
    }
}
