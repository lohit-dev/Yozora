package com.king_grey.yozora.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** One place for durations and easings so every screen moves the same way. */
object Motion {
    const val Short = 150   // taps, toggles, chips
    const val Medium = 300  // theme change, sheet content
    const val Long = 500    // screen enter, hero fades

    val Standard = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val Decelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)  // things arriving
    val Accelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)  // things leaving
}

@Composable
private fun fade(target: Color): Color =
    animateColorAsState(
        targetValue = target,
        animationSpec = tween(Motion.Medium, easing = Motion.Standard),
        label = "themeColor",
    ).value

/** Cross-fades every role, so switching theme fades instead of snapping. */
@Composable
fun YozoraColors.animated() = YozoraColors(
    bg = fade(bg), surface = fade(surface), surface2 = fade(surface2),
    text = fade(text), text2 = fade(text2), line = fade(line),
    btn = fade(btn), onBtn = fade(onBtn),
    ok = fade(ok), warn = fade(warn), err = fade(err),
)
