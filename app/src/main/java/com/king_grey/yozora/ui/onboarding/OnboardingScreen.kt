package com.king_grey.yozora.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.Enter
import com.king_grey.yozora.ui.components.PillButton
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.onboarding.components.PosterWall
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraTheme

/** How far the poster wall melts into the page next to the copy. */
private val WallFade = 240.dp

/** Copy is never wider than this, so lines stay readable on tablets. */
private val CopyMaxWidth = 460.dp

/**
 * First screen. A slowly moving poster wall, one line of copy, two buttons.
 * Both buttons lead to Home; "Continue with AniList" will start the sign-in later.
 *
 * The copy keeps its natural height and the wall takes whatever is left, so the layout fits any
 * phone height. Landscape and tablets put the wall beside the copy instead of above it.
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
    BoxWithConstraints(modifier.fillMaxSize().background(c.bg)) {
        val boxMaxWidth = maxWidth
        val boxMaxHeight = maxHeight
        val sideBySide = boxMaxWidth > boxMaxHeight
        if (sideBySide) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Wall(fadeToEnd = true, modifier = Modifier.weight(1f).fillMaxHeight())
                Copy(
                    onContinueWithAniList = onContinueWithAniList,
                    onSkip = onSkip,
                    maxHeight = boxMaxHeight,
                    modifier = Modifier.width((boxMaxWidth * 0.46f).coerceIn(340.dp, 520.dp)),
                )
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                Wall(fadeToEnd = false, modifier = Modifier.weight(1f).fillMaxWidth())
                Copy(
                    onContinueWithAniList = onContinueWithAniList,
                    onSkip = onSkip,
                    maxHeight = boxMaxHeight,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** The drifting posters with a dark top (for the status bar) and a fade into the page where the copy starts. */
@Composable
private fun Wall(fadeToEnd: Boolean, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(modifier) {
        PosterWall(Modifier.fillMaxSize())

        // Keeps the clock and battery icons readable over bright posters.
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(statusBar + 40.dp)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent))),
        )

        if (fadeToEnd) {
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(WallFade / 2)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, c.bg))),
            )
        } else {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    // On a short screen this is capped at the wall's own height.
                    .height(WallFade)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, c.bg))),
            )
        }
    }
}

/** Headline, body and the two buttons. Scrolls instead of clipping if the screen or font is very small. */
@Composable
private fun Copy(
    onContinueWithAniList: () -> Unit,
    onSkip: () -> Unit,
    maxHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    Column(
        modifier = modifier
            .background(c.bg)
            .heightIn(max = maxHeight * 0.8f)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.contentWidth(CopyMaxWidth)) {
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

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0A, widthDp = 390, heightDp = 844)
@Composable
private fun OnboardingPhonePreview() {
    YozoraTheme {
        OnboardingScreen(onContinueWithAniList = {}, onSkip = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0A, widthDp = 360, heightDp = 640)
@Composable
private fun OnboardingSmallPhonePreview() {
    YozoraTheme {
        OnboardingScreen(onContinueWithAniList = {}, onSkip = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0A, widthDp = 844, heightDp = 390)
@Composable
private fun OnboardingLandscapePreview() {
    YozoraTheme {
        OnboardingScreen(onContinueWithAniList = {}, onSkip = {})
    }
}
