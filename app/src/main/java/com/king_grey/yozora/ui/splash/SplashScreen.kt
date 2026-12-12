package com.king_grey.yozora.ui.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraTheme

private val LogoSize = 180.dp

// The drawing's ink is centred 2.6 units (of 512) left of the animation's own centre, which is about 3 dp at this size,
// and a mark centred exactly always looks low. So it is nudged right to centre the ink, and up by 4% of its height.
private val LogoNudge = DpOffset(x = 3.dp, y = -(LogoSize * 0.04f))

/** Plays the logo animation once, then calls [onSplashFinished]. */
@Composable
fun SplashScreen(
    onSplashFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val composition = rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.yozora_logo_build))
    val progress by animateLottieCompositionAsState(composition.value, iterations = 1)
    val currentOnSplashFinished by rememberUpdatedState(onSplashFinished)

    // Leave on the last frame, or straight away if the animation can't be loaded.
    LaunchedEffect(composition.isFailure, composition.isSuccess && progress == 1f) {
        if (composition.isFailure || (composition.isSuccess && progress == 1f)) {
            currentOnSplashFinished()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Yozora.colors.bg),
        contentAlignment = Alignment.Center,
    ) {
        LottieAnimation(
            composition = composition.value,
            progress = { progress },
            modifier = Modifier.size(LogoSize).offset(LogoNudge.x, LogoNudge.y),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0A)
@Composable
private fun SplashScreenPreview() {
    YozoraTheme {
        SplashScreen(onSplashFinished = {})
    }
}
