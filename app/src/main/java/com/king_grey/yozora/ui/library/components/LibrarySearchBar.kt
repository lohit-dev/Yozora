package com.king_grey.yozora.ui.library.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora

/**
 * Material 3's own search bar, in the place of the title bar, for finding something in the user's lists. It stays a bar:
 * the matches show in the grid under it as the user types, so there is no second screen. Back closes it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibrarySearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    SearchBar(
        inputField = {
            SearchBarDefaults.InputField(
                query = query,
                onQueryChange = onQueryChange,
                onSearch = {},
                expanded = false,
                onExpandedChange = {},
                modifier = Modifier.focusRequester(focus),
                placeholder = { Text(stringResource(R.string.library_search_hint)) },
                leadingIcon = {
                    IconButton(onClick = onClose) {
                        Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.library_search_close), modifier = Modifier.size(24.dp))
                    }
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.library_search_clear), modifier = Modifier.size(22.dp))
                        }
                    }
                },
            )
        },
        expanded = false,
        onExpandedChange = {},
        modifier = modifier.fillMaxWidth().padding(horizontal = Space.Page, vertical = 8.dp),
        // The app's own corner (16 dp, like its other cards and menus) and no shadow, not Material's full pill.
        shape = RoundedCornerShape(16.dp),
        colors = SearchBarDefaults.colors(containerColor = c.surface2),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        // The screen already clears the status bar.
        windowInsets = WindowInsets(0, 0, 0, 0),
        content = {},
    )
}
