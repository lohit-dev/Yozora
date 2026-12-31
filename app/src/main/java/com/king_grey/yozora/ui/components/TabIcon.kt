package com.king_grey.yozora.ui.components

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import com.king_grey.yozora.ui.theme.LocalReduceMotion
import kotlin.math.PI
import kotlin.math.sin
import com.king_grey.yozora.R
import com.king_grey.yozora.navigation.Tab

/**
 * A tab's icon. Choosing the tab fills it in, on the theme's expressive spring, and it makes its own move: the house
 * hops, the lens swings, the last book on the shelf tips over and catches itself, the television's aerials wiggle.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TabIcon(tab: Tab, selected: Boolean, tint: Color, modifier: Modifier = Modifier) {
    val fill by animateFloatAsState(if (selected) 1f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "tabFill")
    // 0 to 1 and back to rest, for the house and the lens.
    val move = remember { Animatable(0f) }
    // 0 to 1 once over, for the parts that move on their own: the book and the aerials.
    val part = remember { Animatable(0f) }
    val was = remember { mutableStateOf(selected) }
    val still = LocalReduceMotion.current
    LaunchedEffect(selected) {
        // Only a change plays it, not the bar appearing with a tab already chosen.
        val play = selected && !was.value && !still
        was.value = selected
        move.snapTo(0f)
        part.snapTo(0f)
        if (!play) return@LaunchedEffect
        if (tab == Tab.Library || tab == Tab.Airing) {
            part.animateTo(1f, tween(700, easing = LinearEasing))
        } else {
            move.animateTo(
                0f,
                keyframes {
                    durationMillis = 480
                    1f at 140 using LinearOutSlowInEasing
                    -0.55f at 280
                    0.2f at 390
                },
            )
        }
    }
    Box(
        modifier.graphicsLayer {
            val m = move.value
            when (tab) {
                Tab.Home -> {
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    translationY = -3f * density * m.coerceAtLeast(0f)
                    scaleY = 1f + 0.08f * m
                    scaleX = 1f - 0.06f * m
                }
                Tab.Search -> {
                    transformOrigin = TransformOrigin(0.4f, 0.4f)
                    rotationZ = -18f * m
                }
                Tab.Library, Tab.Airing -> Unit
            }
        },
    ) {
        // Each layer is drawn as an outline and, over it, filled; choosing the tab trades one for the other.
        when (tab) {
            Tab.Library -> {
                Layer(R.drawable.ic_library_books, R.drawable.ic_library_books_filled, fill, tint)
                Layer(R.drawable.ic_library_lean, R.drawable.ic_library_lean_filled, fill, tint) {
                    // Pivots on the foot of the leaning book, so it tips like a real one.
                    transformOrigin = TransformOrigin(18.4f / 24f, 20.2f / 24f)
                    rotationZ = tip(part.value)
                }
            }
            Tab.Airing -> {
                Layer(R.drawable.ic_airing_tv, R.drawable.ic_airing_tv_filled, fill, tint)
                Aerial(R.drawable.ic_airing_left, tint) { rotationZ = wiggle(part.value) }
                Aerial(R.drawable.ic_airing_right, tint) { rotationZ = -wiggle(part.value) }
            }
            else -> Layer(tab.icon, tab.filledIcon, fill, tint)
        }
    }
}

/** The leaning book falls further, bumps back past its rest and settles. Degrees. */
private fun tip(t: Float): Float = when {
    t < 0.34f -> -16f * LinearOutSlowInEasing.transform(t / 0.34f)
    t < 0.64f -> -16f + 22f * ((t - 0.34f) / 0.3f)
    t < 0.82f -> 6f - 9f * ((t - 0.64f) / 0.18f)
    else -> -3f * (1f - (t - 0.82f) / 0.18f)
}

/** Three swings, each smaller than the last. Degrees. */
private fun wiggle(t: Float): Float = 20f * sin(t * 6 * PI).toFloat() * (1f - t)

@Composable
private fun Layer(outline: Int, filled: Int, fill: Float, tint: Color, motion: GraphicsLayerScope.() -> Unit = {}) {
    Box(Modifier.fillMaxSize().graphicsLayer(motion)) {
        Icon(
            painterResource(outline),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 1f - fill.coerceIn(0f, 1f) },
        )
        Icon(
            painterResource(filled),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                alpha = fill.coerceIn(0f, 1f)
                scaleX = 0.6f + 0.4f * fill
                scaleY = 0.6f + 0.4f * fill
            },
        )
    }
}

/** One aerial, turning about the point where it meets the set. */
@Composable
private fun Aerial(icon: Int, tint: Color, motion: GraphicsLayerScope.() -> Unit) {
    Icon(
        painterResource(icon),
        contentDescription = null,
        tint = tint,
        modifier = Modifier.fillMaxSize().graphicsLayer {
            transformOrigin = TransformOrigin(0.5f, 7.2f / 24f)
            motion()
        },
    )
}
