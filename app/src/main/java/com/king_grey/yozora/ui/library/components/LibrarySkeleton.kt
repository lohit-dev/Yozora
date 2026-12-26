package com.king_grey.yozora.ui.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.components.MinColumns
import com.king_grey.yozora.ui.components.ShimmerHost
import com.king_grey.yozora.ui.components.SkeletonLine
import com.king_grey.yozora.ui.components.skeleton
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Corners

private val ChipWidths = listOf(92.dp, 84.dp, 100.dp, 88.dp)

/** The Lists page before it loads: the four chips and a grid of poster cards, laid out like the real page. */
@Composable
fun LibrarySkeleton(modifier: Modifier = Modifier) {
    ShimmerHost {
        LazyVerticalGrid(
            columns = MinColumns(minCellWidth = 150.dp),
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = Space.Page, end = Space.Page, top = 14.dp, bottom = Space.ScreenBottom),
            horizontalArrangement = Arrangement.spacedBy(Space.Gap),
            userScrollEnabled = false,
        ) {
            item(key = "statusChips", span = { GridItemSpan(maxLineSpan) }, contentType = "statusChips") {
                Row(Modifier.fillMaxWidth().padding(bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChipWidths.forEach { width -> Box(Modifier.width(width).height(36.dp).skeleton(CircleShape)) }
                }
            }
            items(count = 8, key = { it }, contentType = { "poster" }) {
                Column(Modifier.padding(bottom = 20.dp)) {
                    Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f).skeleton(RoundedCornerShape(Corners.Poster)))
                    SkeletonLine(width = 110.dp, height = 13.dp, modifier = Modifier.padding(top = 10.dp))
                    SkeletonLine(width = 70.dp, height = 11.dp, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}
