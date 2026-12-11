package com.king_grey.yozora.ui.library.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.LibrarySort
import com.king_grey.yozora.ui.library.label
import com.king_grey.yozora.ui.theme.Yozora

/**
 * The current sort (opens a menu) on the left, the filter button on the right.
 * [activeFilters] is how many filter groups are narrowing the list; the button wears it as a badge.
 */
@Composable
fun SortRow(
    sort: LibrarySort,
    onSortChange: (LibrarySort) -> Unit,
    activeFilters: Int,
    onFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    var open by remember { mutableStateOf(false) }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            Row(
                modifier = Modifier.clickable(role = Role.DropdownList) { open = true },
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(sort.label()), style = MaterialTheme.typography.bodyMedium, color = c.text2)
                Icon(
                    painterResource(R.drawable.ic_next),
                    contentDescription = null,
                    tint = c.text2,
                    modifier = Modifier.size(16.dp).rotate(90f),
                )
            }
            DropdownMenu(
                expanded = open,
                onDismissRequest = { open = false },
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
                            open = false
                            onSortChange(option)
                        },
                        trailingIcon = check,
                    )
                }
            }
        }
        BadgedBox(
            badge = {
                if (activeFilters > 0) {
                    Badge(containerColor = c.btn, contentColor = c.onBtn) { Text(activeFilters.toString()) }
                }
            },
        ) {
            FilledTonalIconButton(
                onClick = onFilter,
                colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = c.surface2, contentColor = c.text),
            ) {
                Icon(
                    painterResource(R.drawable.ic_filter),
                    contentDescription = stringResource(R.string.filter),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
