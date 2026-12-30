package com.king_grey.yozora.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import com.king_grey.yozora.navigation.Tab

/**
 * A tab's icon. Choosing the tab fills it in and gives it a short move of its own: the house hops, the lens
 * swings, the books lean and the calendar turns a page.
 */
@Composable
internal fun TabIcon(tab: Tab, selected: Boolean, tint: Color, modifier: Modifier = Modifier) {
    val fill by animateFloatAsState(
        if (selected) 1f else 0f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "tabFill",
    )
    // 0 to 1 and back to rest. Only a change plays it, not the bar appearing with a tab already chosen.
    val move = remember { Animatable(0f) }
    val was = remember { mutableStateOf(selected) }
    LaunchedEffect(selected) {
        if (selected && !was.value) {
            move.snapTo(0f)
            move.animateTo(
                0f,
                keyframes {
                    durationMillis = 480
                    1f at 140 using LinearOutSlowInEasing
                    -0.55f at 280
                    0.2f at 390
                },
            )
        } else {
            move.snapTo(0f)
        }
        was.value = selected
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
                Tab.Library -> {
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    rotationZ = 12f * m
                }
                Tab.Airing -> rotationY = 50f * m
            }
        },
    ) {
        Icon(
            painterResource(tab.icon),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 1f - fill.coerceIn(0f, 1f) },
        )
        Icon(
            painterResource(tab.filledIcon),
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
