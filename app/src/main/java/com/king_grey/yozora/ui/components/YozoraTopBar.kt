package com.king_grey.yozora.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.theme.Yozora

/**
 * The title bar of Library and Airing: Material 3's [TopAppBar] in Yozora's colours, so both tabs share one height,
 * one title position and one end margin, and switching between them does not move the title.
 *
 * The bar insets its title 16 dp and its trailing content 4 dp; the extra 4 dp on each side lines the title and the
 * last action up with the 20 dp page margin. An icon button has 12 dp of space around its 24 dp glyph, so trailing
 * text needs the same 12 dp (see [BarTextAction]) to end where an icon's glyph would.
 * With a [scrollBehavior] the bar slides away as the list scrolls up and returns on the first scroll down,
 * fading with the slide so the title never sits half cut off. The screen already pads for the status bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YozoraTopBar(
    title: String,
    modifier: Modifier = Modifier,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val c = Yozora.colors
    TopAppBar(
        title = { Text(title, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(start = 4.dp).semantics { heading() }) },
        modifier = modifier
            .padding(end = 4.dp)
            .graphicsLayer { alpha = 1f - (scrollBehavior?.state?.collapsedFraction ?: 0f) },
        actions = actions,
        scrollBehavior = scrollBehavior,
        expandedHeight = 56.dp,
        windowInsets = WindowInsets(0),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
            titleContentColor = c.text,
            actionIconContentColor = c.text,
        ),
    )
}

/** A text in the action slot of [YozoraTopBar], ending where an icon button's glyph would. */
@Composable
fun BarTextAction(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = Yozora.colors.text2,
        modifier = modifier.padding(end = 12.dp),
    )
}
