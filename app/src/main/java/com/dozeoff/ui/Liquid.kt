package com.dozeoff.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private val water = Color(0xFF9DB4FF)

/**
 * A glass sphere holding liquid up to [level] (0 to 1). It fills when it appears, sloshes
 * when the level jumps, then settles to a slow ripple.
 */
@Composable
fun LiquidOrb(level: Float, modifier: Modifier = Modifier, size: Dp = 288.dp, content: @Composable () -> Unit) {
    val shown = remember { Animatable(0f) }
    val slosh = remember { Animatable(0f) }
    val previous = remember { mutableFloatStateOf(-1f) }
    val target = level.coerceIn(0f, 1f)

    LaunchedEffect(target) {
        val jumped = previous.floatValue < 0 || abs(target - previous.floatValue) > 0.02f
        previous.floatValue = target
        if (jumped) {
            shown.animateTo(target, spring(dampingRatio = 0.55f, stiffness = 60f))
        } else {
            shown.snapTo(target)
        }
    }
    // Kept apart from the level so the next tick of the clock does not cut the wave short.
    LaunchedEffect((target * 20).toInt()) {
        slosh.snapTo(1f)
        slosh.animateTo(0f, tween(2600))
    }

    val waves = rememberInfiniteTransition(label = "waves")
    val phase by waves.animateFloat(
        0f, (2 * PI).toFloat(),
        infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart), label = "phase",
    )

    Box(modifier.size(size).glass(CircleShape, 0.8f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val height = this.size.height
            val width = this.size.width
            val surface = height * (1f - shown.value)
            val amplitude = 3.dp.toPx() + 14.dp.toPx() * slosh.value
            fun wave(offset: Float, lift: Float) = Path().apply {
                moveTo(0f, height)
                var x = 0f
                while (x <= width + 6f) {
                    val angle = x / width * 2 * PI.toFloat() * 1.15f
                    lineTo(x, surface + lift + amplitude * sin(angle + offset))
                    x += 6f
                }
                lineTo(width, height)
                close()
            }
            drawPath(wave(-phase + 2.2f, -4.dp.toPx()), water.copy(alpha = 0.12f))
            drawPath(wave(phase, 0f), water.copy(alpha = 0.24f))
        }
        content()
    }
}
