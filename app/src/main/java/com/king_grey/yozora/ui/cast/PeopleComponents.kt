package com.king_grey.yozora.ui.cast

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.IconMoves
import com.king_grey.yozora.ui.components.MotionIcon
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.theme.Yozora

/** The 1 dp line between flat rows, the design's `--line`. */
@Composable
internal fun Hairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(Yozora.colors.text.copy(alpha = 0.08f)))
}

/** A round picture, or the person's initials on the surface colour when there is none. */
@Composable
internal fun Avatar(url: String?, name: String, size: Dp, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    if (url != null) {
        Poster(url = url, radius = size / 2, modifier = modifier.size(size))
    } else {
        Box(modifier.size(size).clip(CircleShape).background(c.surface2), contentAlignment = Alignment.Center) {
            Text(
                name.split(' ').filter { it.isNotEmpty() }.take(2).joinToString("") { it.take(1) }.uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = c.text2,
            )
        }
    }
}

/** The design's flat row: a 56 dp circle, a name over one quiet line, and whatever [trailing] puts at the end. */
@Composable
internal fun PersonRow(
    image: String?,
    name: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    divider: Boolean = true,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val c = Yozora.colors
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(image, name, 56.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    name,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            trailing()
        }
        if (divider) Hairline()
    }
}

/** A section title in the design's h2 weight. */
@Composable
internal fun PersonSection(title: String, modifier: Modifier = Modifier, end: String? = null) {
    val c = Yozora.colors
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = c.text, modifier = Modifier.semantics { heading() })
        if (end != null) Text(end, style = MaterialTheme.typography.bodySmall, color = c.text2)
    }
}

/** The 44 dp round back button on the surface colour, as on the design's list screens. */
@Composable
internal fun RoundBack(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    IconMoves { tap ->
        Surface(onClick = onBack, modifier = modifier.size(44.dp).then(tap), shape = CircleShape, color = c.surface2) {
            Box(contentAlignment = Alignment.Center) {
                MotionIcon(R.drawable.ic_back, stringResource(R.string.back), size = 24.dp, tint = c.text)
            }
        }
    }
}
