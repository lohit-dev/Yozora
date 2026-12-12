package com.king_grey.yozora.ui.settings.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.ui.theme.AppFont
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraTheme

/** "Aa", a line of text and some numbers in [font], so each card shows the face it would apply. */
@Composable
internal fun FontPreview(font: AppFont) {
    val c = Yozora.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .border(1.dp, c.line, PreviewShape)
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Text("Aa", style = TextStyle(fontFamily = font.family, fontWeight = FontWeight.Medium, fontSize = 30.sp, lineHeight = 32.sp), color = c.text)
        Text("Yozora 夜空", style = TextStyle(fontFamily = font.family, fontSize = 12.sp, lineHeight = 16.sp), color = c.text2, maxLines = 1)
        Text("E12 · 09:30", style = TextStyle(fontFamily = font.mono, fontFeatureSettings = font.monoFeatures, fontSize = 11.sp, lineHeight = 14.sp), color = c.text2, maxLines = 1)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0A, widthDp = 120, heightDp = 96)
@Composable
private fun FontPreviewPreview() {
    YozoraTheme { FontPreview(AppFont.Inter) }
}
