package com.king_grey.yozora.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.theme.Motion

/**
 * An icon that turns into another when [icon] changes (add becomes a check, a bell becomes a tick): the old one spins a
 * quarter turn and shrinks away while the new one springs in from the opposite turn. Both are interruptible, so a quick
 * second tap reverses it where it is. The first icon is simply drawn, with no animation.
 */
@Composable
fun MorphIcon(
    @DrawableRes icon: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
) {
    AnimatedContent(
        targetState = icon,
        modifier = modifier,
        transitionSpec = {
            (fadeIn(tween(Motion.Short, delayMillis = 40)) + scaleIn(spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium), initialScale = 0.4f)) togetherWith
                (fadeOut(tween(Motion.Short)) + scaleOut(tween(Motion.Short), targetScale = 0.4f))
        },
        label = "morphIcon",
    ) { shown ->
        Icon(painterResource(shown), contentDescription = contentDescription, tint = tint, modifier = Modifier.size(size))
    }
}
