package com.king_grey.yozora.ui.debug

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText
import com.king_grey.yozora.ui.theme.YozoraTheme
import com.king_grey.yozora.ui.theme.YozoraThemeId

/**
 * Temporary screen to check colours, themes and fonts on a device.
 * Delete it once real screens exist.
 */
@Composable
fun ThemeShowcase(
    themeId: YozoraThemeId,
    onThemeChange: (YozoraThemeId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    val type = MaterialTheme.typography
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    val tabs = listOf("Home", "Trending", "Search", "Settings")
    val icons = listOf(Icons.Default.Home, Icons.Default.Star, Icons.Default.Search, Icons.Default.Settings)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = c.bg,
        bottomBar = {
            NavigationBar(
                containerColor = c.surface,
                contentColor = c.text,
            ) {
                tabs.forEachIndexed { index, title ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icons[index], contentDescription = title) },
                        label = { Text(title, style = type.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = c.onBtn,
                            selectedTextColor = c.text,
                            indicatorColor = c.btn,
                            unselectedIconColor = c.text2,
                            unselectedTextColor = c.text2,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(c.bg)
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column {
                Text("Yozora", style = type.headlineLarge, color = c.text)
                Text("夜空 · theme check (tab: ${tabs[selectedTab]})", style = type.bodyMedium, color = c.text2)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                YozoraThemeId.entries.forEach { id ->
                    val selected = id == themeId
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) c.btn else c.surface2)
                            .clickable { onThemeChange(id) }
                            .padding(horizontal = 15.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(id.label, style = type.labelMedium, color = if (selected) c.onBtn else c.text)
                    }
                }
            }

            val swatches = listOf(
                "bg" to c.bg, "surface" to c.surface, "surface2" to c.surface2, "line" to c.line,
                "text" to c.text, "text2" to c.text2, "btn" to c.btn, "ok" to c.ok,
                "warn" to c.warn, "err" to c.err,
            )
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                swatches.chunked(5).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (name, color) ->
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(color)
                                        .border(BorderStroke(1.dp, c.line), RoundedCornerShape(12.dp)),
                                )
                                Text(name, style = type.bodySmall, color = c.text2)
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.surface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("Black Clover", style = type.titleMedium, color = c.text)
                Text("Action · Fantasy · 12 min left", style = type.bodyMedium, color = c.text2)
                Text("S4 · E7 · 08:12 / 24:00", style = YozoraText.Mono, color = c.text2)
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .height(48.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(c.btn),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Resume", style = type.labelLarge, color = c.onBtn)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Headline large 32", style = type.headlineLarge, color = c.text)
                Text("Headline medium 22", style = type.headlineMedium, color = c.text)
                Text("Title large 18", style = type.titleLarge, color = c.text)
                Text("Body large 15 for descriptions", style = type.bodyLarge, color = c.text)
                Text("Caption 12", style = type.bodySmall, color = c.text2)
                Text("You are all caught up", style = YozoraText.Serif, color = c.text)
                Text("1  2  3", style = YozoraText.Rank, color = c.text)
            }
            Box(Modifier.size(40.dp))
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0A, heightDp = 1100)
@Composable
private fun ThemeShowcasePreview() {
    YozoraTheme(YozoraThemeId.Dusk) {
        ThemeShowcase(themeId = YozoraThemeId.Dusk, onThemeChange = {})
    }
}
