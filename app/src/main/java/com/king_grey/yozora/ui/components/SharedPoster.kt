package com.king_grey.yozora.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

/**
 * Which poster the user last tapped, so only that one takes part in the shared transition. The same show sits on
 * several shelves at once, and two pictures with one key in a shared transition would fight over it. The tapped card
 * is told apart by its [token]; the details screen finds it by the show's [id].
 */
class PosterTransition {
    var id by mutableLongStateOf(NoShow)
        private set
    var token: Any? by mutableStateOf(null)
        private set

    fun tap(id: Long, token: Any) {
        this.id = id
        this.token = token
    }

    private companion object {
        const val NoShow = -1L
    }
}

val LocalPosterTransition = staticCompositionLocalOf { PosterTransition() }

/** The scope of the root [androidx.compose.animation.SharedTransitionLayout], and of the screen being drawn inside it. */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalScreenVisibility = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Whether a tapped poster flies to the details artwork. Off by choice; the rest of the machinery stays for turning it back on. */
private const val PosterFlight = false

/** The poster on a card: it flies to the details screen's artwork when this is the card that was tapped. */
@Composable
fun Modifier.sharedPoster(id: Long, token: Any, radius: Dp): Modifier {
    // Switched off: screens open with the ordinary slide, and the poster does not fly between them.
    if (!PosterFlight) return this
    val transition = LocalPosterTransition.current
    return if (transition.token === token) sharedPosterKey(id, radius) else this
}

/** The details screen's artwork: it takes the picture over from the card of this show that was tapped. */
@Composable
fun Modifier.sharedPosterHero(id: Long): Modifier {
    if (!PosterFlight) return this
    val transition = LocalPosterTransition.current
    return if (transition.id == id) sharedPosterKey(id, Dp.Hairline) else this
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun Modifier.sharedPosterKey(id: Long, radius: Dp): Modifier {
    val scope = LocalSharedTransitionScope.current ?: return this
    val visibility = LocalScreenVisibility.current ?: return this
    with(scope) {
        return this@sharedPosterKey.sharedElement(
            sharedContentState = rememberSharedContentState(key = "poster-$id"),
            animatedVisibilityScope = visibility,
            // The corner is kept in flight, so the picture never shows square edges halfway.
            clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(radius)),
        )
    }
}
