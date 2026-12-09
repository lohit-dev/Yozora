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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText
import com.king_grey.yozora.ui.theme.YozoraThemeId
import com.king_grey.yozora.ui.theme.YozoraTheme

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
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column {
            Text("Yozora", style = type.headlineLarge, color = c.text)
            Text("夜空 · theme check & scroll test", style = type.bodyMedium, color = c.text2)
        }

        // Theme picker (horizontal scroll 1)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Select Theme", style = type.titleSmall, color = c.text2)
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
        }

        // Genre / Tag chips (horizontal scroll 2 - for extra horizontal scroll testing)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Genres (Horizontal Scroll)", style = type.titleSmall, color = c.text2)
            val genres = listOf("All", "Action", "Adventure", "Comedy", "Drama", "Fantasy", "Mystery", "Romance", "Sci-Fi", "Slice of Life", "Thriller")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                genres.forEachIndexed { index, genre ->
                    val active = index == 0
                    Box(
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (active) c.surface2 else c.surface)
                            .border(BorderStroke(1.dp, c.line), RoundedCornerShape(16.dp))
                            .clickable { }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(genre, style = type.bodySmall, color = if (active) c.text else c.text2)
                    }
                }
            }
        }

        // Color swatches
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Color Tokens", style = type.titleSmall, color = c.text2)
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
        }

        // Active media card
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

        // Typography showcase
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Typography", style = type.titleSmall, color = c.text2)
            Text("Headline large 32", style = type.headlineLarge, color = c.text)
            Text("Headline medium 22", style = type.headlineMedium, color = c.text)
            Text("Title large 18", style = type.titleLarge, color = c.text)
            Text("Body large 15 for descriptions", style = type.bodyLarge, color = c.text)
            Text("Caption 12", style = type.bodySmall, color = c.text2)
            Text("You are all caught up", style = YozoraText.Serif, color = c.text)
            Text("1  2  3", style = YozoraText.Rank, color = c.text)
        }

        // Long Vertical List (for testing vertical scroll)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Trending List (Vertical Scroll Test)", style = type.titleSmall, color = c.text2)
            val mockShows = listOf(
                "Jujutsu Kaisen", "Attack on Titan", "Demon Slayer", "Chainsaw Man",
                "Vinland Saga", "Spy x Family", "Mob Psycho 100", "Steins;Gate",
                "Fullmetal Alchemist", "Hunter x Hunter", "Death Note", "Cowboy Bebop"
            )
            mockShows.forEachIndexed { index, show ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.surface)
                        .border(BorderStroke(1.dp, c.line), RoundedCornerShape(14.dp))
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("#${index + 1} · $show", style = type.titleMedium, color = c.text)
                        Text("Sub · Dub · 24m", style = type.bodySmall, color = c.text2)
                    }
                    Text("9$index%", style = YozoraText.Mono, color = c.ok)
                }
            }
        }

        Box(Modifier.size(40.dp))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0A, heightDp = 1500)
@Composable
private fun ThemeShowcasePreview() {
    YozoraTheme(YozoraThemeId.Dusk) {
        ThemeShowcase(themeId = YozoraThemeId.Dusk, onThemeChange = {})
    }
}
