package com.king_grey.yozora.ui.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraTheme

// The animation canvas as a share of the screen's shorter side. The character fills about
// 60% of the canvas, so this keeps the logo the same visual size on every screen and display scale.
private const val CanvasFraction = 0.8f
private val MaxCanvasSize = 420.dp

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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Yozora.colors.bg),
        contentAlignment = Alignment.Center,
    ) {
        LottieAnimation(
            composition = composition.value,
            progress = { progress },
            modifier = Modifier.size((minOf(maxWidth, maxHeight) * CanvasFraction).coerceAtMost(MaxCanvasSize)),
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
