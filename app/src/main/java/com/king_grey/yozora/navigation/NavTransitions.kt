package com.king_grey.yozora.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntOffset
import com.king_grey.yozora.ui.theme.Motion

/**
 * Screen and bottom bar transitions, so the whole app moves the same way.
 *
 * Onboarding to Home is a dip through the page colour: Onboarding fades out first, then Home
 * (and the bar) fade in and settle upward. The two screens never overlap, so no text ghosts.
 */
internal object NavTransitions {
    /** Time Onboarding has to fade out before Home starts appearing. */
    private const val IntroGap = Motion.Short + 30

    /**
     * Switching between tabs is a fade through: the old tab leaves first and the new one fades in, so the two never
     * overlap. Nothing scales or slides: a tab is a place you are already in, not a screen that arrives.
     */
    val TabEnter: EnterTransition = fadeIn(tween(Motion.FadeIn, delayMillis = Motion.FadeOut, easing = Motion.Decelerate))
    val TabExit: ExitTransition = fadeOut(tween(Motion.FadeOut, easing = Motion.Accelerate))

    /**
     * Back from a tab, and the shape of the predictive back gesture on it: the tab slides a little toward the
     * edge the finger comes from while it fades, and the page behind (see [DetailPopEnter]) slides back in.
     * Nothing scales around the centre, so the motion always points at the edge being dragged.
     */
    val TabPopExit: ExitTransition =
        fadeOut(tween(Motion.ScreenExit, easing = Motion.Accelerate)) +
            slideOutHorizontally(tween<IntOffset>(Motion.ScreenExit, easing = Motion.Accelerate)) { it / 12 }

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

    /** A screen opened from a tab (Appearance): eases in from the right edge while fading, slowing to rest. */
    val DetailEnter: EnterTransition =
        fadeIn(tween(Motion.ScreenEnter, easing = Motion.Decelerate)) +
            slideInHorizontally(tween<IntOffset>(Motion.ScreenEnter, easing = Motion.Decelerate)) { it / 6 }

    /** The tab under it: it slides a little the other way and dims, so the new screen reads as on top of it. */
    val BackdropExit: ExitTransition =
        fadeOut(tween(Motion.ScreenExit, easing = Motion.Accelerate)) +
            slideOutHorizontally(tween<IntOffset>(Motion.ScreenExit, easing = Motion.Accelerate)) { -it / 12 }

    /**
     * Back from that screen, and the shape of the predictive back gesture: dragging it shrinks the screen a little
     * toward the edge it came in from (not around its centre) and pushes it that way while the page behind shows through.
     * Letting go finishes or undoes the same motion.
     */
    val DetailPopExit: ExitTransition =
        fadeOut(tween(Motion.ScreenExit, easing = Motion.Accelerate)) +
            scaleOut(tween<Float>(Motion.ScreenExit, easing = Motion.Accelerate), targetScale = 0.94f, transformOrigin = TransformOrigin(1f, 0.5f)) +
            slideOutHorizontally(tween<IntOffset>(Motion.ScreenExit, easing = Motion.Accelerate)) { it / 6 }

    /** The page behind, sliding back from where [BackdropExit] sent it as the detail screen leaves. */
    val DetailPopEnter: EnterTransition =
        fadeIn(tween(Motion.ScreenEnter, easing = Motion.Decelerate)) +
            slideInHorizontally(tween<IntOffset>(Motion.ScreenEnter, easing = Motion.Decelerate)) { -it / 12 }

    val BarExit: ExitTransition = fadeOut(tween(Motion.FadeOut, easing = Motion.Accelerate))
}
