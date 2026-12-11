package com.king_grey.yozora.ui.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.rememberPressScale
import com.king_grey.yozora.ui.theme.Yozora

/** "Add anime" button for an empty library; leads to Search. */
@Composable
fun AddAnimeFab(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    val shape = RoundedCornerShape(18.dp)
    val press = rememberPressScale()
    Row(
        modifier = modifier
            .then(press.modifier)
            .shadow(12.dp, shape)
            .height(56.dp)
            .clip(shape)
            .background(c.btn)
            .clickable(interactionSource = press.interactionSource, indication = null, role = Role.Button, onClick = onClick)
            .padding(start = 18.dp, end = 22.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_plus), contentDescription = null, tint = c.onBtn, modifier = Modifier.size(22.dp))
        Text(stringResource(R.string.library_add_anime), style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp), color = c.onBtn)
    }
}
