package com.king_grey.yozora.ui.settings.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
            // 10 dp plus the 10 dp around the 24 dp arrow in its 44 dp button puts the arrow on the 20 dp page margin.
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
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
