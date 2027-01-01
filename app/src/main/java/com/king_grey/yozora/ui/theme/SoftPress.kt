package com.king_grey.yozora.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Yozora's press feedback in place of Android's ripple: a faint rounded wash that fades in and out, with no circle
 * spreading from the finger. It also marks keyboard and remote focus.
 */
internal data class SoftPress(private val color: Color) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = SoftPressNode(interactionSource, color)
}

private class SoftPressNode(private val source: InteractionSource, private val color: Color) : Modifier.Node(), DrawModifierNode {
    private val alpha = Animatable(0f)

    override fun onAttach() {
        coroutineScope.launch {
            var pressed = 0
            var focused = 0
            var fadeIn: Job? = null
            source.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> pressed++
                    is PressInteraction.Release, is PressInteraction.Cancel -> pressed--
                    is FocusInteraction.Focus -> focused++
                    is FocusInteraction.Unfocus -> focused--
                    else -> return@collect
                }
                if (pressed > 0 || focused > 0) {
                    fadeIn = launch { alpha.animateTo(0.08f, tween(60)) }
                } else {
                    // A quick tap still gets to show: the wash finishes arriving before it leaves.
                    val arriving = fadeIn
                    launch {
                        arriving?.join()
                        alpha.animateTo(0f, tween(220))
                    }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (alpha.value > 0f) {
            drawRoundRect(color.copy(alpha = alpha.value), cornerRadius = CornerRadius(Corners.Control.toPx()))
        }
    }
}
