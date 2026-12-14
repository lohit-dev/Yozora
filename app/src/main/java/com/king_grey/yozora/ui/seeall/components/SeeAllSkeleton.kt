package com.king_grey.yozora.ui.seeall.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.components.MinColumns
import com.king_grey.yozora.ui.components.ShimmerHost
import com.king_grey.yozora.ui.components.SkeletonLine
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.components.skeleton
import com.king_grey.yozora.ui.theme.Space

/**
 * Placeholders for a See all list that is still on its first page: the same rows (rank, poster, two lines) or the
 * same poster grid as the real list, so the page only fills in.
 */
@Composable
fun SeeAllSkeleton(grid: Boolean, modifier: Modifier = Modifier) {
    ShimmerHost {
        if (grid) {
            LazyVerticalGrid(
                columns = MinColumns(minCellWidth = 150.dp),
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = Space.Page, end = Space.Page, top = 14.dp, bottom = Space.ScreenBottom),
                horizontalArrangement = Arrangement.spacedBy(Space.Gap),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                userScrollEnabled = false,
            ) {
                items(List(8) { it }) {
                    Column {
                        Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f).skeleton(RoundedCornerShape(14.dp)))
                        SkeletonLine(width = 110.dp, height = 13.dp, modifier = Modifier.padding(top = 10.dp))
                        SkeletonLine(width = 70.dp, height = 11.dp, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        } else {
            Column(modifier.fillMaxSize().contentWidth(max = 900.dp).padding(top = 6.dp)) {
                repeat(8) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SkeletonLine(width = 16.dp, height = 20.dp)
                        Box(Modifier.size(width = 64.dp, height = 92.dp).skeleton(RoundedCornerShape(12.dp)))
                        Column(Modifier.padding(start = 4.dp)) {
                            SkeletonLine(width = 170.dp, height = 16.dp)
                            SkeletonLine(width = 100.dp, height = 13.dp, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                }
            }
        }
    }
}
