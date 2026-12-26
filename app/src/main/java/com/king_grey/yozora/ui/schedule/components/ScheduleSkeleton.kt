package com.king_grey.yozora.ui.schedule.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.components.ShimmerHost
import com.king_grey.yozora.ui.components.SkeletonCircle
import com.king_grey.yozora.ui.components.SkeletonLine
import com.king_grey.yozora.ui.components.skeleton
import com.king_grey.yozora.ui.theme.Corners

/** Placeholder rows for a day that has not loaded: same poster, text lines and bell as [EpisodeRow], same 10 dp inset. */
@Composable
fun EpisodeRowsSkeleton(modifier: Modifier = Modifier, rows: Int = 5) {
    ShimmerHost {
        Column(modifier.fillMaxWidth()) {
            repeat(rows) {
                Row(
                    Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(Modifier.size(width = 74.dp, height = 108.dp).skeleton(RoundedCornerShape(Corners.Poster)))
                    Column(Modifier.weight(1f).padding(top = 4.dp)) {
                        SkeletonLine(width = 170.dp, height = 17.dp)
                        SkeletonLine(width = 84.dp, height = 14.dp, modifier = Modifier.padding(top = 8.dp))
                        SkeletonLine(width = 130.dp, height = 14.dp, modifier = Modifier.padding(top = 16.dp))
                    }
                    SkeletonCircle(48.dp)
                }
            }
        }
    }
}
