package com.king_grey.yozora.ui.sources

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.Corners
import com.king_grey.yozora.ui.theme.YozoraText

/** The rounded square that holds a source's icon. */
@Composable
internal fun IconTile(@DrawableRes icon: Int, modifier: Modifier = Modifier, size: Int = 44) {
    val c = Yozora.colors
    Box(
        modifier.size(size.dp).clip(RoundedCornerShape(Corners.Control)).background(c.surface2),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = c.text, modifier = Modifier.size(20.dp))
    }
}

/** A coloured dot and a short line: green works, red fails, grey is off. */
@Composable
internal fun StatusLine(health: SourceHealth, text: String, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    val dot = when (health) {
        SourceHealth.Working -> c.ok
        SourceHealth.Failing -> c.err
        SourceHealth.Off -> c.text2
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(dot))
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = c.text2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The small caps-style label above a block. */
@Composable
internal fun Label(text: String, modifier: Modifier = Modifier) {
    Text(text, style = YozoraText.Mono, color = Yozora.colors.text2, modifier = modifier)
}
