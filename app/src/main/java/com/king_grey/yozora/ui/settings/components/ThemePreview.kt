package com.king_grey.yozora.ui.settings.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.theme.AppTheme
import com.king_grey.yozora.ui.theme.YozoraColors

/** A tiny screen drawn in [p]'s own colours, so each card shows the theme it would apply. */
@Composable
internal fun ThemePreview(p: YozoraColors) {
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

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0A, widthDp = 160, heightDp = 96)
@Composable
private fun ThemePreviewPreview() {
    ThemePreview(AppTheme.Midnight.colors)
}
