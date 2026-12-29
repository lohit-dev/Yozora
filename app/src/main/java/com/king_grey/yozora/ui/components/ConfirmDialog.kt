package com.king_grey.yozora.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.theme.Yozora

/** Asks before something that throws work away. */
@Composable
fun ConfirmDialog(title: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit, body: String? = null) {
    val c = Yozora.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        titleContentColor = c.text,
        textContentColor = c.text2,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = body?.let { { Text(it, style = MaterialTheme.typography.bodyMedium) } },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    onConfirm()
                },
            ) { Text(confirm, color = c.err) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_keep), color = c.text) } },
    )
}
