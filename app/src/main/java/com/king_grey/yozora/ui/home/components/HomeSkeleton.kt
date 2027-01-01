package com.king_grey.yozora.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.ui.components.ShimmerHost
import com.king_grey.yozora.ui.components.SkeletonCircle
import com.king_grey.yozora.ui.components.SkeletonLine
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.components.skeleton
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Corners
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.home.SectionGap

/**
 * What Home looks like before its data arrives: the same blocks in the same places and sizes, as quiet shapes.
 * Because every shape is where the real content will be, the screen only fills in, nothing jumps, and the eye
 * completes the picture before it is there.
 */
@Composable
fun HomeSkeleton(modifier: Modifier = Modifier) {
    val c = Yozora.colors
    ShimmerHost {
        Column(modifier.fillMaxSize().background(c.bg).contentWidth(max = 900.dp).clipToBounds()) {
            HeroSkeleton()
            SectionSkeleton(Modifier.padding(top = Space.Header)) { ShelfSkeleton(cardWidth = 236.dp, aspect = 16f / 9f, count = 3) }
            SectionSkeleton(Modifier.padding(top = SectionGap)) { ShelfSkeleton(cardWidth = 136.dp, aspect = 2f / 3f, count = 4) }
            SectionSkeleton(Modifier.padding(top = SectionGap)) { AiringSkeleton() }
        }
    }
}

@Composable
private fun HeroSkeleton() {
    val c = Yozora.colors
    val height = heroHeight()
    Box(
        Modifier.fillMaxWidth().height(height).background(
            Brush.verticalGradient(0.1f to c.surface, 0.9f to c.bg),
        ),
    ) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(start = Space.Page, end = Space.Page, top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SkeletonLine(width = 84.dp, height = 24.dp)
            SkeletonCircle(40.dp)
        }
        Column(
            Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = Space.Page, end = Space.Page, bottom = 16.dp),
        ) {
            SkeletonLine(width = 130.dp, height = 12.dp)
            SkeletonLine(width = 250.dp, height = 36.dp, modifier = Modifier.padding(top = 10.dp))
            SkeletonLine(width = 190.dp, height = 14.dp, modifier = Modifier.padding(top = 10.dp))
            Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(48.dp).skeleton(CircleShape))
                SkeletonCircle(48.dp)
            }
        }
    }
}

/** A section header's placeholder (title, link) over whatever [content] the section holds. */
@Composable
private fun SectionSkeleton(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 32.dp).padding(horizontal = Space.Page),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SkeletonLine(width = 150.dp, height = 18.dp)
            SkeletonLine(width = 44.dp, height = 13.dp)
        }
        Box(Modifier.padding(top = Space.Header)) { content() }
    }
}

/** Cards of a shelf, not scrollable: it only has to look like one. */
@Composable
private fun ShelfSkeleton(cardWidth: Dp, aspect: Float, count: Int) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = Space.Page),
        horizontalArrangement = Arrangement.spacedBy(Space.Gap),
        userScrollEnabled = false,
    ) {
        items(count = count, key = { it }, contentType = { "poster" }) {
            Column(Modifier.width(cardWidth)) {
                Box(Modifier.fillMaxWidth().aspectRatio(aspect).skeleton(RoundedCornerShape(Corners.Poster)))
                SkeletonLine(width = cardWidth * 0.7f, height = 13.dp, modifier = Modifier.padding(top = 10.dp))
                SkeletonLine(width = cardWidth * 0.45f, height = 11.dp, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

/** Three rows with the same poster size and 8 dp insets as the real list items. */
@Composable
private fun AiringSkeleton() {
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.Page)) {
        repeat(3) {
            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(width = 64.dp, height = 92.dp).skeleton(RoundedCornerShape(Corners.Poster)))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonLine(width = 170.dp, height = 15.dp)
                    SkeletonLine(width = 120.dp, height = 12.dp)
                }
            }
        }
    }
}
