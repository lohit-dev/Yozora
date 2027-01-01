package com.king_grey.yozora.ui.settings.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.theme.Yozora

/** What one [ValueRow] can be set to. */
internal class Choices(val title: String, val labels: List<String>, val selected: Int, val onPick: (Int) -> Unit)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChoiceSheet(choices: Choices, onDismiss: () -> Unit) {
    val c = Yozora.colors
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.surface, contentColor = c.text) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 12.dp)) {
            Text(choices.title, style = MaterialTheme.typography.titleLarge, color = c.text, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            choices.labels.forEachIndexed { index, label ->
                ChoiceRow(label, index == choices.selected, onClick = {
                    choices.onPick(index)
                    onDismiss()
                })
            }
        }
    }
}
