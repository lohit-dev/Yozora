package com.king_grey.yozora.ui.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.MotionIcon
import com.king_grey.yozora.ui.components.MotionIconButton
import com.king_grey.yozora.ui.components.YozoraTopBar
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.Corners

/** One line of the overflow menu. */
class LibraryAction(val label: String, val icon: Int, val run: () -> Unit)

/**
 * Material 3 [TopAppBar]: the title on the left, search and an overflow menu on the right.
 * The menu holds what can be done on the tab being looked at. The screen already pads for the status bar.
 * With a [scrollBehavior] the bar slides away as the list scrolls up and returns on the first scroll down,
 * fading with the slide so the title never sits half cut off.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryTopBar(
    actions: List<LibraryAction>,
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
            MotionIconButton(onClick = onSearch, modifier = searchModifier) {
                MotionIcon(R.drawable.ic_search, stringResource(R.string.library_search), size = 24.dp)
            }
            if (actions.isNotEmpty()) {
                Box {
                    MotionIconButton(onClick = { menuOpen = true }) {
                        MotionIcon(R.drawable.ic_more, stringResource(R.string.library_more), size = 24.dp)
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = c.surface2,
                        shape = RoundedCornerShape(Corners.Control),
                    ) {
                        actions.forEach { action ->
                            DropdownMenuItem(
                                text = { Text(action.label) },
                                onClick = {
                                    menuOpen = false
                                    action.run()
                                },
                                leadingIcon = { MotionIcon(action.icon, null, size = 20.dp) },
                            )
                        }
                    }
                }
            }
        },
    )
}
