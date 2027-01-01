package com.king_grey.yozora.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.LocalIndication
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.theme.Yozora

/**
 * Full-width pill button. [filled] is the one primary action on a screen (white pill);
 * everything else is the quieter surface variant.
 */
@Composable
fun PillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    @DrawableRes leadingIcon: Int? = null,
    height: Dp = 52.dp,
    /** Replaces the plain [label] text, for a label that animates. */
    labelContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    val c = Yozora.colors
    val container = if (enabled && filled) c.btn else c.surface2
    val content = if (enabled && filled) c.onBtn else if (enabled) c.text else c.text2

    val press = rememberPressScale()

    val taps = rememberIconTaps()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .then(press.modifier)
            .then(taps.modifier)
            .clip(CircleShape)
            .background(container)
            .clickable(enabled = enabled, interactionSource = press.interactionSource, indication = LocalIndication.current, role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            CompositionLocalProvider(LocalIconTaps provides taps.count) {
                MotionIcon(leadingIcon, null, size = 20.dp, tint = content)
            }
            Spacer(Modifier.width(8.dp))
        }
        if (labelContent != null) labelContent() else Text(label, style = MaterialTheme.typography.labelLarge, color = content)
    }
}
