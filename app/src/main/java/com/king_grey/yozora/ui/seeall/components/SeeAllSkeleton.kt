package com.king_grey.yozora.ui.seeall.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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

/** Placeholders for a See all list that is still on its first page: the same poster grid, so the page only fills in. */
@Composable
fun SeeAllSkeleton(modifier: Modifier = Modifier) {
    ShimmerHost {
        LazyVerticalGrid(
            columns = MinColumns(minCellWidth = 150.dp),
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = Space.Page, end = Space.Page, top = 14.dp, bottom = Space.ScreenBottom),
            horizontalArrangement = Arrangement.spacedBy(Space.Gap),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            userScrollEnabled = false,
        ) {
            items(count = 8, key = { it }, contentType = { "poster" }) {
                Column {
                Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f).skeleton(RoundedCornerShape(Corners.Poster)))
                    SkeletonLine(width = 110.dp, height = 13.dp, modifier = Modifier.padding(top = 10.dp))
                    SkeletonLine(width = 70.dp, height = 11.dp, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}
