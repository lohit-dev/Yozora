package com.king_grey.yozora.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** One place for durations and easings so every screen moves the same way. */
object Motion {
    const val Short = 150   // taps, toggles, chips
    const val Medium = 300  // theme change, sheet content
    const val Long = 500    // screen enter, hero fades

    /**
     * Screens: what arrives takes longer than what leaves, so the old screen gets out of the way fast
     * (Doherty) and the new one has time to settle. A tab switch is a fade through: the old tab is gone in
     * [FadeOut], then the new one fades in over [FadeIn] while growing from [FadeScale].
     */
    const val FadeOut = 90
    const val FadeIn = 210
    const val FadeScale = 0.94f
    const val ScreenEnter = 400
    const val ScreenExit = 200

    /** One enter takes this long; the stagger between neighbours is [Stagger], and never more than [StaggerSteps] of them. */
    const val Enter = 360
    const val Stagger = 40
    const val StaggerSteps = 5

    /** Delay for the [index]th of a group that rises in one after another. Capped, so row 40 of a list does not wait 1.6 s. */
    fun stagger(index: Int): Int = index.coerceIn(0, StaggerSteps) * Stagger

    /**
     * Springs for anything the finger drives. A spring keeps its velocity when the target changes, so a tap
     * that lands mid-animation reverses smoothly instead of restarting (interruptible), and the bounce on release is the follow-through.
     */
    val PressDown: SpringSpec<Float> = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
    val PressRelease: SpringSpec<Float> = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow)

    /** The selected tab's icon: a little bounce on arrival. */
    val TabSelect: SpringSpec<Float> = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow)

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
