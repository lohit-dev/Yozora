package com.king_grey.yozora.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.Space

/**
 * Centred title and one calm line, for lists with nothing in them.
 * With an [actionLabel] it also offers a way out (a retry, say) as a Material 3 tonal button in the app's colours,
 * so an error is never a dead end.
 */
@Composable
fun EmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    val c = Yozora.colors
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = Space.Page),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium, color = c.text, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 19.5.sp),
            color = c.text2,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 270.dp),
        )
        if (actionLabel != null) {
            FilledTonalButton(
                onClick = onAction,
                modifier = Modifier.padding(top = 8.dp),
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = c.surface2, contentColor = c.text),
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
