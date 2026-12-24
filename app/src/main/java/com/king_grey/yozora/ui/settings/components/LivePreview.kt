package com.king_grey.yozora.ui.settings.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.NavStyle
import com.king_grey.yozora.navigation.Tab
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText

/**
 * A small version of the app drawn with the live theme and font, ending in the chosen bottom bar,
 * so every choice on the screen is visible in one place.
 */
@Composable
internal fun LivePreview(navStyle: NavStyle) {
    val c = Yozora.colors
    val shape = RoundedCornerShape(PanelRadius)
    val description = stringResource(R.string.preview_description)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.bg)
            .border(1.dp, c.line, shape)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        Box(Modifier.fillMaxWidth().height(120.dp)) {
            // The cut-out artwork, so the theme's own page colour shows behind the mountain.
            Image(
                painterResource(R.drawable.moon_mountain_no_bg),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.CenterEnd,
                modifier = Modifier.matchParentSize(),
            )
            Column(Modifier.align(Alignment.BottomStart).padding(start = 16.dp)) {
                Text(stringResource(R.string.preview_title), style = MaterialTheme.typography.headlineMedium, color = c.text)
                Text(stringResource(R.string.preview_meta), style = YozoraText.Mono, color = c.text2)
            }
        }
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PreviewPill(stringResource(R.string.preview_play), c.btn, c.onBtn)
            PreviewPill(stringResource(R.string.preview_add), c.surface2, c.text)
        }
        PreviewBar(navStyle)
    }
}

@Composable
private fun PreviewPill(label: String, fill: Color, content: Color) {
    Box(Modifier.height(32.dp).clip(CircleShape).background(fill).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = content)
    }
}

@Composable
private fun PreviewBar(style: NavStyle) {
    val c = Yozora.colors
    val material = style == NavStyle.Material3
    Row(Modifier.fillMaxWidth().background(if (material) c.surface else c.bg).padding(vertical = 8.dp)) {
        Tab.entries.forEachIndexed { index, tab ->
            val selected = index == 0
            val tint = if (selected) c.text else c.text2
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // Both styles keep the same icon box, so switching moves nothing but the pill.
                Box(
                    Modifier
                        .width(48.dp)
                        .height(28.dp)
                        .clip(CircleShape)
                        .background(if (selected && material) c.surface2 else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(tab.icon), contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                }
                Text(stringResource(tab.label), style = MaterialTheme.typography.labelSmall, color = tint)
            }
        }
    }
}
