package com.king_grey.yozora.ui.settings.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.NavStyle
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraTheme

/** A tiny phone bottom: skeleton content above, then the bar in the given style using the real icons. */
@Composable
internal fun NavPreview(style: NavStyle) {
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

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0A, widthDp = 160, heightDp = 96)
@Composable
private fun NavPreviewPreview() {
    YozoraTheme {
        NavPreview(NavStyle.Material3)
    }
}
