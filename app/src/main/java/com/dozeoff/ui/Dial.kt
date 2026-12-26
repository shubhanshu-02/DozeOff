package com.dozeoff.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

const val DIAL_MAX = 120
private const val STEP = 5

/** Minutes for a touch at ([x], [y]) from the centre; twelve o'clock is zero, clockwise. */
fun dialMinutes(x: Float, y: Float, previous: Int): Int {
    val degrees = (Math.toDegrees(atan2(x.toDouble(), -y.toDouble())) + 360) % 360
    val minutes = ((degrees / 360 * DIAL_MAX / STEP).roundToInt() * STEP).coerceIn(STEP, DIAL_MAX)
    // Stop at the ends instead of jumping across twelve o'clock.
    return when {
        previous >= DIAL_MAX * 3 / 4 && minutes <= DIAL_MAX / 4 -> DIAL_MAX
        previous <= DIAL_MAX / 4 && minutes >= DIAL_MAX * 3 / 4 -> STEP
        else -> minutes
    }
}

/** A ring filled clockwise to [fraction]. Draggable when [onDrag] is given. */
@Composable
fun Ring(
    fraction: Float,
    modifier: Modifier = Modifier,
    size: Dp = 256.dp,
    value: Int = 0,
    onDrag: ((Int) -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onDrag)
    val drag = if (onDrag == null) Modifier else Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val centre = Offset(this.size.width / 2f, this.size.height / 2f)
            val start = down.position - centre
            // Only the ring drags, so the middle stays tappable and the page can scroll.
            if (hypot(start.x, start.y) < this.size.width * 0.33f) return@awaitEachGesture
            var last = dialMinutes(start.x, start.y, current)
            change?.invoke(last)
            down.consume()
            while (true) {
                val pointer = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                if (!pointer.pressed) break
                if (pointer.positionChange() != Offset.Zero) {
                    val at = pointer.position - centre
                    last = dialMinutes(at.x, at.y, last)
                    change?.invoke(last)
                    pointer.consume()
                }
            }
        }
    }

    val head by animateFloatAsState(fraction.coerceIn(0f, 1f), spring(stiffness = 600f), label = "head")
    val tail by animateFloatAsState(fraction.coerceIn(0f, 1f), spring(stiffness = 160f), label = "tail")

    Box(modifier.size(size).then(drag), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2 - 14.dp.toPx()
            val topLeft = Offset(center.x - radius, center.y - radius)
            val sweep = 360f * head
            val box = Size(radius * 2, radius * 2)
            drawCircle(Line, radius, style = Stroke(1.5.dp.toPx()))
            drawArc(
                color = White,
                startAngle = -90f, sweepAngle = sweep, useCenter = false,
                topLeft = topLeft, size = box, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round),
            )
            val knob = if (change == null) 4.dp.toPx() else 10.dp.toPx()
            fun point(part: Float): Offset {
                val angle = Math.toRadians(360.0 * part - 90)
                return center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * radius
            }
            // Thinner while stretched, like a drop being pulled.
            val width = knob * 2 * (1f - (abs(head - tail) * 2.5f).coerceAtMost(0.35f))
            drawArc(
                color = White,
                startAngle = -90f + 360f * minOf(head, tail), sweepAngle = 360f * abs(head - tail),
                useCenter = false, topLeft = topLeft, size = box, style = Stroke(width, cap = StrokeCap.Round),
            )
            drawCircle(White, width / 2, point(head))
            drawCircle(White, width / 2, point(tail))
        }
        content()
    }
}
