package com.king_grey.yozora.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.theme.Yozora
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** A row that slides to the right to be removed. A slide to the left is left to whatever is behind, such as a pager. */
@Composable
fun SwipeToRemove(onRemove: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val c = Yozora.colors
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val remove by rememberUpdatedState(onRemove)
    val sliding by remember { derivedStateOf { offset.value > 0f } }
    Box(modifier) {
        if (sliding) {
            Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterStart) {
                Icon(painterResource(R.drawable.ic_trash), null, Modifier.padding(start = 20.dp).size(22.dp), c.err)
            }
        }
        Box(
            Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .background(c.bg)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var dragged = 0f
                        val start = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                            if (over > 0f) {
                                change.consume()
                                dragged = over
                            }
                        } ?: return@awaitEachGesture
                        val finished = horizontalDrag(start.id) { change ->
                            dragged = (dragged + change.positionChange().x).coerceAtLeast(0f)
                            change.consume()
                            val to = dragged
                            scope.launch { offset.snapTo(to) }
                        }
                        val far = finished && dragged > size.width * 0.35f
                        val width = size.width.toFloat()
                        scope.launch {
                            if (far) {
                                offset.animateTo(width)
                                remove()
                            } else {
                                offset.animateTo(0f)
                            }
                        }
                    }
                },
        ) {
            content()
        }
    }
}
