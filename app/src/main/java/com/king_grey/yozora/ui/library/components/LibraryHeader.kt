package com.king_grey.yozora.ui.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.LibrarySort
import com.king_grey.yozora.ui.library.label
import com.king_grey.yozora.ui.theme.Yozora

/**
 * Top bar in the Material style: the title on the left, search and an overflow menu on the right.
 * The overflow menu is where the sort order lives.
 */
@Composable
fun LibraryHeader(
    sort: LibrarySort,
    onSortChange: (LibrarySort) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.library_title), style = MaterialTheme.typography.headlineLarge, color = c.text)
        // Pulled right by the icon buttons' own padding so the glyphs line up with the screen margin.
        Row(Modifier.offset(x = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onSearch) {
                Icon(painterResource(R.drawable.ic_search), contentDescription = stringResource(R.string.library_search), tint = c.text, modifier = Modifier.size(24.dp))
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(painterResource(R.drawable.ic_more), contentDescription = stringResource(R.string.library_more), tint = c.text, modifier = Modifier.size(24.dp))
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    containerColor = c.surface2,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    LibrarySort.entries.forEach { option ->
                        val check: (@Composable () -> Unit)? = if (option == sort) {
                            { Icon(painterResource(R.drawable.ic_check), contentDescription = null, modifier = Modifier.size(18.dp)) }
                        } else {
                            null
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(option.label())) },
                            onClick = {
                                menuOpen = false
                                onSortChange(option)
                            },
                            trailingIcon = check,
                        )
                    }
                }
            }
        }
    }
}
