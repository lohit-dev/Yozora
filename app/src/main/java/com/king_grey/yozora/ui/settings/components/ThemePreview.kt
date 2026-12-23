package com.king_grey.yozora.ui.settings.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.theme.YozoraColors

/** A small screen drawn in [p]'s own colours: a title bar, artwork, two chips and a card. */
@Composable
internal fun ThemePreview(p: YozoraColors) {
    Box(Modifier.fillMaxSize().background(p.bg).border(1.dp, p.line, RoundedCornerShape(14.dp)).padding(12.dp)) {
        Box(Modifier.width(70.dp).height(6.dp).clip(CircleShape).background(p.text))
        Box(Modifier.align(Alignment.TopEnd).width(44.dp).height(6.dp).clip(CircleShape).background(p.surface2))
        Image(
            painterResource(R.drawable.moon_mountain),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.padding(top = 14.dp).fillMaxWidth().height(54.dp).clip(RoundedCornerShape(10.dp)),
        )
        Box(Modifier.align(Alignment.BottomStart)) { Tag("Action", p.surface2, p.text) }
        Box(Modifier.align(Alignment.BottomStart).padding(start = 66.dp)) { Tag("Play", p.btn, p.onBtn) }
        Box(Modifier.align(Alignment.BottomEnd).size(width = 60.dp, height = 22.dp).clip(RoundedCornerShape(8.dp)).background(p.surface))
    }
}

@Composable
private fun Tag(label: String, fill: androidx.compose.ui.graphics.Color, text: androidx.compose.ui.graphics.Color) {
    Text(
        label,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, lineHeight = 14.sp),
        color = text,
        modifier = Modifier.clip(CircleShape).background(fill).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
