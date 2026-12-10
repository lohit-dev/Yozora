package com.king_grey.yozora.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.NavStyle
import com.king_grey.yozora.data.UserSettings
import com.king_grey.yozora.ui.components.Enter
import com.king_grey.yozora.ui.theme.AppTheme
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraColors
import com.king_grey.yozora.ui.theme.YozoraText
import com.king_grey.yozora.ui.theme.YozoraTheme

private val CardShape = RoundedCornerShape(16.dp)
private val PreviewShape = RoundedCornerShape(10.dp)
private val PreviewHeight = 96.dp

/** Theme and bottom navigation style. Both save immediately and apply live. */
@Composable
fun AppearanceScreen(
    settings: UserSettings,
    onThemeChange: (AppTheme) -> Unit,
    onNavStyleChange: (NavStyle) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding(),
    ) {
        Header(onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            Enter(delayMs = 0) {
                Section(stringResource(R.string.appearance_theme)) {
                    AppTheme.entries.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { theme ->
                                OptionCard(
                                    title = theme.label,
                                    note = theme.note,
                                    selected = theme == settings.theme,
                                    onClick = { onThemeChange(theme) },
                                    modifier = Modifier.weight(1f),
                                ) { ThemePreview(theme.colors) }
                            }
                            // Keep a lone last card the same width as the others.
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            Enter(delayMs = 100) {
                Section(stringResource(R.string.appearance_navigation)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OptionCard(
                            title = stringResource(R.string.nav_flat),
                            note = stringResource(R.string.nav_flat_note),
                            selected = settings.navStyle == NavStyle.Flat,
                            onClick = { onNavStyleChange(NavStyle.Flat) },
                            modifier = Modifier.weight(1f),
                        ) { NavPreview(NavStyle.Flat) }
                        OptionCard(
                            title = stringResource(R.string.nav_material3),
                            note = stringResource(R.string.nav_material3_note),
                            selected = settings.navStyle == NavStyle.Material3,
                            onClick = { onNavStyleChange(NavStyle.Material3) },
                            modifier = Modifier.weight(1f),
                        ) { NavPreview(NavStyle.Material3) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(onBack: () -> Unit) {
    val c = Yozora.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_back),
                contentDescription = stringResource(R.string.back),
                tint = c.text,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            text = stringResource(R.string.appearance_title),
            style = MaterialTheme.typography.titleLarge,
            color = c.text,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

@Composable
private fun Section(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, style = YozoraText.Mono, color = Yozora.colors.text2)
        content()
    }
}

/**
 * One choice: a small preview, a name and a note. The selected card gets a 2 dp text-coloured
 * border and a check, the others a hairline.
 */
@Composable
private fun OptionCard(
    title: String,
    note: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable BoxScope.() -> Unit,
) {
    val c = Yozora.colors
    val borderColor by animateColorAsState(
        targetValue = if (selected) c.text else c.line,
        animationSpec = tween(Motion.Short, easing = Motion.Standard),
        label = "cardBorder",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 2.dp else 1.dp,
        animationSpec = tween(Motion.Short, easing = Motion.Standard),
        label = "cardBorderWidth",
    )
    Column(
        modifier = modifier
            .clip(CardShape)
            .background(c.surface)
            .border(borderWidth, borderColor, CardShape)
            .selectable(
                selected = selected,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(PreviewHeight)
                .clip(PreviewShape),
        ) {
            preview()
            if (selected) CheckBadge(Modifier.align(Alignment.TopEnd).padding(6.dp))
        }
        Column(Modifier.padding(horizontal = 2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = c.text)
            Text(note, style = MaterialTheme.typography.bodySmall, color = c.text2)
        }
    }
}

@Composable
private fun CheckBadge(modifier: Modifier = Modifier) {
    val c = Yozora.colors
    Box(
        modifier = modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(c.btn),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = c.onBtn, modifier = Modifier.size(13.dp))
    }
}

/** A tiny screen drawn in [p]'s own colours, so each card shows the theme it would apply. */
@Composable
private fun ThemePreview(p: YozoraColors) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bg)
            .border(1.dp, p.line, PreviewShape)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(Modifier.width(54.dp).height(7.dp).clip(CircleShape).background(p.text))
        Box(Modifier.width(82.dp).height(5.dp).clip(CircleShape).background(p.text2))
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(3) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(24.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(p.surface2),
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(p.btn))
    }
}

/** A tiny phone bottom: skeleton content above, then the bar in the given style using the real icons. */
@Composable
private fun NavPreview(style: NavStyle) {
    val c = Yozora.colors
    val icons = listOf(R.drawable.ic_home, R.drawable.ic_search, R.drawable.ic_library, R.drawable.ic_schedule)
    val barColor = if (style == NavStyle.Flat) c.bg else c.surface
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .border(1.dp, c.line, PreviewShape),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(Modifier.width(54.dp).height(7.dp).clip(CircleShape).background(c.text))
            Box(Modifier.fillMaxWidth().fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(c.surface2))
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (style == NavStyle.Flat) 26.dp else 30.dp)
                .background(barColor),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icons.forEachIndexed { index, icon ->
                val selected = index == 0
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    // Only the Material 3 bar has the indicator pill behind the selected icon.
                    if (selected && style == NavStyle.Material3) {
                        Box(Modifier.width(26.dp).height(16.dp).clip(CircleShape).background(c.surface2))
                    }
                    Icon(
                        painterResource(icon),
                        contentDescription = null,
                        tint = if (selected) c.text else c.text2,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0A, widthDp = 390, heightDp = 844)
@Composable
private fun AppearancePreview() {
    YozoraTheme {
        AppearanceScreen(
            settings = UserSettings(),
            onThemeChange = {},
            onNavStyleChange = {},
            onBack = {},
        )
    }
}
