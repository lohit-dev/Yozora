package com.king_grey.yozora.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.theme.Yozora

/** Round icon button on the raised surface colour (the design's .ibtn): Material's tonal icon button in our colours. */
@Composable
fun SurfaceIconButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
) {
    val c = Yozora.colors
    // Material pads small buttons out to a 48 dp layout box; the design's spacing assumes the visible size.
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        FilledTonalIconButton(
            onClick = onClick,
            modifier = modifier.size(size),
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = c.surface2, contentColor = c.text),
        ) {
            Icon(painterResource(icon), contentDescription = contentDescription, modifier = Modifier.size(iconSize))
        }
    }
}
