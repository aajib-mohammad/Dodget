package com.daysdots.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Clean, minimal, zero-latency slider: thin rounded track + simple circular thumb.
 * Replaces Material 3's chunky bar-thumb slider with smooth 120fps touch tracking.
 */
@Composable
fun SimpleSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChangeFinished: (() -> Unit)? = null,
    activeColor: Color,
    inactiveColor: Color,
    thumbColor: Color = activeColor,
    trackHeight: Dp = 4.dp,
    thumbRadius: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    val currentOnChange by rememberUpdatedState(onValueChange)
    val currentOnFinish by rememberUpdatedState(onValueChangeFinished)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    fun updateFromX(x: Float, padPx: Float) {
        val usable = (widthPx - padPx * 2f).coerceAtLeast(1f)
        val f = ((x - padPx) / usable).coerceIn(0f, 1f)
        currentOnChange(valueRange.start + f * span)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(valueRange) {
                val padPx = thumbRadius.toPx()
                detectTapGestures { offset ->
                    updateFromX(offset.x, padPx)
                    currentOnFinish?.invoke()
                }
            }
            .pointerInput(valueRange) {
                val padPx = thumbRadius.toPx()
                detectHorizontalDragGestures(
                    onDragStart = { offset -> updateFromX(offset.x, padPx) },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        updateFromX(change.position.x, padPx)
                    },
                    onDragEnd = { currentOnFinish?.invoke() },
                    onDragCancel = { currentOnFinish?.invoke() }
                )
            }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val r = thumbRadius.toPx()
            val th = trackHeight.toPx()
            val cy = size.height / 2f
            val usableW = (size.width - r * 2f).coerceAtLeast(1f)
            val thumbX = r + fraction * usableW
            val cr = CornerRadius(th / 2f, th / 2f)

            if (inactiveColor.alpha > 0f) {
                drawRoundRect(
                    color = inactiveColor,
                    topLeft = Offset(r, cy - th / 2f),
                    size = Size(usableW, th),
                    cornerRadius = cr
                )
            }
            if (activeColor.alpha > 0f && fraction > 0f) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(r, cy - th / 2f),
                    size = Size((thumbX - r).coerceAtLeast(th), th),
                    cornerRadius = cr
                )
            }
            // Crisp clean circular thumb
            drawCircle(
                color = Color.Black.copy(alpha = 0.16f),
                radius = r + 1.5f,
                center = Offset(thumbX, cy + 1f)
            )
            drawCircle(
                color = thumbColor,
                radius = r,
                center = Offset(thumbX, cy)
            )
        }
    }
}
