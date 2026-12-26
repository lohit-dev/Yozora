package com.king_grey.yozora.ui.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.LibrarySort
import com.king_grey.yozora.ui.components.YozoraTopBar
import com.king_grey.yozora.ui.library.label
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.Corners

/**
 * Material 3 [TopAppBar]: the title on the left, search and an overflow menu on the right.
 * The overflow menu is where the sort order lives. The screen already pads for the status bar.
 * With a [scrollBehavior] the bar slides away as the list scrolls up and returns on the first scroll down,
 * fading with the slide so the title never sits half cut off.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryTopBar(
    sort: LibrarySort,
    onSortChange: (LibrarySort) -> Unit,
    onSearch: () -> Unit,
    searchModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    val c = Yozora.colors
    var menuOpen by remember { mutableStateOf(false) }
    YozoraTopBar(
        title = stringResource(R.string.library_title),
        modifier = modifier,
        scrollBehavior = scrollBehavior,
        actions = {
            IconButton(onClick = onSearch, modifier = searchModifier) {
                Icon(painterResource(R.drawable.ic_search), contentDescription = stringResource(R.string.library_search), modifier = Modifier.size(24.dp))
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(painterResource(R.drawable.ic_more), contentDescription = stringResource(R.string.library_more), modifier = Modifier.size(24.dp))
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    containerColor = c.surface2,
                    shape = RoundedCornerShape(Corners.Control),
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
        },
    )
}
