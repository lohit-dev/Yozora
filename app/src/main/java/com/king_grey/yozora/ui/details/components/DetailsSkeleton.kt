package com.king_grey.yozora.ui.details.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.components.ShimmerHost
import com.king_grey.yozora.ui.components.SkeletonLine
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.components.skeleton
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Corners

/** The details screen before its data: the artwork block, a title, a few lines of story and the facts card. */
@Composable
fun DetailsSkeleton(modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val windowInfo = LocalWindowInfo.current
    val containerHeightDp = with(density) { windowInfo.containerSize.height.toDp() }
    val height = (containerHeightDp.value * 0.6f).coerceIn(400f, 560f).dp
    ShimmerHost {
        Column(modifier.fillMaxSize().contentWidth(max = 640.dp)) {
            Box(Modifier.fillMaxWidth().height(height).skeleton(RoundedCornerShape(0.dp)))
            Column(Modifier.padding(horizontal = Space.Page, vertical = 16.dp)) {
                SkeletonLine(width = 280.dp, height = 14.dp)
                SkeletonLine(width = 240.dp, height = 14.dp, modifier = Modifier.padding(top = 8.dp))
                SkeletonLine(width = 160.dp, height = 14.dp, modifier = Modifier.padding(top = 8.dp))
                Box(Modifier.padding(top = 20.dp).fillMaxWidth().height(110.dp).skeleton(RoundedCornerShape(Corners.Card)))
            }
        }
    }
}
