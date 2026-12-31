package com.king_grey.yozora.ui.library.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.IconMoves
import com.king_grey.yozora.ui.components.MotionIcon
import com.king_grey.yozora.ui.theme.Yozora

/** "Add anime" button for an empty library (Material 3 extended FAB in the button colours); leads to Search. */
@Composable
fun AddAnimeFab(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    IconMoves { tap ->
        ExtendedFloatingActionButton(
            onClick = onClick,
            modifier = modifier.then(tap),
            containerColor = c.btn,
            contentColor = c.onBtn,
            icon = { MotionIcon(R.drawable.ic_plus, null, size = 22.dp) },
            text = { Text(stringResource(R.string.library_add_anime)) },
        )
    }
}
