package com.king_grey.yozora.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Fades an image out toward the bottom, like the design's `.hero .im` mask (big title and home
 * heroes only; posters in grids and the onboarding wall are not faded):
 * solid until 38%, 60% at 66%, transparent at the bottom edge.
 * Put it on the Image and give the parent a surface colour so the fade lands on something.
 */
fun Modifier.fadeBottom(): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.verticalGradient(
                0.00f to Color.Black,
                0.38f to Color.Black,
                0.66f to Color.Black.copy(alpha = 0.6f),
                1.00f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )
    }
