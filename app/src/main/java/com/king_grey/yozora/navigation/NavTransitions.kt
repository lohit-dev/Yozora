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

    /** Switching between tabs: a quick cross-fade, nothing travels. */
    val TabEnter: EnterTransition = fadeIn(tween(Motion.Medium, easing = Motion.Decelerate))
    val TabExit: ExitTransition = fadeOut(tween(Motion.Short, easing = Motion.Accelerate))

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

    /** A screen opened from a tab (Appearance): eases in from the right edge while fading. */
    val DetailEnter: EnterTransition =
        fadeIn(tween(Motion.Medium, easing = Motion.Decelerate)) +
            slideInHorizontally(tween<IntOffset>(Motion.Medium, easing = Motion.Decelerate)) { it / 8 }

    /**
     * Back from that screen, and the shape of the predictive back gesture: dragging it shrinks the screen and
     * pushes it toward the edge while the page behind shows through, and letting go finishes or undoes the same motion.
     */
    val DetailPopExit: ExitTransition =
        fadeOut(tween(Motion.Medium, easing = Motion.Accelerate)) +
            scaleOut(tween<Float>(Motion.Medium, easing = Motion.Accelerate), targetScale = 0.9f) +
            slideOutHorizontally(tween<IntOffset>(Motion.Medium, easing = Motion.Accelerate)) { it / 8 }

    /** The page behind, revealed as the detail screen leaves. */
    val DetailPopEnter: EnterTransition = fadeIn(tween(Motion.Medium, easing = Motion.Decelerate))

    val BarExit: ExitTransition = fadeOut(tween(Motion.Short, easing = Motion.Accelerate))
}
