package com.king_grey.yozora.ui.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.PillButton
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraTheme
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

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
            Enter(delayMs = 150) {
                Text(
                    text = stringResource(R.string.onboarding_headline),
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 36.sp, lineHeight = 39.sp),
                    color = c.text,
                )
            }
            Enter(delayMs = 260, modifier = Modifier.padding(top = 12.dp)) {
                Text(
                    text = stringResource(R.string.onboarding_body),
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp, lineHeight = 21.sp),
                    color = c.text2,
                )
            }
            Enter(delayMs = 370, modifier = Modifier.padding(top = 22.dp)) {
                PillButton(
                    label = stringResource(R.string.onboarding_continue),
                    onClick = onContinueWithAniList,
                    filled = true,
                    leadingIcon = R.drawable.ic_profile,
                )
            }
            Enter(delayMs = 450, modifier = Modifier.padding(top = 10.dp)) {
                PillButton(
                    label = stringResource(R.string.onboarding_skip),
                    onClick = onSkip,
                )
            }
            Enter(delayMs = 530, modifier = Modifier.padding(top = 14.dp)) {
                Text(
                    text = stringResource(R.string.onboarding_footnote),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.text2,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Fades and rises [content] into place after [delayMs]. Used to stagger the copy and buttons. */
@Composable
private fun Enter(
    delayMs: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs.milliseconds)
        progress.animateTo(1f, tween(Motion.Long, easing = Motion.Decelerate))
    }
    // Reading progress inside graphicsLayer skips recomposition while it animates.
    Box(
        modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 24.dp.toPx()
        },
    ) {
        content()
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0A, widthDp = 390, heightDp = 844)
@Composable
private fun OnboardingPreview() {
    YozoraTheme {
        OnboardingScreen(onContinueWithAniList = {}, onSkip = {})
    }
}
