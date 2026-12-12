package com.king_grey.yozora.ui.settings.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.theme.Yozora

@Composable
internal fun AppearanceHeader(onBack: () -> Unit) {
    val c = Yozora.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            // 8 dp plus the 12 dp around the 24 dp arrow in the 48 dp button puts the arrow on the 20 dp page margin.
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                painterResource(R.drawable.ic_back),
                contentDescription = stringResource(R.string.back),
                tint = c.text,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            text = stringResource(R.string.appearance_title),
            style = MaterialTheme.typography.titleLarge,
            color = c.text,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}
