package com.king_grey.yozora.ui.components

import androidx.compose.material3.ripple
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Yozora

/**
 * The design's segmented control, iPhone style: a surface2 tray and one raised page-coloured thumb that slides to the
 * chosen segment on a spring (and can be turned around mid-way). The ripple is clipped to the thumb's shape.
 * [selected] may be null when nothing is chosen; the thumb then fades out where it was.
 */
@Composable
fun SegmentedControl(
    labels: List<String>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** A face for each label, when the choice is a font. */
    fonts: List<FontFamily>? = null,
    /** A 34 dp version for use inside a settings card, instead of the full-height one. */
    compact: Boolean = false,
) {
    val c = Yozora.colors
    val count = labels.size
    val position by animateFloatAsState((selected ?: 0).toFloat(), spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium), label = "segmentPosition")
    val shown by animateFloatAsState(if (selected != null) 1f else 0f, tween(Motion.Short), label = "segmentShown")
    val thumb = c.bg
    // Concentric either way: the thumb's corner is the tray's minus the padding between them.
    val trayRadius = if (compact) 12.dp else 14.dp
    val trayPadding = 3.dp
    val thumbRadius = trayRadius - trayPadding
    Row(
        modifier.fillMaxWidth()
            .clip(RoundedCornerShape(trayRadius))
            .background(c.surface2)
            .padding(trayPadding)
            .drawBehind {
                val width = size.width / count
                drawRoundRect(
                    color = thumb.copy(alpha = shown),
                    topLeft = Offset(width * position, 0f),
                    size = Size(width, size.height),
                    cornerRadius = CornerRadius(thumbRadius.toPx()),
                )
            },
    ) {
        labels.forEachIndexed { index, label ->
            val on = index == selected
            val color by animateColorAsState(if (on) c.text else c.text2, tween(Motion.Short), label = "segmentText")
            Text(
                label,
                style = (if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge)
                    .copy(fontWeight = FontWeight.Medium)
                    .let { if (fonts == null) it else it.copy(fontFamily = fonts[index]) },
                color = color,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.weight(1f)
                    .clip(RoundedCornerShape(thumbRadius))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = ripple(), role = Role.Tab) { onSelect(index) }
                    .padding(vertical = if (compact) 8.5.dp else 11.dp),
            )
        }
    }
}
