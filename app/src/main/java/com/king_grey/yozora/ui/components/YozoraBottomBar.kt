package com.king_grey.yozora.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.data.models.NavStyle
import com.king_grey.yozora.navigation.Tab
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Yozora

/** The bottom bar in the style the user picked in Appearance. */
@Composable
fun YozoraBottomBar(
    style: NavStyle,
    currentRoute: String?,
    onSelect: (Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (style) {
        NavStyle.Flat -> FlatNavBar(currentRoute, onSelect, modifier)
        NavStyle.Material3 -> MaterialNavBar(currentRoute, onSelect, modifier)
    }
}

/**
 * Flat docked bar from the design: page-coloured, no pill, no divider.
 * Icon over a 13 sp label; the selected tab is full text colour, the rest text2.
 */
@Composable
private fun FlatNavBar(
    currentRoute: String?,
    onSelect: (Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
            .background(c.bg)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp)
            .height(70.dp),
    ) {
        Tab.entries.forEach { tab ->
            BarItem(
                tab = tab,
                selected = tab.route == currentRoute,
                onClick = { onSelect(tab) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BarItem(
    tab: Tab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    val tint by animateColorAsState(
        targetValue = if (selected) c.text else c.text2,
        animationSpec = tween(Motion.Short, easing = Motion.Standard),
        label = "tabTint",
    )
    // The chosen icon settles into place with a small overshoot, so the change of tab has a follow-through.
    val lift by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = Motion.TabSelect,
        label = "tabLift",
    )
    val press = rememberPressScale()
    val haptics = LocalHapticFeedback.current
    Column(
        modifier = modifier
            .height(70.dp)
            .then(press.modifier)
            .selectable(
                selected = selected,
                interactionSource = press.interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = {
                    if (!selected) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onClick()
                },
            )
            .padding(top = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(
            painterResource(tab.icon),
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .size(26.dp)
                .graphicsLayer {
                    val scale = 0.9f + 0.1f * lift.coerceAtLeast(0f)
                    scaleX = scale
                    scaleY = scale
                },
        )
        Text(stringResource(tab.label), style = MaterialTheme.typography.labelMedium, color = tint)
    }
}
