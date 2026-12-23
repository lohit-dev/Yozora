package com.king_grey.yozora.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.IntOffset
import com.king_grey.yozora.ui.theme.Motion

/**
 * Screen and bottom bar transitions, so the whole app moves the same way.
 *
 * Onboarding to Home is a dip through the page colour: Onboarding fades out first, then Home
 * (and the bar) fade in and settle upward. The two screens never overlap, so no text ghosts.
 */
internal object NavTransitions {
    /** Set from Settings. Nothing slides or grows while this is on; screens only fade. */
    var reduceMotion = false

    private val PlainEnter: EnterTransition = fadeIn(tween(Motion.FadeIn))
    private val PlainExit: ExitTransition = fadeOut(tween(Motion.FadeOut))

    /** Time Onboarding has to fade out before Home starts appearing. */
    private const val IntroGap = Motion.Short + 30

    /**
     * Switching between tabs is a fade through: the old tab leaves first and the new one fades in while growing
     * a few percent, so the two never overlap and the new screen eases to rest (slow out).
     */
    val TabEnter: EnterTransition
        get() = if (reduceMotion) PlainEnter else fadeIn(tween(Motion.FadeIn, delayMillis = Motion.FadeOut, easing = Motion.Decelerate)) +
            scaleIn(tween(Motion.FadeIn, delayMillis = Motion.FadeOut, easing = Motion.Decelerate), initialScale = Motion.FadeScale)
    val TabExit: ExitTransition = fadeOut(tween(Motion.FadeOut, easing = Motion.Accelerate))

    /** Onboarding leaves quickly and fully before Home arrives. */
    val IntroExit: ExitTransition = fadeOut(tween(Motion.Short + 30, easing = Motion.Accelerate))

    /** Home after Onboarding: fade in while rising a few dp into place. */
    val IntroEnter: EnterTransition =
        fadeIn(tween(Motion.Long, delayMillis = IntroGap, easing = Motion.Decelerate)) +
            slideInVertically(tween<IntOffset>(Motion.Long, delayMillis = IntroGap, easing = Motion.Decelerate)) { it / 40 }

    /** Bottom bar after Onboarding: lands together with Home. */
    val BarEnter: EnterTransition =
        fadeIn(tween(Motion.Long, delayMillis = IntroGap, easing = Motion.Decelerate)) +
            slideInVertically(tween<IntOffset>(Motion.Long, delayMillis = IntroGap, easing = Motion.Decelerate)) { it / 2 }

    /** A screen opened from a tab: slides in from the right edge and slows to rest. No fade, so it reads as a page on top. */
    val DetailEnter: EnterTransition
        get() = if (reduceMotion) PlainEnter else slideInHorizontally(tween<IntOffset>(Motion.ScreenEnter, easing = Motion.Decelerate)) { it }

    /** The page under it moves a quarter of the way the other way, so the new screen reads as on top of it. */
    val BackdropExit: ExitTransition
        get() = if (reduceMotion) PlainExit else slideOutHorizontally(tween<IntOffset>(Motion.ScreenExit, easing = Motion.Accelerate)) { -it / 4 }

    /** Back from that screen: it slides off the right edge the way it came, and nothing else. */
    val DetailPopExit: ExitTransition
        get() = if (reduceMotion) PlainExit else slideOutHorizontally(tween<IntOffset>(Motion.ScreenExit, easing = Motion.Accelerate)) { it }

    /** The page behind, sliding back from where [BackdropExit] sent it as the detail screen leaves. */
    val DetailPopEnter: EnterTransition
        get() = if (reduceMotion) PlainEnter else slideInHorizontally(tween<IntOffset>(Motion.ScreenEnter, easing = Motion.Decelerate)) { -it / 4 }

    /**
     * A show's page opens by fading in while the picture flies over from the card that was tapped (the shared
     * transition), so the page itself does not slide as well: two things travelling would fight for the eye.
     */
    val TitleEnter: EnterTransition = fadeIn(tween(Motion.ScreenEnter, easing = Motion.Decelerate))
    val TitleExit: ExitTransition = fadeOut(tween(Motion.ScreenExit, easing = Motion.Accelerate))

    val BarExit: ExitTransition = fadeOut(tween(Motion.FadeOut, easing = Motion.Accelerate))
}
