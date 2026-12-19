package com.king_grey.yozora.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import kotlin.math.abs
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** How far a list can be dragged past its end, as a share of its own size. Past this the content stops following the finger. */
private const val MaxPullShare = 0.22f

/** The share of the finger's movement that shows at the very start of a pull; it falls to nothing at the maximum. */
private const val Resistance = 0.55f

/** How much of the speed a fling arrives at the end with becomes the stretch (px/s into px/s of the spring's kick). */
private const val FlingKick = 0.75f

/**
 * Elastic overscroll for every scrolling container in the app, in place of the platform stretch.
 *
 * - While a finger drags past the end, the content follows with growing resistance (it moves less and less per
 *   pixel of finger) and never past [MaxPullShare] of the container.
 * - Dragging back first undoes the stretch one for one, then scrolls normally, so the content never jumps.
 * - On release, or when a fling hits the end, a soft spring pulls it back, carrying the fling's speed into the stretch.
 *   A new touch cancels that spring where it is, so the motion is always interruptible.
 */
@OptIn(ExperimentalFoundationApi::class)
class RubberBandOverscroll : OverscrollEffect {
    /** The content's current offset in px: what is drawn, not what the finger has travelled. */
    private var pull by mutableStateOf(Offset.Zero)
    private var width = 0
    private var height = 0

    /** How far the content is pulled down from the top right now, in px (0 or less when it is not). Read in a layer or draw block. */
    val pullY: Float get() = pull.y

    override val isInProgress: Boolean get() = pull != Offset.Zero

    override fun applyToScroll(
        delta: Offset,
        source: NestedScrollSource,
        performScroll: (Offset) -> Offset,
    ): Offset {
        // A drag the other way pays back the stretch first.
        val unwound = Offset(unwind(delta.x, pull.x), unwind(delta.y, pull.y))
        pull += unwound
        val rest = delta - unwound
        val consumed = if (rest == Offset.Zero) Offset.Zero else performScroll(rest)
        // Only a finger stretches; the tail of a fling is handled in applyToFling, with its speed.
        if (source == NestedScrollSource.UserInput) {
            val left = rest - consumed
            pull = Offset(stretch(pull.x, left.x, width), stretch(pull.y, left.y, height))
        }
        return unwound + consumed
    }

    override suspend fun applyToFling(velocity: Velocity, performFling: suspend (Velocity) -> Velocity) = coroutineScope {
        if (pull != Offset.Zero) {
            // Let go while stretched: spring back now. The fling (a snapping row or pager settling on an item can take
            // a second to finish) runs beside it instead of holding the bounce back until it is done.
            val back = launch { springBack(Offset.Zero) }
            performFling(velocity)
            back.join()
        } else {
            val left = performFling(velocity)
            if (left != Velocity.Zero) springBack(Offset(left.x * FlingKick, left.y * FlingKick))
        }
    }

    /** Spring the stretch to nothing, starting with [kick] px/s of the fling's speed. */
    private suspend fun springBack(kick: Offset) {
        animate(
            typeConverter = Offset.VectorConverter,
            initialValue = pull,
            targetValue = Offset.Zero,
            initialVelocity = kick,
            // Stiff enough that the stretch shows the moment a fling arrives at the end, not a beat later.
            animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f, visibilityThreshold = Offset(0.5f, 0.5f)),
        ) { value, _ ->
            pull = Offset(value.x.coerceIn(-max(width), max(width)), value.y.coerceIn(-max(height), max(height)))
        }
        pull = Offset.Zero
    }

    override val node: DelegatableNode = object : Modifier.Node(), LayoutModifierNode {
        override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
            val placeable = measurable.measure(constraints)
            width = placeable.width
            height = placeable.height
            return layout(placeable.width, placeable.height) {
                // Read inside the layer block: a stretch moves the layer without measuring or composing anything again.
                placeable.placeWithLayer(0, 0) {
                    translationX = pull.x
                    translationY = pull.y
                }
            }
        }
    }

    private fun max(extent: Int) = extent * MaxPullShare

    /** The part of a drag against the stretch that undoes it; 0 for a drag with it or with no stretch. */
    private fun unwind(delta: Float, pull: Float): Float = when {
        pull == 0f || delta * pull >= 0f -> 0f
        abs(delta) < abs(pull) -> delta
        else -> -pull
    }

    /** The stretch after the finger moved [left] px that nothing could scroll: each pixel counts for less the further out it is. */
    private fun stretch(pull: Float, left: Float, extent: Int): Float {
        if (left == 0f || extent == 0) return pull
        val limit = max(extent)
        val share = (1f - abs(pull) / limit).coerceIn(0f, 1f)
        return (pull + left * Resistance * share).coerceIn(-limit, limit)
    }
}

/** Gives every scrollable in the tree below it a [RubberBandOverscroll] of its own. */
@OptIn(ExperimentalFoundationApi::class)
object RubberBandOverscrollFactory : OverscrollFactory {
    override fun createOverscrollEffect(): OverscrollEffect = RubberBandOverscroll()
    override fun equals(other: Any?): Boolean = other === this
    override fun hashCode(): Int = System.identityHashCode(this)
}

/**
 * For the picture at the top of a list that [effect] stretches: while the list is pulled down the picture grows from
 * its top edge by the same distance, so it fills the gap the pull opens instead of sliding away from the status bar.
 * It scales evenly, so the artwork keeps its proportions. Nothing recomposes: the pull is read in the layer.
 */
fun Modifier.stretchOnPull(effect: RubberBandOverscroll): Modifier = graphicsLayer {
    val pull = effect.pullY
    if (pull > 0f && size.height > 0f) {
        val grow = 1f + pull / size.height
        transformOrigin = TransformOrigin(0.5f, 0f)
        scaleX = grow
        scaleY = grow
        translationY = -pull
    }
}
