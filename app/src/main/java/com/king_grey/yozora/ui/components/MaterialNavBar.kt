package com.king_grey.yozora.ui.components

import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.navigation.Tab
import com.king_grey.yozora.ui.theme.Yozora

/**
 * Stock Material 3 NavigationBar (indicator pill behind the selected icon), with the
 * Yozora icons and every colour taken from the active theme. The bar sits on the page colour and the
 * selected tab gets a soft, translucent pill, so the white stays for the icon and label.
 */
@Composable
internal fun MaterialNavBar(
    currentRoute: String?,
    onSelect: (Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    NavigationBar(
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)),
        containerColor = c.bg,
        contentColor = c.text,
        tonalElevation = 0.dp,
    ) {
        Tab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab.route == currentRoute,
                onClick = { onSelect(tab) },
                icon = {
                    // The bar's own colours reach the icon through the content colour.
                    TabIcon(tab, tab.route == currentRoute, LocalContentColor.current, Modifier.size(24.dp))
                },
                label = { Text(stringResource(tab.label)) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = c.text,
                    selectedTextColor = c.text,
                    indicatorColor = c.text.copy(alpha = 0.12f),
                    unselectedIconColor = c.text2,
                    unselectedTextColor = c.text2,
                ),
            )
        }
    }
}
