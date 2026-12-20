package com.king_grey.yozora.ui.library.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.SurfaceIconButton
import com.king_grey.yozora.ui.components.YozoraSearchField
import com.king_grey.yozora.ui.theme.Space

/**
 * The same field as Search's, with a back arrow in front of it, in the place of the title bar. The matches show in the
 * grid under it as the user types, so there is no second screen. Back closes it and clears the filter.
 */
@Composable
fun LibrarySearchBar(
    query: String,
    latest: () -> String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    fieldModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    val focus: FocusManager = LocalFocusManager.current
    Row(
        modifier.padding(horizontal = Space.Page, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SurfaceIconButton(R.drawable.ic_back, stringResource(R.string.library_search_close), onClose, size = 44.dp, iconSize = 24.dp)
        YozoraSearchField(
            query = query,
            latest = latest,
            onQueryChange = onQueryChange,
            onSearch = { focus.clearFocus() },
            hint = stringResource(R.string.library_search_hint),
            height = 48.dp,
            bare = true,
            modifier = Modifier.weight(1f).then(fieldModifier),
        )
    }
}
