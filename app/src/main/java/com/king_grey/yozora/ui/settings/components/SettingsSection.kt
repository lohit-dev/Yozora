package com.king_grey.yozora.ui.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText

@Composable
internal fun SettingsSection(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Indented to start on the same line as the text inside the cards below.
        Text(label, style = YozoraText.Mono, color = Yozora.colors.text2, modifier = Modifier.padding(horizontal = 16.dp))
        content()
    }
}
